package com.coldchain.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.coldchain.base.dto.TempStatRow;
import com.coldchain.base.entity.TempRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface TempRecordMapper extends BaseMapper<TempRecord> {

    /** 设备最新一条温度（Redis 未命中时兜底） */
    @Select("SELECT * FROM t_temp_record WHERE device_id = #{deviceId} ORDER BY collect_time DESC LIMIT 1")
    TempRecord selectLatestByDevice(@Param("deviceId") Long deviceId);

    /** 按天 × 设备聚合温度统计（报表核心） */
    @Select("""
            SELECT DATE_FORMAT(collect_time, '%Y-%m-%d') AS day,
                   device_id AS deviceId,
                   MIN(temp_value) AS minTemp,
                   MAX(temp_value) AS maxTemp,
                   ROUND(AVG(temp_value), 2) AS avgTemp,
                   SUM(CASE WHEN temp_value < #{minTemp} OR temp_value > #{maxTemp} THEN 1 ELSE 0 END) AS overCount,
                   COUNT(*) AS totalCount,
                   ROUND(100 - SUM(CASE WHEN temp_value < #{minTemp} OR temp_value > #{maxTemp} THEN 1 ELSE 0 END) * 100.0 / COUNT(*), 2) AS passRate
            FROM t_temp_record
            WHERE category_code = #{categoryCode}
              AND collect_time BETWEEN #{startTime} AND #{endTime}
              AND (device_id = #{deviceId} OR #{deviceId} IS NULL)
            GROUP BY DATE_FORMAT(collect_time, '%Y-%m-%d'), device_id
            ORDER BY day, device_id
            """)
    List<TempStatRow> selectTempStatistics(@Param("categoryCode") String categoryCode,
                                           @Param("deviceId") Long deviceId,
                                           @Param("minTemp") Double minTemp,
                                           @Param("maxTemp") Double maxTemp,
                                           @Param("startTime") LocalDateTime startTime,
                                           @Param("endTime") LocalDateTime endTime);
}
