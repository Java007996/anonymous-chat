package com.opencod.mapper;

import com.opencod.model.entity.Report;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ReportMapper {
    int insert(Report report);
    int countByReportedId(@Param("reportedId") Long reportedId, @Param("hours") int hours);
    int countDistinctReporters(@Param("reportedId") Long reportedId, @Param("hours") int hours);
}
