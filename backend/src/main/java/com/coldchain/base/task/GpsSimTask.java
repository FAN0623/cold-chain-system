package com.coldchain.base.task;

import com.coldchain.base.entity.GpsPoint;
import com.coldchain.base.entity.TransportOrder;
import com.coldchain.base.mapper.GpsPointMapper;
import com.coldchain.base.mapper.TransportOrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 运输轨迹模拟：运输中的运单按起点→终点线性插值 + 噪声生成 GPS 点。
 * 生产环境替换为车辆 GPS 上报，逻辑不变。
 */
@Component
@RequiredArgsConstructor
public class GpsSimTask {

    private static final double DEFAULT_LNG = 116.404;
    private static final double DEFAULT_LAT = 39.915;

    private final TransportOrderMapper transportOrderMapper;
    private final GpsPointMapper gpsPointMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    @Scheduled(fixedDelay = 30000, initialDelay = 15000)
    public void simulate() {
        List<TransportOrder> orders = transportOrderMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<TransportOrder>()
                        .eq(TransportOrder::getStatus, 2));
        if (orders.isEmpty()) {
            return;
        }
        for (TransportOrder order : orders) {
            double fromLng = order.getSourceLng() != null ? order.getSourceLng() : DEFAULT_LNG;
            double fromLat = order.getSourceLat() != null ? order.getSourceLat() : DEFAULT_LAT;
            double toLng = order.getDestLng() != null ? order.getDestLng() : DEFAULT_LNG + 0.05;
            double toLat = order.getDestLat() != null ? order.getDestLat() : DEFAULT_LAT + 0.03;

            String key = "cc:sim:order_progress:" + order.getId();
            Object progressObj = redisTemplate.opsForValue().get(key);
            double progress = progressObj != null ? Double.parseDouble(String.valueOf(progressObj)) : 0;
            progress = Math.min(1, progress + 0.02 + ThreadLocalRandom.current().nextDouble() * 0.04);
            redisTemplate.opsForValue().set(key, progress);

            GpsPoint point = new GpsPoint();
            point.setOrderId(order.getId());
            point.setDeviceId(order.getDeviceId());
            double noiseLng = (ThreadLocalRandom.current().nextDouble() - 0.5) * 0.002;
            double noiseLat = (ThreadLocalRandom.current().nextDouble() - 0.5) * 0.002;
            point.setLng(Math.round((fromLng + (toLng - fromLng) * progress + noiseLng) * 1000000) / 1000000.0);
            point.setLat(Math.round((fromLat + (toLat - fromLat) * progress + noiseLat) * 1000000) / 1000000.0);
            point.setSpeed(Math.round((30 + ThreadLocalRandom.current().nextDouble() * 50) * 100) / 100.0);
            point.setRecordTime(LocalDateTime.now());
            point.setCreateTime(LocalDateTime.now());
            gpsPointMapper.insert(point);

            if (progress >= 1) {
                // 到达目的地：进度复位，等待人工完成
                redisTemplate.delete(key);
            }
        }
    }
}
