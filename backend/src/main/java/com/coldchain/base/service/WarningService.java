package com.coldchain.base.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coldchain.base.entity.*;
import com.coldchain.base.mapper.*;
import com.coldchain.common.BusinessException;
import com.coldchain.common.PageResult;
import com.coldchain.common.ResultCode;
import com.coldchain.security.SecurityUtils;
import com.coldchain.system.entity.SysCategory;
import com.coldchain.system.entity.SysUser;
import com.coldchain.system.mapper.SysCategoryMapper;
import com.coldchain.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * 预警服务：规则管理 + 判定引擎 + 处置闭环
 */
@Service
@RequiredArgsConstructor
public class WarningService {

    private final WarningRuleMapper warningRuleMapper;
    private final WarningRecordMapper warningRecordMapper;
    private final WarningHandleLogMapper warningHandleLogMapper;
    private final DeviceMapper deviceMapper;
    private final SysCategoryMapper sysCategoryMapper;
    private final SysUserMapper sysUserMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    // ---------- 规则 ----------

    public PageResult<WarningRule> pageRules(int current, int size, String categoryCode) {
        Page<WarningRule> page = new Page<>(current, size);
        LambdaQueryWrapper<WarningRule> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(categoryCode)) {
            wrapper.eq(WarningRule::getCategoryCode, categoryCode);
        }
        wrapper.orderByAsc(WarningRule::getId);
        return PageResult.of(warningRuleMapper.selectPage(page, wrapper));
    }

    public void saveRule(WarningRule rule) {
        if (rule.getStatus() == null) {
            rule.setStatus(1);
        }
        if (rule.getDurationSec() == null || rule.getDurationSec() <= 0) {
            rule.setDurationSec(300);
        }
        warningRuleMapper.insert(rule);
    }

    public void updateRule(WarningRule rule) {
        warningRuleMapper.updateById(rule);
    }

    public void deleteRule(Long id) {
        warningRuleMapper.deleteById(id);
    }

    /**
     * 解析设备生效规则：设备级 > 品类全局 > 品类默认（warnDefaults + 温区）
     */
    public ResolvedRule resolveRule(Device device) {
        SysCategory category = sysCategoryMapper.selectOne(
                new LambdaQueryWrapper<SysCategory>().eq(SysCategory::getCategoryCode, device.getCategoryCode()));
        double min = device.getMinTemp() != null ? device.getMinTemp()
                : (category != null && category.getDefaultMinTemp() != null ? category.getDefaultMinTemp() : -18);
        double max = device.getMaxTemp() != null ? device.getMaxTemp()
                : (category != null && category.getDefaultMaxTemp() != null ? category.getDefaultMaxTemp() : 8);
        int durationSec = 300;
        String level = "HIGH";
        Long ruleId = null;
        if (category != null && StringUtils.hasText(category.getWarnDefaults())) {
            try {
                String json = category.getWarnDefaults();
                if (json.contains("durationSec")) {
                    String d = json.replaceAll(".*\"durationSec\"\\s*:\\s*(\\d+).*", "$1");
                    durationSec = Integer.parseInt(d);
                }
                if (json.contains("\"level\"")) {
                    String l = json.replaceAll(".*\"level\"\\s*:\\s*\"([A-Z]+)\".*", "$1");
                    level = l;
                }
            } catch (Exception ignored) {
            }
        }
        WarningRule rule = warningRuleMapper.selectOne(new LambdaQueryWrapper<WarningRule>()
                .eq(WarningRule::getCategoryCode, device.getCategoryCode())
                .eq(WarningRule::getDeviceId, device.getId())
                .eq(WarningRule::getStatus, 1));
        if (rule == null) {
            // 品类级默认规则可能配置多条（如不同温区场景），取优先级最高（id 最小）的一条
            rule = warningRuleMapper.selectOne(new LambdaQueryWrapper<WarningRule>()
                    .eq(WarningRule::getCategoryCode, device.getCategoryCode())
                    .isNull(WarningRule::getDeviceId)
                    .eq(WarningRule::getStatus, 1)
                    .orderByAsc(WarningRule::getId)
                    .last("LIMIT 1"));
        }
        if (rule != null) {
            ruleId = rule.getId();
            if (rule.getMinTemp() != null) min = rule.getMinTemp();
            if (rule.getMaxTemp() != null) max = rule.getMaxTemp();
            if (rule.getDurationSec() != null && rule.getDurationSec() > 0) durationSec = rule.getDurationSec();
            if (StringUtils.hasText(rule.getLevel())) level = rule.getLevel();
        }
        return new ResolvedRule(min, max, durationSec, level, ruleId);
    }

    // ---------- 预警判定引擎（定时任务调用） ----------

    public void checkWarnings() {
        List<Device> devices = deviceMapper.selectList(new LambdaQueryWrapper<Device>()
                .eq(Device::getStatus, 1)
                .eq(Device::getSimEnabled, 1));
        long now = System.currentTimeMillis() / 1000;
        for (Device device : devices) {
            Object latest = redisTemplate.opsForHash().get(LiveService.KEY_LATEST, String.valueOf(device.getId()));
            if (latest == null) {
                continue;
            }
            String[] parts = String.valueOf(latest).split(":");
            double temp = Double.parseDouble(parts[0]);
            ResolvedRule rule = resolveRule(device);
            boolean over = temp < rule.min || temp > rule.max;
            String overKey = LiveService.KEY_OVER + device.getId();
            Object active = redisTemplate.opsForValue().get(LiveService.KEY_WARN_ACTIVE + device.getId());

            if (over) {
                Object overStart = redisTemplate.opsForValue().get(overKey);
                if (overStart == null) {
                    redisTemplate.opsForValue().set(overKey, now);
                } else {
                    long duration = now - Long.parseLong(String.valueOf(overStart));
                    if (duration >= rule.durationSec && active == null) {
                        createWarning(device, rule, temp, now, duration);
                    } else if (active != null) {
                        // 更新持续中的预警：最新温度与时长
                        WarningRecord record = new WarningRecord();
                        record.setId(Long.parseLong(String.valueOf(active)));
                        record.setTempValue(temp);
                        record.setDurationSec((int) duration);
                        warningRecordMapper.updateById(record);
                    }
                }
            } else {
                redisTemplate.delete(overKey);
                if (active != null) {
                    WarningRecord record = new WarningRecord();
                    record.setId(Long.parseLong(String.valueOf(active)));
                    record.setEndTime(LocalDateTime.now());
                    warningRecordMapper.updateById(record);
                    redisTemplate.delete(LiveService.KEY_WARN_ACTIVE + device.getId());
                    // 记录自动恢复
                    WarningHandleLog log = new WarningHandleLog();
                    log.setWarningId(record.getId());
                    log.setAction("RECOVER");
                    log.setHandlerName("系统");
                    log.setRemark("温度回归正常区间，自动解除持续告警");
                    log.setCreateTime(LocalDateTime.now());
                    warningHandleLogMapper.insert(log);
                }
            }
        }
    }

    @Transactional
    public void createWarning(Device device, ResolvedRule rule, double temp, long now, long duration) {
        WarningRecord record = new WarningRecord();
        record.setCategoryCode(device.getCategoryCode());
        record.setDeviceId(device.getId());
        record.setDeviceCode(device.getDeviceCode());
        record.setRuleId(rule.ruleId);
        record.setTempValue(temp);
        record.setStartTime(LocalDateTime.ofInstant(Instant.ofEpochSecond(now - duration), ZoneId.systemDefault()));
        record.setDurationSec((int) duration);
        record.setLevel(rule.level);
        record.setStatus(0);
        warningRecordMapper.insert(record);
        redisTemplate.opsForValue().set(LiveService.KEY_WARN_ACTIVE + device.getId(), record.getId());
    }

    // ---------- 预警记录与处置 ----------

    public PageResult<WarningRecord> pageWarnings(int current, int size, String categoryCode, Integer status) {
        Page<WarningRecord> page = new Page<>(current, size);
        LambdaQueryWrapper<WarningRecord> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(categoryCode)) {
            wrapper.eq(WarningRecord::getCategoryCode, categoryCode);
        }
        if (status != null) {
            wrapper.eq(WarningRecord::getStatus, status);
        }
        wrapper.orderByDesc(WarningRecord::getStartTime);
        return PageResult.of(warningRecordMapper.selectPage(page, wrapper));
    }

    public List<WarningHandleLog> handleLogs(Long warningId) {
        return warningHandleLogMapper.selectList(new LambdaQueryWrapper<WarningHandleLog>()
                .eq(WarningHandleLog::getWarningId, warningId)
                .orderByAsc(WarningHandleLog::getId));
    }

    @Transactional
    public void handle(Long warningId, String action, String remark) {
        WarningRecord record = warningRecordMapper.selectById(warningId);
        if (record == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "预警不存在");
        }
        String handlerName = "系统";
        Long handlerId = SecurityUtils.getUserId();
        if (handlerId != null) {
            SysUser user = sysUserMapper.selectById(handlerId);
            if (user != null) {
                handlerName = StringUtils.hasText(user.getRealName()) ? user.getRealName() : user.getUsername();
            }
        }
        WarningRecord update = new WarningRecord();
        update.setId(warningId);
        update.setHandleBy(handlerId);
        update.setHandleName(handlerName);
        update.setHandleTime(LocalDateTime.now());
        update.setRemark(remark);
        if ("CLOSE".equalsIgnoreCase(action)) {
            update.setStatus(2);
        } else if ("MARK_FALSE".equalsIgnoreCase(action)) {
            update.setStatus(3);
        } else if ("ESCALATE".equalsIgnoreCase(action)) {
            update.setStatus(1);
        } else {
            throw new BusinessException(ResultCode.BAD_REQUEST, "不支持的处置动作");
        }
        warningRecordMapper.updateById(update);
        // 处置即清除活动预警标记（允许下次超温重新告警）
        redisTemplate.delete(LiveService.KEY_WARN_ACTIVE + record.getDeviceId());

        WarningHandleLog log = new WarningHandleLog();
        log.setWarningId(warningId);
        log.setHandlerId(handlerId);
        log.setHandlerName(handlerName);
        log.setAction(action);
        log.setRemark(remark);
        log.setCreateTime(LocalDateTime.now());
        warningHandleLogMapper.insert(log);
    }

    /** 解析后的生效规则 */
    public record ResolvedRule(double min, double max, int durationSec, String level, Long ruleId) {
    }
}
