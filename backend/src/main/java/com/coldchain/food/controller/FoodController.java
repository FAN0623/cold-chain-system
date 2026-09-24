package com.coldchain.food.controller;

import com.coldchain.common.PageResult;
import com.coldchain.common.Result;
import com.coldchain.food.entity.FoodBatch;
import com.coldchain.food.service.FoodService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 食品批次 + 追溯链 + 溯源报表
 */
@RestController
@RequestMapping("/api/food/batch")
@RequiredArgsConstructor
public class FoodController {

    private final FoodService foodService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('food:batch:list')")
    public Result<PageResult<FoodBatch>> page(@RequestParam(defaultValue = "1") int current,
                                              @RequestParam(defaultValue = "10") int size,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) Integer status) {
        return Result.success(foodService.page(current, size, keyword, status));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('food:batch:list')")
    public Result<FoodBatch> detail(@PathVariable Long id) {
        return Result.success(foodService.detail(id));
    }

    @GetMapping("/trace/{batchNo}")
    @PreAuthorize("hasAuthority('food:batch:list')")
    public Result<Map<String, Object>> traceChain(@PathVariable String batchNo) {
        return Result.success(foodService.traceChain(batchNo));
    }

    @GetMapping("/report")
    @PreAuthorize("hasAuthority('food:report:list')")
    public Result<Map<String, Object>> report() {
        return Result.success(foodService.report());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('food:batch:add')")
    public Result<Void> create(@RequestBody FoodBatch batch) {
        foodService.create(batch);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("hasAuthority('food:batch:edit')")
    public Result<Void> update(@RequestBody FoodBatch batch) {
        foodService.update(batch);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('food:batch:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        foodService.delete(id);
        return Result.success();
    }
}
