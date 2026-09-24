package com.coldchain.drug.controller;

import com.coldchain.common.PageResult;
import com.coldchain.common.Result;
import com.coldchain.drug.entity.DrugBatch;
import com.coldchain.drug.service.DrugService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 药品批次管理（M2 药品合规域）
 */
@RestController
@RequestMapping("/api/drug/batch")
@RequiredArgsConstructor
public class DrugBatchController {

    private final DrugService drugService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('drug:batch:list')")
    public Result<PageResult<DrugBatch>> page(@RequestParam(defaultValue = "1") int current,
                                              @RequestParam(defaultValue = "10") int size,
                                              @RequestParam(required = false) String categoryCode,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) Integer status) {
        return Result.success(drugService.page(current, size, categoryCode, keyword, status));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('drug:batch:list')")
    public Result<DrugBatch> detail(@PathVariable Long id) {
        return Result.success(drugService.detail(id));
    }

    @GetMapping("/temp-summary")
    @PreAuthorize("hasAuthority('drug:batch:list')")
    public Result<Map<String, Object>> tempSummary(@RequestParam(defaultValue = "drug") String categoryCode) {
        return Result.success(drugService.tempSummary(categoryCode));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('drug:batch:add')")
    public Result<Void> create(@RequestBody DrugBatch batch) {
        drugService.create(batch);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("hasAuthority('drug:batch:edit')")
    public Result<Void> update(@RequestBody DrugBatch batch) {
        drugService.update(batch);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('drug:batch:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        drugService.delete(id);
        return Result.success();
    }
}
