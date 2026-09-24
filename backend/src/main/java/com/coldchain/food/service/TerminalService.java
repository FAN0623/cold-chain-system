package com.coldchain.food.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coldchain.common.BusinessException;
import com.coldchain.common.PageResult;
import com.coldchain.common.ResultCode;
import com.coldchain.food.entity.RetailTerminal;
import com.coldchain.food.mapper.RetailTerminalMapper;
import com.coldchain.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 零售终端服务：CRUD + 接入审批闭环
 */
@Service
@RequiredArgsConstructor
public class TerminalService {

    private final RetailTerminalMapper terminalMapper;

    public PageResult<RetailTerminal> page(int current, int size, String keyword, Integer auditStatus) {
        Page<RetailTerminal> page = new Page<>(current, size);
        LambdaQueryWrapper<RetailTerminal> wrapper = new LambdaQueryWrapper<>();
        if (auditStatus != null) {
            wrapper.eq(RetailTerminal::getAuditStatus, auditStatus);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(RetailTerminal::getTerminalName, keyword)
                    .or().like(RetailTerminal::getTerminalCode, keyword));
        }
        wrapper.orderByDesc(RetailTerminal::getCreateTime);
        return PageResult.of(terminalMapper.selectPage(page, wrapper));
    }

    @Transactional
    public void create(RetailTerminal terminal) {
        terminal.setCategoryCode("food");
        terminal.setAuditStatus(0); // 提交接入申请
        terminal.setStatus(0);
        terminalMapper.insert(terminal);
    }

    @Transactional
    public void update(RetailTerminal terminal) {
        RetailTerminal exist = terminalMapper.selectById(terminal.getId());
        if (exist == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "终端不存在");
        }
        terminal.setTerminalCode(null);
        terminalMapper.updateById(terminal);
    }

    /** 接入审批：通过/驳回 */
    @Transactional
    public void audit(Long id, int pass, String remark) {
        RetailTerminal exist = terminalMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "终端不存在");
        }
        if (exist.getAuditStatus() == 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该终端已接入");
        }
        RetailTerminal update = new RetailTerminal();
        update.setId(id);
        update.setAuditStatus(pass == 1 ? 1 : 2);
        update.setStatus(pass == 1 ? 1 : 0);
        if (StringUtils.hasText(remark)) {
            update.setRemark(remark);
        }
        terminalMapper.updateById(update);
    }

    @Transactional
    public void delete(Long id) {
        terminalMapper.deleteById(id);
    }
}
