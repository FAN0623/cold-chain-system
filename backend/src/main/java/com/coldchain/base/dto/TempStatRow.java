package com.coldchain.base.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 温度统计行（报表聚合结果）
 */
@Data
public class TempStatRow implements Serializable {

    /** 统计日 yyyy-MM-dd */
    private String day;

    private Long deviceId;

    private BigDecimal minTemp;

    private BigDecimal maxTemp;

    private BigDecimal avgTemp;

    /** 超温记录条数 */
    private Long overCount;

    /** 总记录条数 */
    private Long totalCount;

    /** 合格率 % */
    private Double passRate;
}
