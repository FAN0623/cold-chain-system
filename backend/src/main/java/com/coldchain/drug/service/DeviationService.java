package com.coldchain.drug.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coldchain.common.BusinessException;
import com.coldchain.common.PageResult;
import com.coldchain.common.ResultCode;
import com.coldchain.drug.entity.TemperatureDeviation;
import com.coldchain.drug.mapper.TemperatureDeviationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 温度偏差服务：登记 → 评估 → 措施 → 关闭（CAPA 闭环）
 */
@Service
@RequiredArgsConstructor
public class DeviationService {

    private final TemperatureDeviationMapper deviationMapper;

    public PageResult<TemperatureDeviation> page(int current, int size, Integer status, String level) {
        Page<TemperatureDeviation> page = new Page<>(current, size);
        LambdaQueryWrapper<TemperatureDeviation> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(TemperatureDeviation::getStatus, status);
        }
        if (StringUtils.hasText(level)) {
            wrapper.eq(TemperatureDeviation::getLevel, level);
        }
        wrapper.orderByDesc(TemperatureDeviation::getHappenTime);
        return PageResult.of(deviationMapper.selectPage(page, wrapper));
    }

    @Transactional
    public void create(TemperatureDeviation deviation) {
        deviation.setCategoryCode("drug");
        if (deviation.getStatus() == null) {
            deviation.setStatus(0); // 待评估
        }
        if (deviation.getLevel() == null) {
            deviation.setLevel("MINOR");
        }
        deviationMapper.insert(deviation);
    }

    /** 评估并给出措施 → 已评估 */
    @Transactional
    public void evaluate(Long id, String measure, String remark) {
        TemperatureDeviation exist = deviationMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "偏差记录不存在");
        }
        TemperatureDeviation update = new TemperatureDeviation();
        update.setId(id);
        update.setMeasure(measure);
        update.setRemark(remark);
        update.setStatus(1);
        deviationMapper.updateById(update);
    }

    /** 关闭 */
    @Transactional
    public void close(Long id) {
        TemperatureDeviation exist = deviationMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "偏差记录不存在");
        }
        TemperatureDeviation update = new TemperatureDeviation();
        update.setId(id);
        update.setStatus(2);
        deviationMapper.updateById(update);
    }
}
