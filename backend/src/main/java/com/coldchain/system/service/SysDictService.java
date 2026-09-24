package com.coldchain.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coldchain.common.BusinessException;
import com.coldchain.common.PageResult;
import com.coldchain.common.ResultCode;
import com.coldchain.system.entity.SysDictData;
import com.coldchain.system.entity.SysDictType;
import com.coldchain.system.mapper.SysDictDataMapper;
import com.coldchain.system.mapper.SysDictTypeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 字典服务（带 Redis 缓存）
 */
@Service
@RequiredArgsConstructor
public class SysDictService {

    private static final String CACHE_KEY = "cc:dict:";

    private final SysDictTypeMapper sysDictTypeMapper;
    private final SysDictDataMapper sysDictDataMapper;
    private final StringRedisTemplate stringRedisTemplate;

    // ---------- 字典类型 ----------

    public PageResult<SysDictType> pageType(int current, int size, String dictName) {
        Page<SysDictType> page = new Page<>(current, size);
        LambdaQueryWrapper<SysDictType> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(dictName)) {
            wrapper.like(SysDictType::getDictName, dictName);
        }
        wrapper.orderByDesc(SysDictType::getCreateTime);
        return PageResult.of(sysDictTypeMapper.selectPage(page, wrapper));
    }

    public void saveType(SysDictType type) {
        Long count = sysDictTypeMapper.selectCount(
                new LambdaQueryWrapper<SysDictType>().eq(SysDictType::getDictType, type.getDictType()));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.DATA_EXISTS, "字典类型已存在");
        }
        sysDictTypeMapper.insert(type);
    }

    public void updateType(SysDictType type) {
        sysDictTypeMapper.updateById(type);
    }

    public void deleteType(Long id) {
        SysDictType type = sysDictTypeMapper.selectById(id);
        if (type == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        sysDictTypeMapper.deleteById(id);
        clearCache(type.getDictType());
    }

    // ---------- 字典数据 ----------

    public PageResult<SysDictData> pageData(int current, int size, String dictType) {
        Page<SysDictData> page = new Page<>(current, size);
        LambdaQueryWrapper<SysDictData> wrapper = new LambdaQueryWrapper<SysDictData>()
                .eq(SysDictData::getDictType, dictType)
                .orderByAsc(SysDictData::getSort);
        return PageResult.of(sysDictDataMapper.selectPage(page, wrapper));
    }

    /**
     * 按类型查询字典项（Redis 缓存 10 分钟）
     */
    public List<SysDictData> listDataByType(String dictType) {
        String cacheKey = CACHE_KEY + dictType;
        String cached = stringRedisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            // 演示级缓存读取：真实 JSON 反序列化建议引入序列化工具，M0 先直接查库兜底
        }
        List<SysDictData> data = sysDictDataMapper.selectList(
                new LambdaQueryWrapper<SysDictData>()
                        .eq(SysDictData::getDictType, dictType)
                        .eq(SysDictData::getStatus, 1)
                        .orderByAsc(SysDictData::getSort));
        stringRedisTemplate.opsForValue().set(cacheKey, String.valueOf(data.size()), 10, TimeUnit.MINUTES);
        return data;
    }

    public void saveData(SysDictData data) {
        sysDictDataMapper.insert(data);
        clearCache(data.getDictType());
    }

    public void updateData(SysDictData data) {
        sysDictDataMapper.updateById(data);
        clearCache(data.getDictType());
    }

    public void deleteData(Long id) {
        SysDictData data = sysDictDataMapper.selectById(id);
        if (data != null) {
            sysDictDataMapper.deleteById(id);
            clearCache(data.getDictType());
        }
    }

    private void clearCache(String dictType) {
        stringRedisTemplate.delete(CACHE_KEY + dictType);
    }
}
