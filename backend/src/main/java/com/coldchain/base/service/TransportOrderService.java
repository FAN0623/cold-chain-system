package com.coldchain.base.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coldchain.base.entity.GpsPoint;
import com.coldchain.base.entity.TransportOrder;
import com.coldchain.base.entity.WarningRecord;
import com.coldchain.base.mapper.GpsPointMapper;
import com.coldchain.base.mapper.TransportOrderMapper;
import com.coldchain.base.mapper.WarningRecordMapper;
import com.coldchain.common.BusinessException;
import com.coldchain.common.PageResult;
import com.coldchain.common.ResultCode;
import com.coldchain.security.SecurityUtils;
import com.coldchain.system.entity.SysCategory;
import com.coldchain.system.mapper.SysCategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 运输订单服务：全生命周期（待调度→待发运→运输中→完成/异常）+ 轨迹
 */
@Service
@RequiredArgsConstructor
public class TransportOrderService {

    private final TransportOrderMapper transportOrderMapper;
    private final GpsPointMapper gpsPointMapper;
    private final WarningRecordMapper warningRecordMapper;
    private final SysCategoryMapper sysCategoryMapper;

    public PageResult<TransportOrder> page(int current, int size, String categoryCode, Integer status,
                                           String keyword, boolean driverOnly) {
        Page<TransportOrder> page = new Page<>(current, size);
        LambdaQueryWrapper<TransportOrder> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(categoryCode)) {
            wrapper.eq(TransportOrder::getCategoryCode, categoryCode);
        }
        if (status != null) {
            wrapper.eq(TransportOrder::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(TransportOrder::getOrderNo, keyword)
                    .or().like(TransportOrder::getGoodsName, keyword));
        }
        // 数据权限：司机仅见本人运单
        if (driverOnly) {
            wrapper.eq(TransportOrder::getDriverId, SecurityUtils.getUserId());
        }
        wrapper.orderByDesc(TransportOrder::getCreateTime);
        return PageResult.of(transportOrderMapper.selectPage(page, wrapper));
    }

    public TransportOrder detail(Long id) {
        return transportOrderMapper.selectById(id);
    }

    @Transactional
    public void create(TransportOrder order) {
        if (!StringUtils.hasText(order.getCategoryCode())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "品类必填");
        }
        fillDefaultTemp(order);
        order.setOrderNo(generateOrderNo());
        order.setStatus(0);
        order.setTempOk(1);
        transportOrderMapper.insert(order);
    }

    @Transactional
    public void update(TransportOrder order) {
        TransportOrder exist = transportOrderMapper.selectById(order.getId());
        if (exist == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "运单不存在");
        }
        if (exist.getStatus() != 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "仅待调度运单可修改");
        }
        order.setOrderNo(null);
        fillDefaultTemp(order);
        transportOrderMapper.updateById(order);
    }

    /** 温区为空时回填品类默认温区 */
    private void fillDefaultTemp(TransportOrder order) {
        if (order.getMinTemp() != null && order.getMaxTemp() != null) {
            return;
        }
        SysCategory category = sysCategoryMapper.selectOne(
                new LambdaQueryWrapper<SysCategory>().eq(SysCategory::getCategoryCode, order.getCategoryCode()));
        if (category == null) {
            return;
        }
        if (order.getMinTemp() == null) {
            order.setMinTemp(category.getDefaultMinTemp());
        }
        if (order.getMaxTemp() == null) {
            order.setMaxTemp(category.getDefaultMaxTemp());
        }
    }

    @Transactional
    public void delete(Long id) {
        TransportOrder exist = transportOrderMapper.selectById(id);
        if (exist != null && exist.getStatus() != 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "仅待调度运单可删除");
        }
        transportOrderMapper.deleteById(id);
    }

    /** 调度：指派司机/车辆/设备 → 待发运 */
    @Transactional
    public void dispatch(Long id, TransportOrder assign) {
        TransportOrder order = transportOrderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "运单不存在");
        }
        if (order.getStatus() != 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "仅待调度运单可调度");
        }
        TransportOrder update = new TransportOrder();
        update.setId(id);
        update.setDriverId(assign.getDriverId());
        update.setDriverName(assign.getDriverName());
        update.setVehicleNo(assign.getVehicleNo());
        update.setDeviceId(assign.getDeviceId());
        update.setPlanStart(assign.getPlanStart());
        update.setPlanEnd(assign.getPlanEnd());
        update.setStatus(1);
        transportOrderMapper.updateById(update);
    }

    /** 发运：待发运 → 运输中 */
    @Transactional
    public void start(Long id) {
        TransportOrder order = transportOrderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "运单不存在");
        }
        if (order.getStatus() != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "仅待发运运单可发运");
        }
        TransportOrder update = new TransportOrder();
        update.setId(id);
        update.setStatus(2);
        update.setActualStart(LocalDateTime.now());
        transportOrderMapper.updateById(update);
    }

    /** 完成：运输中 → 完成，温度达标判定 */
    @Transactional
    public void complete(Long id) {
        TransportOrder order = transportOrderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "运单不存在");
        }
        if (order.getStatus() != 2) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "仅运输中运单可完成");
        }
        TransportOrder update = new TransportOrder();
        update.setId(id);
        update.setStatus(3);
        update.setActualEnd(LocalDateTime.now());
        if (order.getDeviceId() != null) {
            Long warnCount = warningRecordMapper.selectCount(new LambdaQueryWrapper<WarningRecord>()
                    .eq(WarningRecord::getDeviceId, order.getDeviceId())
                    .between(WarningRecord::getStartTime, order.getActualStart(), LocalDateTime.now())
                    .notIn(WarningRecord::getStatus, 3));
            update.setTempOk(warnCount != null && warnCount > 0 ? 0 : 1);
        }
        transportOrderMapper.updateById(update);
    }

    /** 标记异常（如持续超温无法处置） */
    @Transactional
    public void abnormal(Long id, String remark) {
        TransportOrder order = transportOrderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "运单不存在");
        }
        TransportOrder update = new TransportOrder();
        update.setId(id);
        update.setStatus(4);
        update.setRemark(remark);
        transportOrderMapper.updateById(update);
    }

    /** 轨迹点列表 */
    public List<GpsPoint> track(Long orderId) {
        return gpsPointMapper.selectList(new LambdaQueryWrapper<GpsPoint>()
                .eq(GpsPoint::getOrderId, orderId)
                .orderByAsc(GpsPoint::getRecordTime));
    }

    private String generateOrderNo() {
        return "CC" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }
}
