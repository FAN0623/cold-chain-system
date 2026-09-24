package com.coldchain.drug.controller;

import com.coldchain.common.PageResult;
import com.coldchain.common.Result;
import com.coldchain.drug.entity.TemperatureDeviation;
import com.coldchain.drug.service.DeviationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 温度偏差管理：登记 → 评估 → 关闭
 */
@RestController
@RequestMapping("/api/drug/deviation")
@RequiredArgsConstructor
public class DeviationController {

    private final DeviationService deviationService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('drug:deviation:list')")
    public Result<PageResult<TemperatureDeviation>> page(@RequestParam(defaultValue = "1") int current,
                                                         @RequestParam(defaultValue = "10") int size,
                                                         @RequestParam(required = false) Integer status,
                                                         @RequestParam(required = false) String level) {
        return Result.success(deviationService.page(current, size, status, level));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('drug:deviation:add')")
    public Result<Void> create(@RequestBody TemperatureDeviation deviation) {
        deviationService.create(deviation);
        return Result.success();
    }

    @PutMapping("/{id}/evaluate")
    @PreAuthorize("hasAuthority('drug:deviation:evaluate')")
    public Result<Void> evaluate(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        String measure = body.get("measure") == null ? null : body.get("measure").toString();
        String remark = body.get("remark") == null ? null : body.get("remark").toString();
        deviationService.evaluate(id, measure, remark);
        return Result.success();
    }

    @PutMapping("/{id}/close")
    @PreAuthorize("hasAuthority('drug:deviation:close')")
    public Result<Void> close(@PathVariable Long id) {
        deviationService.close(id);
        return Result.success();
    }
}
