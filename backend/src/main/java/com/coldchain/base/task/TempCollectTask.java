package com.coldchain.base.task;

import com.coldchain.base.entity.Device;
import com.coldchain.base.entity.TempRecord;
import com.coldchain.base.mapper.DeviceMapper;
import com.coldchain.base.mapper.TempRecordMapper;
import com.coldchain.base.service.LiveService;
import com.coldchain.system.entity.SysCategory;
import com.coldchain.system.mapper.SysCategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 温度采集任务（模拟器）：每 15 秒对所有启用设备采集一轮。
 * 温度随机游走 + 小概率进入超温模式（持续数轮后恢复），产生可演示的预警数据。
 * 生产环境替换为真实设备接入（Modbus/4G DTU），逻辑不变。
 */
@Component
@RequiredArgsConstructor
public class TempCollectTask {

    public static final String KEY_SIM_OVER = "cc:sim:over:";

    private final DeviceMapper deviceMapper;
    private final TempRecordMapper tempRecordMapper;
    private final SysCategoryMapper sysCategoryMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    @Value("${app.simulator-enabled:true}")
    private boolean simulatorEnabled;

    @Scheduled(fixedDelay = 15000, initialDelay = 8000)
    public void collect() {
        if (!simulatorEnabled) {
            return;
        }
        List<Device> devices = deviceMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Device>()
                        .eq(Device::getStatus, 1)
                        .eq(Device::getSimEnabled, 1));
        if (devices.isEmpty()) {
            return;
        }
        long epoch = System.currentTimeMillis() / 1000;
        List<TempRecord> batch = new ArrayList<>();
        for (Device device : devices) {
            double min = device.getMinTemp() != null ? device.getMinTemp() : -18;
            double max = device.getMaxTemp() != null ? device.getMaxTemp() : 8;
            if (device.getMinTemp() == null || device.getMaxTemp() == null) {
                SysCategory category = sysCategoryMapper.selectOne(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysCategory>()
                                .eq(SysCategory::getCategoryCode, device.getCategoryCode()));
                if (category != null) {
                    if (device.getMinTemp() == null && category.getDefaultMinTemp() != null) min = category.getDefaultMinTemp();
                    if (device.getMaxTemp() == null && category.getDefaultMaxTemp() != null) max = category.getDefaultMaxTemp();
                }
            }

            // 当前温度（游走基准）
            String curKey = LiveService.KEY_CUR + device.getId();
            Object curObj = redisTemplate.opsForValue().get(curKey);
            double cur = curObj != null ? Double.parseDouble(String.valueOf(curObj)) : (min + max) / 2;

            // 超温模式状态机
            boolean overMode = Boolean.TRUE.equals(redisTemplate.opsForValue().get(KEY_SIM_OVER + device.getId()));
            double next;
            if (overMode) {
                // 88% 继续超温，12% 恢复
                if (ThreadLocalRandom.current().nextDouble() < 0.88) {
                    double offset = 1 + ThreadLocalRandom.current().nextDouble() * 3;
                    next = ThreadLocalRandom.current().nextBoolean() ? min - offset : max + offset;
                } else {
                    next = (min + max) / 2 + (ThreadLocalRandom.current().nextDouble() * 1.2 - 0.6);
                    redisTemplate.delete(KEY_SIM_OVER + device.getId());
                }
            } else {
                next = cur + (ThreadLocalRandom.current().nextDouble() * 1.2 - 0.6);
                // 5% 概率进入超温模式
                if (ThreadLocalRandom.current().nextDouble() < 0.05) {
                    redisTemplate.opsForValue().set(KEY_SIM_OVER + device.getId(), true);
                    next = ThreadLocalRandom.current().nextBoolean() ? min - (1 + ThreadLocalRandom.current().nextDouble() * 3)
                            : max + (1 + ThreadLocalRandom.current().nextDouble() * 3);
                }
            }
            // 限制在合理范围，避免模拟数据失真
            next = Math.max(min - 8, Math.min(max + 8, next));
            next = Math.round(next * 100) / 100.0;

            redisTemplate.opsForValue().set(curKey, next);
            redisTemplate.opsForHash().put(LiveService.KEY_LATEST, String.valueOf(device.getId()), next + ":" + epoch);

            TempRecord record = new TempRecord();
            record.setCategoryCode(device.getCategoryCode());
            record.setDeviceId(device.getId());
            record.setDeviceCode(device.getDeviceCode());
            record.setBizType("DEVICE");
            record.setTempValue(next);
            record.setCollectTime(LocalDateTime.now());
            record.setCreateTime(LocalDateTime.now());
            batch.add(record);
        }
        if (!batch.isEmpty()) {
            for (TempRecord record : batch) {
                tempRecordMapper.insert(record);
            }
        }
    }
}
