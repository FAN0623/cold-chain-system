package com.coldchain.food.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coldchain.common.BusinessException;
import com.coldchain.common.PageResult;
import com.coldchain.common.ResultCode;
import com.coldchain.food.entity.LogisticsNode;
import com.coldchain.food.mapper.LogisticsNodeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 物流节点服务（链路顺序 + 启停）
 */
@Service
@RequiredArgsConstructor
public class NodeService {

    private final LogisticsNodeMapper nodeMapper;

    public PageResult<LogisticsNode> page(int current, int size, String keyword, Integer status) {
        Page<LogisticsNode> page = new Page<>(current, size);
        LambdaQueryWrapper<LogisticsNode> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(LogisticsNode::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(LogisticsNode::getNodeName, keyword)
                    .or().like(LogisticsNode::getNodeCode, keyword));
        }
        wrapper.orderByAsc(LogisticsNode::getSort);
        return PageResult.of(nodeMapper.selectPage(page, wrapper));
    }

    /** 全链路节点（按 sort 排序） */
    public List<LogisticsNode> chain() {
        return nodeMapper.selectList(new LambdaQueryWrapper<LogisticsNode>()
                .orderByAsc(LogisticsNode::getSort));
    }

    @Transactional
    public void create(LogisticsNode node) {
        node.setCategoryCode("food");
        if (node.getSort() == null) {
            node.setSort(0);
        }
        if (node.getStatus() == null) {
            node.setStatus(1);
        }
        if (node.getNodeType() == null) {
            node.setNodeType("TRANSIT");
        }
        nodeMapper.insert(node);
    }

    @Transactional
    public void update(LogisticsNode node) {
        LogisticsNode exist = nodeMapper.selectById(node.getId());
        if (exist == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "节点不存在");
        }
        node.setNodeCode(null);
        nodeMapper.updateById(node);
    }

    @Transactional
    public void delete(Long id) {
        nodeMapper.deleteById(id);
    }
}
