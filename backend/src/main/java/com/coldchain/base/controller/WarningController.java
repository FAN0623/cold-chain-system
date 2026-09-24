package com.coldchain.base.controller;

import com.coldchain.base.entity.WarningHandleLog;
import com.coldchain.base.entity.WarningRecord;
import com.coldchain.base.entity.WarningRule;
import com.coldchain.base.service.WarningService;
import com.coldchain.common.PageResult;
import com.coldchain.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 超温预警：规则管理 + 预警记录 + 处置闭环
 */
@RestController
@RequestMapping("/api/base/warning")
@RequiredArgsConstructor
public class WarningController {

    private final WarningService warningService;

    // ---------- 规则 ----------

    @GetMapping("/rule/page")
    @PreAuthorize("hasAuthority('warning:rule')")
    public Result<PageResult<WarningRule>> pageRules(@RequestParam(defaultValue = "1") int current,
                                                     @RequestParam(defaultValue = "10") int size,
                                                     @RequestParam(required = false) String categoryCode) {
        return Result.success(warningService.pageRules(current, size, categoryCode));
    }

    @PostMapping("/rule")
    @PreAuthorize("hasAuthority('warning:rule')")
    public Result<Void> saveRule(@RequestBody WarningRule rule) {
        warningService.saveRule(rule);
        return Result.success();
    }

    @PutMapping("/rule")
    @PreAuthorize("hasAuthority('warning:rule')")
    public Result<Void> updateRule(@RequestBody WarningRule rule) {
        warningService.updateRule(rule);
        return Result.success();
    }

    @DeleteMapping("/rule/{id}")
    @PreAuthorize("hasAuthority('warning:rule')")
    public Result<Void> deleteRule(@PathVariable Long id) {
        warningService.deleteRule(id);
        return Result.success();
    }

    // ---------- 预警记录与处置 ----------

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('warning:list')")
    public Result<PageResult<WarningRecord>> pageWarnings(@RequestParam(defaultValue = "1") int current,
                                                          @RequestParam(defaultValue = "10") int size,
                                                          @RequestParam(required = false) String categoryCode,
                                                          @RequestParam(required = false) Integer status) {
        return Result.success(warningService.pageWarnings(current, size, categoryCode, status));
    }

    @GetMapping("/{id}/logs")
    @PreAuthorize("hasAuthority('warning:list')")
    public Result<List<WarningHandleLog>> handleLogs(@PathVariable Long id) {
        return Result.success(warningService.handleLogs(id));
    }

    /**
     * 处置：action = CLOSE关闭 / MARK_FALSE误报 / ESCALATE升级
     */
    @PutMapping("/{id}/handle")
    @PreAuthorize("hasAuthority('warning:handle')")
    public Result<Void> handle(@PathVariable Long id, @RequestBody Map<String, String> body) {
        warningService.handle(id, body.get("action"), body.get("remark"));
        return Result.success();
    }
}
