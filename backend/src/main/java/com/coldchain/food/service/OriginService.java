package com.coldchain.food.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coldchain.common.BusinessException;
import com.coldchain.common.PageResult;
import com.coldchain.common.ResultCode;
import com.coldchain.food.entity.OriginBase;
import com.coldchain.food.mapper.OriginBaseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 产地信息服务
 */
@Service
@RequiredArgsConstructor
public class OriginService {

    private final OriginBaseMapper originMapper;

    public PageResult<OriginBase> page(int current, int size, String keyword, Integer status) {
        Page<OriginBase> page = new Page<>(current, size);
        LambdaQueryWrapper<OriginBase> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(OriginBase::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(OriginBase::getOriginName, keyword)
                    .or().like(OriginBase::getOriginCode, keyword));
        }
        wrapper.orderByDesc(OriginBase::getCreateTime);
        return PageResult.of(originMapper.selectPage(page, wrapper));
    }

    @Transactional
    public void create(OriginBase origin) {
        origin.setCategoryCode("food");
        if (origin.getStatus() == null) {
            origin.setStatus(1);
        }
        originMapper.insert(origin);
    }

    @Transactional
    public void update(OriginBase origin) {
        OriginBase exist = originMapper.selectById(origin.getId());
        if (exist == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "产地不存在");
        }
        origin.setOriginCode(null);
        originMapper.updateById(origin);
    }

    @Transactional
    public void delete(Long id) {
        originMapper.deleteById(id);
    }
}
