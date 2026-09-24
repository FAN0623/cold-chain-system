package com.coldchain.base.controller;

import com.coldchain.base.dto.TempStatRow;
import com.coldchain.base.mapper.TempRecordMapper;
import com.coldchain.base.mapper.WarningRecordMapper;
import com.coldchain.base.service.DeviceService;
import com.coldchain.common.Result;
import com.coldchain.system.entity.SysCategory;
import com.coldchain.system.mapper.SysCategoryMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 温度报表：按天×设备聚合统计 + 品类概览
 */
@RestController
@RequestMapping("/api/base/report")
@RequiredArgsConstructor
public class ReportController {

    private final TempRecordMapper tempRecordMapper;
    private final WarningRecordMapper warningRecordMapper;
    private final SysCategoryMapper sysCategoryMapper;
    private final DeviceService deviceService;

    @GetMapping("/temp")
    @PreAuthorize("hasAuthority('report:list')")
    public Result<Map<String, Object>> tempStatistics(@RequestParam String categoryCode,
                                                      @RequestParam(required = false) Long deviceId,
                                                      @RequestParam String startDate,
                                                      @RequestParam String endDate) {
        SysCategory category = sysCategoryMapper.selectOne(new LambdaQueryWrapper<SysCategory>()
                .eq(SysCategory::getCategoryCode, categoryCode));
        if (category == null) {
            return Result.success(Map.of());
        }
        LocalDateTime start = LocalDate.parse(startDate).atStartOfDay();
        LocalDateTime end = LocalDate.parse(endDate).atTime(23, 59, 59);
        List<TempStatRow> rows = tempRecordMapper.selectTempStatistics(
                categoryCode, deviceId, category.getDefaultMinTemp(), category.getDefaultMaxTemp(), start, end);

        // 概览：总记录 / 超温记录 / 合格率 / 活动预警数
        long totalCount = rows.stream().mapToLong(r -> r.getTotalCount() == null ? 0 : r.getTotalCount()).sum();
        long overCount = rows.stream().mapToLong(r -> r.getOverCount() == null ? 0 : r.getOverCount()).sum();
        Long activeWarn = warningRecordMapper.selectCount(new LambdaQueryWrapper<com.coldchain.base.entity.WarningRecord>()
                .eq(com.coldchain.base.entity.WarningRecord::getCategoryCode, categoryCode)
                .in(com.coldchain.base.entity.WarningRecord::getStatus, 0, 1)
                .between(com.coldchain.base.entity.WarningRecord::getStartTime, start, end));
        Map<String, Object> result = new HashMap<>();
        result.put("rows", rows);
        result.put("totalCount", totalCount);
        result.put("overCount", overCount);
        result.put("passRate", totalCount == 0 ? 100.0 : Math.round((totalCount - overCount) * 10000.0 / totalCount) / 100.0);
        result.put("activeWarn", activeWarn == null ? 0 : activeWarn);
        result.put("minTemp", category.getDefaultMinTemp());
        result.put("maxTemp", category.getDefaultMaxTemp());
        result.put("deviceCount", deviceService.listEnabled(categoryCode).size());
        return Result.success(result);
    }
}
