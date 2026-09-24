package com.coldchain.base.service;

import com.coldchain.base.dto.LiveDeviceVO;
import com.coldchain.base.entity.Device;
import com.coldchain.base.mapper.DeviceMapper;
import com.coldchain.base.mapper.TempRecordMapper;
import com.coldchain.system.entity.SysCategory;
import com.coldchain.system.mapper.SysCategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * 实时监控服务：Redis 最新温度优先，缺省回查数据库
 */
@Service
@RequiredArgsConstructor
public class LiveService {

    public static final String KEY_LATEST = "cc:temp:latest";
    public static final String KEY_CUR = "cc:temp:cur:";
    public static final String KEY_OVER = "cc:temp:over:";
    public static final String KEY_WARN_ACTIVE = "cc:warn:active:";

    private final DeviceMapper deviceMapper;
    private final TempRecordMapper tempRecordMapper;
    private final SysCategoryMapper sysCategoryMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    public List<LiveDeviceVO> live(String categoryCode) {
        List<Device> devices = deviceMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Device>()
                        .eq(Device::getCategoryCode, categoryCode)
                        .orderByAsc(Device::getId));
        SysCategory category = sysCategoryMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysCategory>()
                        .eq(SysCategory::getCategoryCode, categoryCode));
        List<LiveDeviceVO> result = new ArrayList<>();
        for (Device device : devices) {
            LiveDeviceVO vo = new LiveDeviceVO();
            vo.setDeviceId(device.getId());
            vo.setDeviceCode(device.getDeviceCode());
            vo.setDeviceName(device.getDeviceName());
            vo.setDeviceType(device.getDeviceType());
            double min = device.getMinTemp() != null ? device.getMinTemp()
                    : (category != null ? category.getDefaultMinTemp() : -18);
            double max = device.getMaxTemp() != null ? device.getMaxTemp()
                    : (category != null ? category.getDefaultMaxTemp() : 8);
            vo.setMinTemp(min);
            vo.setMaxTemp(max);
            vo.setStatus(device.getStatus());

            // Redis 最新温度
            Object latest = redisTemplate.opsForHash().get(KEY_LATEST, String.valueOf(device.getId()));
            if (latest != null) {
                String[] parts = String.valueOf(latest).split(":");
                vo.setTemp(Double.parseDouble(parts[0]));
                vo.setCollectTime(LocalDateTime.ofInstant(Instant.ofEpochSecond(Long.parseLong(parts[1])), ZoneId.systemDefault()));
            } else {
                var last = tempRecordMapper.selectLatestByDevice(device.getId());
                if (last != null) {
                    vo.setTemp(last.getTempValue());
                    vo.setCollectTime(last.getCollectTime());
                }
            }

            // 温控状态判定
            if (device.getStatus() != 1) {
                vo.setTempStatus(2);
            } else if (vo.getTemp() == null) {
                vo.setTempStatus(2);
            } else if (vo.getTemp() < min || vo.getTemp() > max) {
                vo.setTempStatus(0);
            } else {
                vo.setTempStatus(1);
            }
            // 活动预警等级
            Object warnId = redisTemplate.opsForValue().get(KEY_WARN_ACTIVE + device.getId());
            if (warnId != null) {
                vo.setWarnLevel("ACTIVE");
            }
            result.add(vo);
        }
        return result;
    }
}
