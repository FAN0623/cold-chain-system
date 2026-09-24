package com.coldchain.food.controller;

import com.coldchain.common.PageResult;
import com.coldchain.common.Result;
import com.coldchain.food.entity.RetailTerminal;
import com.coldchain.food.service.TerminalService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 零售终端管理（含接入审批）
 */
@RestController
@RequestMapping("/api/food/terminal")
@RequiredArgsConstructor
public class TerminalController {

    private final TerminalService terminalService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('food:terminal:list')")
    public Result<PageResult<RetailTerminal>> page(@RequestParam(defaultValue = "1") int current,
                                                   @RequestParam(defaultValue = "10") int size,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) Integer auditStatus) {
        return Result.success(terminalService.page(current, size, keyword, auditStatus));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('food:terminal:add')")
    public Result<Void> create(@RequestBody RetailTerminal terminal) {
        terminalService.create(terminal);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("hasAuthority('food:terminal:edit')")
    public Result<Void> update(@RequestBody RetailTerminal terminal) {
        terminalService.update(terminal);
        return Result.success();
    }

    @PutMapping("/{id}/audit")
    @PreAuthorize("hasAuthority('food:terminal:audit')")
    public Result<Void> audit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        int pass = body.get("pass") == null ? 0 : Integer.parseInt(body.get("pass").toString());
        String remark = body.get("remark") == null ? null : body.get("remark").toString();
        terminalService.audit(id, pass, remark);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('food:terminal:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        terminalService.delete(id);
        return Result.success();
    }
}
