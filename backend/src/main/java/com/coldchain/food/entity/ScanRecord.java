package com.coldchain.food.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 扫码溯源记录（消费者扫码留痕）
 */
@Data
@TableName("t_scan_record")
public class ScanRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String categoryCode;

    private Long batchId;

    /** 被扫的溯源码 */
    private String scanCode;

    private String ip;

    private LocalDateTime scanTime;

    private Integer status;
}
