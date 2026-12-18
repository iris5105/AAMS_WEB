package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.PlanCalendarDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 달력관리(W_PLAN4CALENDAR / 9531) MyBatis Mapper
 */
@Mapper
public interface PlanCalendarMapper {

    List<PlanCalendarDto> selectCalendarList(
            @Param("sysId") String sysId,
            @Param("yyyy") String yyyy);

    int countCalendarByYear(
            @Param("sysId") String sysId,
            @Param("yyyy") String yyyy);

    List<PlanCalendarDto> selectGeneratedYearCalendar(
            @Param("sysId") String sysId,
            @Param("yyyy") String yyyy,
            @Param("userId") String userId);

    int mergeCalendarRow(PlanCalendarDto dto);

    int updateSzx0hlHoliday(
            @Param("holiYmd") String holiYmd,
            @Param("holiNm") String holiNm);

    int insertSzx0hlHoliday(
            @Param("holiYmd") String holiYmd,
            @Param("holiNm") String holiNm);

    int deleteStaleSzx0hlHolidays(@Param("yyyy") String yyyy);
}
