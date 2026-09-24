package com.coldchain.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.coldchain.base.entity.GpsPoint;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface GpsPointMapper extends BaseMapper<GpsPoint> {
}
