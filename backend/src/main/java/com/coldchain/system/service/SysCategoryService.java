package com.coldchain.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.coldchain.common.BusinessException;
import com.coldchain.common.ResultCode;
import com.coldchain.system.entity.SysCategory;
import com.coldchain.system.mapper.SysCategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 品类服务（扩容核心）
 */
@Service
@RequiredArgsConstructor
public class SysCategoryService {

    private final SysCategoryMapper sysCategoryMapper;

    /**
     * 启用的品类列表（下拉、菜单渲染用）
     */
    public List<SysCategory> listEnabled() {
        return sysCategoryMapper.selectList(
                new LambdaQueryWrapper<SysCategory>()
                        .eq(SysCategory::getEnabled, 1)
                        .orderByAsc(SysCategory::getSort));
    }

    public List<SysCategory> listAll() {
        return sysCategoryMapper.selectList(
                new LambdaQueryWrapper<SysCategory>().orderByAsc(SysCategory::getSort));
    }

    public void saveCategory(SysCategory category) {
        Long count = sysCategoryMapper.selectCount(
                new LambdaQueryWrapper<SysCategory>().eq(SysCategory::getCategoryCode, category.getCategoryCode()));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.DATA_EXISTS, "品类编码已存在");
        }
        if (category.getEnabled() == null) {
            category.setEnabled(1);
        }
        sysCategoryMapper.insert(category);
    }

    public void updateCategory(SysCategory category) {
        sysCategoryMapper.updateById(category);
    }

    /**
     * 启用/停用品类（运行时生效，无需重启）
     */
    public void toggleEnabled(Long id) {
        SysCategory category = sysCategoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        SysCategory update = new SysCategory();
        update.setId(id);
        update.setEnabled(category.getEnabled() == 1 ? 0 : 1);
        sysCategoryMapper.updateById(update);
    }
}
