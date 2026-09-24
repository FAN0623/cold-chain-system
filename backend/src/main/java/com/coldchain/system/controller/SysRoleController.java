package com.coldchain.system.controller;

import com.coldchain.common.PageResult;
import com.coldchain.common.Result;
import com.coldchain.system.entity.SysRole;
import com.coldchain.system.service.SysRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 角色管理
 */
@RestController
@RequestMapping("/api/system/role")
@RequiredArgsConstructor
public class SysRoleController {

    private final SysRoleService sysRoleService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('system:role:list')")
    public Result<PageResult<SysRole>> page(@RequestParam(defaultValue = "1") int current,
                                            @RequestParam(defaultValue = "10") int size,
                                            @RequestParam(required = false) String roleName) {
        return Result.success(sysRoleService.page(current, size, roleName));
    }

    @GetMapping("/all")
    public Result<List<SysRole>> listAll() {
        return Result.success(sysRoleService.listAll());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('system:role:add')")
    public Result<Void> create(@RequestBody SysRole role) {
        sysRoleService.saveRole(role);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("hasAuthority('system:role:edit')")
    public Result<Void> update(@RequestBody SysRole role) {
        sysRoleService.updateRole(role);
        return Result.success();
    }

    @DeleteMapping("/{roleId}")
    @PreAuthorize("hasAuthority('system:role:delete')")
    public Result<Void> delete(@PathVariable Long roleId) {
        sysRoleService.deleteRole(roleId);
        return Result.success();
    }

    @PutMapping("/{roleId}/menus")
    @PreAuthorize("hasAuthority('system:role:assignMenu')")
    public Result<Void> assignMenus(@PathVariable Long roleId, @RequestBody List<Long> menuIds) {
        sysRoleService.assignMenus(roleId, menuIds);
        return Result.success();
    }

    @GetMapping("/{roleId}/menus")
    @PreAuthorize("hasAuthority('system:role:list')")
    public Result<List<Long>> getRoleMenuIds(@PathVariable Long roleId) {
        return Result.success(sysRoleService.getRoleMenuIds(roleId));
    }
}
