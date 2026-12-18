package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.Plan4uItemDto;
import com.kfp.aams.domain.systemmanagement.dto.Plan4uWeekDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 회사일정(W_PLAN4U / 9551) MyBatis Mapper
 */
@Mapper
public interface Plan4uMapper {

    List<Plan4uWeekDto> selectMonthlyPlan(
            @Param("corpGr") String corpGr,
            @Param("sysId") String sysId,
            @Param("ym") String ym,
            @Param("userId") String userId);

    int mergePlanItem(Plan4uItemDto dto);

    int deletePlanItem(
            @Param("corpGr") String corpGr,
            @Param("sysId") String sysId,
            @Param("userId") String userId,
            @Param("ymd") String ymd);
}
