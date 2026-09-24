package com.coldchain.base.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 预警处置日志
 */
@Data
@TableName("t_warning_handle_log")
public class WarningHandleLog implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long warningId;

    private Long handlerId;

    private String handlerName;

    /** CLOSE关闭 / MARK_FALSE误报 / ESCALATE升级 / RECOVER自动恢复 */
    private String action;

    private String remark;

    private LocalDateTime createTime;
}
