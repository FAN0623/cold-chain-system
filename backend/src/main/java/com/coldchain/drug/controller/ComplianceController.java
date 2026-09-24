package com.coldchain.drug.controller;

import com.coldchain.common.PageResult;
import com.coldchain.common.Result;
import com.coldchain.drug.entity.ComplianceCheck;
import com.coldchain.drug.service.ComplianceService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 药品合规检查：检查单 + 温控自动判定 + 人工确认
 */
@RestController
@RequestMapping("/api/drug/check")
@RequiredArgsConstructor
public class ComplianceController {

    private final ComplianceService complianceService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('drug:check:list')")
    public Result<PageResult<ComplianceCheck>> page(@RequestParam(defaultValue = "1") int current,
                                                    @RequestParam(defaultValue = "10") int size,
                                                    @RequestParam(required = false) String batchNo,
                                                    @RequestParam(required = false) String checkType,
                                                    @RequestParam(required = false) Integer result) {
        return Result.success(complianceService.page(current, size, batchNo, checkType, result));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('drug:check:add')")
    public Result<ComplianceCheck> create(@RequestBody ComplianceCheck check) {
        return Result.success(complianceService.create(check));
    }

    @PutMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('drug:check:confirm')")
    public Result<Void> confirm(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Integer result = body.get("result") == null ? null : Integer.valueOf(body.get("result").toString());
        String remark = body.get("remark") == null ? null : body.get("remark").toString();
        complianceService.confirm(id, result, remark);
        return Result.success();
    }
}
