package com.coldchain.system.controller;

import com.coldchain.common.PageResult;
import com.coldchain.common.Result;
import com.coldchain.system.entity.SysDictData;
import com.coldchain.system.entity.SysDictType;
import com.coldchain.system.service.SysDictService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 数据字典管理
 */
@RestController
@RequestMapping("/api/system/dict")
@RequiredArgsConstructor
public class SysDictController {

    private final SysDictService sysDictService;

    // ---------- 类型 ----------

    @GetMapping("/type/page")
    @PreAuthorize("hasAuthority('system:dict:list')")
    public Result<PageResult<SysDictType>> pageType(@RequestParam(defaultValue = "1") int current,
                                                    @RequestParam(defaultValue = "10") int size,
                                                    @RequestParam(required = false) String dictName) {
        return Result.success(sysDictService.pageType(current, size, dictName));
    }

    @PostMapping("/type")
    @PreAuthorize("hasAuthority('system:dict:add')")
    public Result<Void> createType(@RequestBody SysDictType type) {
        sysDictService.saveType(type);
        return Result.success();
    }

    @PutMapping("/type")
    @PreAuthorize("hasAuthority('system:dict:edit')")
    public Result<Void> updateType(@RequestBody SysDictType type) {
        sysDictService.updateType(type);
        return Result.success();
    }

    @DeleteMapping("/type/{id}")
    @PreAuthorize("hasAuthority('system:dict:delete')")
    public Result<Void> deleteType(@PathVariable Long id) {
        sysDictService.deleteType(id);
        return Result.success();
    }

    // ---------- 数据项 ----------

    @GetMapping("/data/page")
    @PreAuthorize("hasAuthority('system:dict:list')")
    public Result<PageResult<SysDictData>> pageData(@RequestParam(defaultValue = "1") int current,
                                                    @RequestParam(defaultValue = "10") int size,
                                                    @RequestParam String dictType) {
        return Result.success(sysDictService.pageData(current, size, dictType));
    }

    /**
     * 按类型取字典项（前端下拉通用，登录即可用）
     */
    @GetMapping("/data/type/{dictType}")
    public Result<List<SysDictData>> listDataByType(@PathVariable String dictType) {
        return Result.success(sysDictService.listDataByType(dictType));
    }

    @PostMapping("/data")
    @PreAuthorize("hasAuthority('system:dict:add')")
    public Result<Void> createData(@RequestBody SysDictData data) {
        sysDictService.saveData(data);
        return Result.success();
    }

    @PutMapping("/data")
    @PreAuthorize("hasAuthority('system:dict:edit')")
    public Result<Void> updateData(@RequestBody SysDictData data) {
        sysDictService.updateData(data);
        return Result.success();
    }

    @DeleteMapping("/data/{id}")
    @PreAuthorize("hasAuthority('system:dict:delete')")
    public Result<Void> deleteData(@PathVariable Long id) {
        sysDictService.deleteData(id);
        return Result.success();
    }
}
