package com.coldchain.food.controller;

import com.coldchain.common.PageResult;
import com.coldchain.common.Result;
import com.coldchain.food.entity.OriginBase;
import com.coldchain.food.service.OriginService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 产地管理（M3 食品溯源域）
 */
@RestController
@RequestMapping("/api/food/origin")
@RequiredArgsConstructor
public class OriginController {

    private final OriginService originService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('food:origin:list')")
    public Result<PageResult<OriginBase>> page(@RequestParam(defaultValue = "1") int current,
                                               @RequestParam(defaultValue = "10") int size,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Integer status) {
        return Result.success(originService.page(current, size, keyword, status));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('food:origin:add')")
    public Result<Void> create(@RequestBody OriginBase origin) {
        originService.create(origin);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("hasAuthority('food:origin:edit')")
    public Result<Void> update(@RequestBody OriginBase origin) {
        originService.update(origin);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('food:origin:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        originService.delete(id);
        return Result.success();
    }
}
