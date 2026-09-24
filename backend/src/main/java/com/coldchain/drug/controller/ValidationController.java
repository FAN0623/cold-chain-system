package com.coldchain.drug.controller;

import com.coldchain.common.PageResult;
import com.coldchain.common.Result;
import com.coldchain.drug.entity.ValidationReport;
import com.coldchain.drug.service.ValidationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 冷链验证报告：CRUD + 审批闭环
 */
@RestController
@RequestMapping("/api/drug/validation")
@RequiredArgsConstructor
public class ValidationController {

    private final ValidationService validationService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('drug:validation:list')")
    public Result<PageResult<ValidationReport>> page(@RequestParam(defaultValue = "1") int current,
                                                     @RequestParam(defaultValue = "10") int size,
                                                     @RequestParam(required = false) String keyword,
                                                     @RequestParam(required = false) Integer auditStatus,
                                                     @RequestParam(required = false) String reportType) {
        return Result.success(validationService.page(current, size, keyword, auditStatus, reportType));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('drug:validation:add')")
    public Result<Void> create(@RequestBody ValidationReport report) {
        validationService.create(report);
        return Result.success();
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('drug:validation:approve')")
    public Result<Void> approve(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        int pass = body.get("pass") == null ? 0 : Integer.parseInt(body.get("pass").toString());
        String remark = body.get("remark") == null ? null : body.get("remark").toString();
        validationService.approve(id, pass, remark);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('drug:validation:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        validationService.delete(id);
        return Result.success();
    }
}
