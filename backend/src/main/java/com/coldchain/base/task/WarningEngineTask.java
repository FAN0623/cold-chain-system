package com.coldchain.base.task;

import com.coldchain.base.service.WarningService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 预警判定引擎：周期扫描设备最新温度，超温持续达阈值自动生成预警（幂等）
 */
@Component
@RequiredArgsConstructor
public class WarningEngineTask {

    private final WarningService warningService;

    @Scheduled(fixedDelay = 20000, initialDelay = 10000)
    public void check() {
        warningService.checkWarnings();
    }
}
