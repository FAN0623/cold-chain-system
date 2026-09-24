package com.coldchain.food.controller;

import com.coldchain.common.Result;
import com.coldchain.food.service.ScanService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 消费者扫码溯源（公开接口，免登录）——食品包装溯源码扫码入口
 */
@RestController
@RequestMapping("/api/public/scan")
@RequiredArgsConstructor
public class ScanController {

    private final ScanService scanService;

    @GetMapping("/{code}")
    public Result<Map<String, Object>> scan(@PathVariable String code, HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        return Result.success(scanService.scan(code, ip));
    }
}
