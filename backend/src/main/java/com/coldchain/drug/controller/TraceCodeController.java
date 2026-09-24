package com.coldchain.drug.controller;

import com.coldchain.common.PageResult;
import com.coldchain.common.Result;
import com.coldchain.drug.entity.TraceabilityCode;
import com.coldchain.drug.service.TraceCodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 电子追溯码：生成 / 列表 / 扫码查询 / 核销
 */
@RestController
@RequestMapping("/api/drug/trace")
@RequiredArgsConstructor
public class TraceCodeController {

    private final TraceCodeService traceCodeService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('drug:trace:list')")
    public Result<PageResult<TraceabilityCode>> page(@RequestParam(defaultValue = "1") int current,
                                                     @RequestParam(defaultValue = "10") int size,
                                                     @RequestParam(required = false) String batchNo,
                                                     @RequestParam(required = false) String keyword,
                                                     @RequestParam(required = false) Integer status) {
        return Result.success(traceCodeService.page(current, size, batchNo, keyword, status));
    }

    @GetMapping("/batch/{batchId}")
    @PreAuthorize("hasAuthority('drug:trace:list')")
    public Result<List<TraceabilityCode>> listByBatch(@PathVariable Long batchId) {
        return Result.success(traceCodeService.listByBatch(batchId));
    }

    @PostMapping("/generate")
    @PreAuthorize("hasAuthority('drug:trace:add')")
    public Result<Integer> generate(@RequestParam Long batchId, @RequestParam(defaultValue = "5") int count) {
        return Result.success(traceCodeService.generate(batchId, count));
    }

    @GetMapping("/scan")
    @PreAuthorize("hasAuthority('drug:trace:scan')")
    public Result<Map<String, Object>> scan(@RequestParam String code) {
        return Result.success(traceCodeService.scan(code));
    }

    @PutMapping("/{id}/consume")
    @PreAuthorize("hasAuthority('drug:trace:add')")
    public Result<Void> consume(@PathVariable Long id) {
        traceCodeService.consume(id);
        return Result.success();
    }
}
