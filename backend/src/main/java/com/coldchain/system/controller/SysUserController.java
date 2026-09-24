package com.coldchain.system.controller;

import com.coldchain.common.PageResult;
import com.coldchain.common.Result;
import com.coldchain.system.entity.SysUser;
import com.coldchain.system.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 用户管理
 */
@RestController
@RequestMapping("/api/system/user")
@RequiredArgsConstructor
public class SysUserController {

    private final SysUserService sysUserService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('system:user:list')")
    public Result<PageResult<SysUser>> page(@RequestParam(defaultValue = "1") int current,
                                            @RequestParam(defaultValue = "10") int size,
                                            @RequestParam(required = false) String username,
                                            @RequestParam(required = false) Integer status) {
        return Result.success(sysUserService.page(current, size, username, status));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('system:user:add')")
    public Result<Void> create(@RequestBody SysUser user,
                               @RequestParam(required = false) List<Long> roleIds) {
        sysUserService.createUser(user, roleIds);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("hasAuthority('system:user:edit')")
    public Result<Void> update(@RequestBody SysUser user) {
        sysUserService.updateUser(user);
        return Result.success();
    }

    @DeleteMapping("/{userId}")
    @PreAuthorize("hasAuthority('system:user:delete')")
    public Result<Void> delete(@PathVariable Long userId) {
        sysUserService.deleteUser(userId);
        return Result.success();
    }

    @PutMapping("/{userId}/status")
    @PreAuthorize("hasAuthority('system:user:edit')")
    public Result<Void> changeStatus(@PathVariable Long userId, @RequestBody Map<String, Integer> body) {
        sysUserService.changeStatus(userId, body.get("status"));
        return Result.success();
    }

    @PutMapping("/{userId}/password")
    @PreAuthorize("hasAuthority('system:user:resetPwd')")
    public Result<Void> resetPassword(@PathVariable Long userId, @RequestBody Map<String, String> body) {
        sysUserService.resetPassword(userId, body.get("password"));
        return Result.success();
    }

    @PutMapping("/{userId}/roles")
    @PreAuthorize("hasAuthority('system:user:assignRole')")
    public Result<Void> assignRoles(@PathVariable Long userId, @RequestBody List<Long> roleIds) {
        sysUserService.assignRoles(userId, roleIds);
        return Result.success();
    }

    @GetMapping("/{userId}/roles")
    @PreAuthorize("hasAuthority('system:user:list')")
    public Result<List<Long>> getUserRoleIds(@PathVariable Long userId) {
        return Result.success(sysUserService.getUserRoleIds(userId));
    }
}
