package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.PlanUserItemDto;
import com.kfp.aams.domain.systemmanagement.dto.PlanUserWeekDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 개인일정(W_PLANUSER / 9541) MyBatis Mapper
 */
@Mapper
public interface PlanUserMapper {

    List<PlanUserWeekDto> selectMonthlyPlan(
            @Param("corpGr") String corpGr,
            @Param("sysId") String sysId,
            @Param("ym") String ym,
            @Param("userId") String userId);

    int mergePlanItem(PlanUserItemDto dto);

    int deletePlanItem(
            @Param("corpGr") String corpGr,
            @Param("sysId") String sysId,
            @Param("userId") String userId,
            @Param("ymd") String ymd);
}
