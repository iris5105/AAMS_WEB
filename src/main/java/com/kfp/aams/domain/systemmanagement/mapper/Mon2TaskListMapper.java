package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.Mon2TaskWeekDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 월별업무공지(W_MON2TASKLIIST / 9511) MyBatis Mapper
 */
@Mapper
public interface Mon2TaskListMapper {

    List<Mon2TaskWeekDto> selectMonthlyCalendar(
            @Param("sysId") String sysId,
            @Param("ym") String ym);
}
