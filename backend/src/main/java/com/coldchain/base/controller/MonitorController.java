package com.coldchain.base.controller;

import com.coldchain.base.dto.LiveDeviceVO;
import com.coldchain.base.service.LiveService;
import com.coldchain.base.service.SsePushService;
import com.coldchain.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;

/**
 * 实时温度监控（REST + SSE 推送）
 */
@RestController
@RequestMapping("/api/base/monitor")
@RequiredArgsConstructor
public class MonitorController {

    private final LiveService liveService;
    private final SsePushService ssePushService;

    /**
     * 实时监控数据（轮询兜底；页面优先走 SSE）
     */
    @GetMapping("/live")
    @PreAuthorize("hasAuthority('monitor:live')")
    public Result<List<LiveDeviceVO>> live(@RequestParam String categoryCode) {
        return Result.success(liveService.live(categoryCode));
    }

    /**
     * SSE 实时推送：首次连接立即推送一帧，之后由采集任务广播
     */
    @GetMapping("/stream")
    @PreAuthorize("hasAuthority('monitor:live')")
    public SseEmitter stream(@RequestParam String categoryCode) {
        SseEmitter emitter = new SseEmitter(0L);
        ssePushService.register(emitter);
        try {
            emitter.send(SseEmitter.event().name("live").data(liveService.live(categoryCode)));
        } catch (IOException ignored) {
            ssePushService.remove(emitter);
        }
        return emitter;
    }
}
