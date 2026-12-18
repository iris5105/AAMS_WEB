package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.Mon2TaskEventDto;
import com.kfp.aams.domain.systemmanagement.dto.Mon2TaskPlanWeekDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 회사별 일정보기(W_MON2TASK / 9552) MyBatis 매퍼
 */
@Mapper
public interface Mon2TaskMapper {

    List<Mon2TaskPlanWeekDto> selectMonthlyPlan(
            @Param("corpGr") String corpGr,
            @Param("sysId") String sysId,
            @Param("ym") String ym,
            @Param("userId") String userId);

    List<Mon2TaskEventDto> selectMonthlyEvents(
            @Param("corpGr") String corpGr,
            @Param("ym") String ym);
}
