package com.coldchain.base.controller;

import com.coldchain.base.entity.GpsPoint;
import com.coldchain.base.entity.TransportOrder;
import com.coldchain.base.service.TransportOrderService;
import com.coldchain.common.PageResult;
import com.coldchain.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 运输订单：全生命周期调度 + 轨迹
 */
@RestController
@RequestMapping("/api/base/order")
@RequiredArgsConstructor
public class TransportOrderController {

    private final TransportOrderService transportOrderService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('order:list')")
    public Result<PageResult<TransportOrder>> page(@RequestParam(defaultValue = "1") int current,
                                                   @RequestParam(defaultValue = "10") int size,
                                                   @RequestParam(required = false) String categoryCode,
                                                   @RequestParam(required = false) Integer status,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(defaultValue = "false") boolean driverOnly) {
        return Result.success(transportOrderService.page(current, size, categoryCode, status, keyword, driverOnly));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('order:list')")
    public Result<TransportOrder> detail(@PathVariable Long id) {
        return Result.success(transportOrderService.detail(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('order:add')")
    public Result<Void> create(@RequestBody TransportOrder order) {
        transportOrderService.create(order);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("hasAuthority('order:edit')")
    public Result<Void> update(@RequestBody TransportOrder order) {
        transportOrderService.update(order);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('order:edit')")
    public Result<Void> delete(@PathVariable Long id) {
        transportOrderService.delete(id);
        return Result.success();
    }

    /** 调度：指派司机/车辆/设备 */
    @PutMapping("/{id}/dispatch")
    @PreAuthorize("hasAuthority('order:dispatch')")
    public Result<Void> dispatch(@PathVariable Long id, @RequestBody TransportOrder assign) {
        transportOrderService.dispatch(id, assign);
        return Result.success();
    }

    @PutMapping("/{id}/start")
    @PreAuthorize("hasAuthority('order:start')")
    public Result<Void> start(@PathVariable Long id) {
        transportOrderService.start(id);
        return Result.success();
    }

    @PutMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('order:complete')")
    public Result<Void> complete(@PathVariable Long id) {
        transportOrderService.complete(id);
        return Result.success();
    }

    @PutMapping("/{id}/abnormal")
    @PreAuthorize("hasAuthority('order:complete')")
    public Result<Void> abnormal(@PathVariable Long id, @RequestBody Map<String, String> body) {
        transportOrderService.abnormal(id, body.get("remark"));
        return Result.success();
    }

    /** 轨迹点（前端地图/曲线） */
    @GetMapping("/{id}/track")
    @PreAuthorize("hasAuthority('order:list')")
    public Result<List<GpsPoint>> track(@PathVariable Long id) {
        return Result.success(transportOrderService.track(id));
    }
}
