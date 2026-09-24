package com.coldchain.system.controller;

import com.coldchain.common.Result;
import com.coldchain.system.entity.SysCategory;
import com.coldchain.system.service.SysCategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 品类管理（扩容核心入口）
 */
@RestController
@RequestMapping("/api/system/category")
@RequiredArgsConstructor
public class SysCategoryController {

    private final SysCategoryService sysCategoryService;

    /**
     * 启用品类（前端 Tab/下拉，登录即可用）
     */
    @GetMapping("/enabled")
    public Result<List<SysCategory>> listEnabled() {
        return Result.success(sysCategoryService.listEnabled());
    }

    @GetMapping("/all")
    @PreAuthorize("hasAuthority('system:category:list')")
    public Result<List<SysCategory>> listAll() {
        return Result.success(sysCategoryService.listAll());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('system:category:add')")
    public Result<Void> create(@RequestBody SysCategory category) {
        sysCategoryService.saveCategory(category);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("hasAuthority('system:category:edit')")
    public Result<Void> update(@RequestBody SysCategory category) {
        sysCategoryService.updateCategory(category);
        return Result.success();
    }

    /**
     * 运行时启停品类
     */
    @PutMapping("/{id}/toggle")
    @PreAuthorize("hasAuthority('system:category:edit')")
    public Result<Void> toggle(@PathVariable Long id) {
        sysCategoryService.toggleEnabled(id);
        return Result.success();
    }
}
