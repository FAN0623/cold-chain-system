package com.coldchain.base.controller;

import com.coldchain.base.entity.Device;
import com.coldchain.base.service.DeviceService;
import com.coldchain.common.PageResult;
import com.coldchain.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 温控设备管理（公共底座）
 */
@RestController
@RequestMapping("/api/base/device")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('device:list')")
    public Result<PageResult<Device>> page(@RequestParam(defaultValue = "1") int current,
                                           @RequestParam(defaultValue = "10") int size,
                                           @RequestParam(required = false) String categoryCode,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) Integer status) {
        return Result.success(deviceService.page(current, size, categoryCode, keyword, status));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('device:add')")
    public Result<Void> create(@RequestBody Device device) {
        deviceService.create(device);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("hasAuthority('device:edit')")
    public Result<Void> update(@RequestBody Device device) {
        deviceService.update(device);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('device:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        deviceService.delete(id);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('device:edit')")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestBody Device body) {
        deviceService.changeStatus(id, body.getStatus());
        return Result.success();
    }
}
