package com.coldchain.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.coldchain.base.entity.Device;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DeviceMapper extends BaseMapper<Device> {
}
