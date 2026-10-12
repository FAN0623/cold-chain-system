package com.coldchain.base.task;

import com.coldchain.base.service.WarningMailService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 超温邮件提醒任务：每分钟扫描持续超温 ≥5 分钟（300s）且未提醒过的待处置预警，发送邮件并标记（幂等）
 */
@Component
@RequiredArgsConstructor
public class WarningMailTask {

    private final WarningMailService warningMailService;

    @Scheduled(fixedDelay = 60000, initialDelay = 30000)
    public void send() {
        warningMailService.sendPending();
    }
}
