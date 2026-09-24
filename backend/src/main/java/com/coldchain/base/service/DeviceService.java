package com.coldchain.base.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coldchain.base.entity.Device;
import com.coldchain.base.mapper.DeviceMapper;
import com.coldchain.common.BusinessException;
import com.coldchain.common.PageResult;
import com.coldchain.common.ResultCode;
import com.coldchain.system.entity.SysCategory;
import com.coldchain.system.mapper.SysCategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 温控设备服务（公共底座）
 */
@Service
@RequiredArgsConstructor
public class DeviceService {

    private final DeviceMapper deviceMapper;
    private final SysCategoryMapper sysCategoryMapper;

    public PageResult<Device> page(int current, int size, String categoryCode, String keyword, Integer status) {
        Page<Device> page = new Page<>(current, size);
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(categoryCode)) {
            wrapper.eq(Device::getCategoryCode, categoryCode);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Device::getDeviceCode, keyword)
                    .or().like(Device::getDeviceName, keyword));
        }
        if (status != null) {
            wrapper.eq(Device::getStatus, status);
        }
        wrapper.orderByAsc(Device::getId);
        return PageResult.of(deviceMapper.selectPage(page, wrapper));
    }

    public List<Device> listEnabled(String categoryCode) {
        return deviceMapper.selectList(new LambdaQueryWrapper<Device>()
                .eq(Device::getCategoryCode, categoryCode)
                .eq(Device::getStatus, 1));
    }

    public void create(Device device) {
        if (!StringUtils.hasText(device.getCategoryCode()) || !StringUtils.hasText(device.getDeviceCode())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "品类与设备编号必填");
        }
        Long count = deviceMapper.selectCount(new LambdaQueryWrapper<Device>()
                .eq(Device::getCategoryCode, device.getCategoryCode())
                .eq(Device::getDeviceCode, device.getDeviceCode()));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.DATA_EXISTS, "同品类下设备编号已存在");
        }
        fillDefaultTemp(device);
        if (device.getStatus() == null) {
            device.setStatus(1);
        }
        if (device.getSimEnabled() == null) {
            device.setSimEnabled(1);
        }
        deviceMapper.insert(device);
    }

    public void update(Device device) {
        Device exist = deviceMapper.selectById(device.getId());
        if (exist == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "设备不存在");
        }
        fillDefaultTemp(device);
        deviceMapper.updateById(device);
    }

    public void delete(Long id) {
        deviceMapper.deleteById(id);
    }

    public void changeStatus(Long id, Integer status) {
        Device device = new Device();
        device.setId(id);
        device.setStatus(status);
        deviceMapper.updateById(device);
    }

    /** 设备温区为空时回填品类默认温区 */
    private void fillDefaultTemp(Device device) {
        if (device.getMinTemp() != null && device.getMaxTemp() != null) {
            return;
        }
        SysCategory category = sysCategoryMapper.selectOne(new LambdaQueryWrapper<SysCategory>()
                .eq(SysCategory::getCategoryCode, device.getCategoryCode()));
        if (category == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "品类不存在");
        }
        if (device.getMinTemp() == null) {
            device.setMinTemp(category.getDefaultMinTemp());
        }
        if (device.getMaxTemp() == null) {
            device.setMaxTemp(category.getDefaultMaxTemp());
        }
    }
}
