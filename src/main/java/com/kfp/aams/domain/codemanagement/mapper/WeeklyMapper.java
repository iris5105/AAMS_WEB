package com.kfp.aams.domain.codemanagement.mapper;

import com.kfp.aams.domain.codemanagement.dto.WeeklyDto;
import com.kfp.aams.domain.codemanagement.dto.WeeklyReportRowDto;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface WeeklyMapper {
    LocalDate selectInitialDate();
    LocalDate selectInputDate(@Param("corpGr") String corpGr);
    LocalDateTime selectNow();
    List<WeeklyDto> selectList(@Param("corpGr") String corpGr, @Param("ymd") LocalDate ymd,
                               @Param("userNm") String userNm);
    List<WeeklyDto> search(@Param("corpGr") String corpGr, @Param("keyword") String keyword,
                           @Param("userNm") String userNm);
    List<WeeklyReportRowDto> selectReportRows(@Param("corpGr") String corpGr, @Param("staff") String staff,
                                              @Param("ymd") LocalDate ymd, @Param("cutoff") LocalDate cutoff,
                                              @Param("nextWeek") boolean nextWeek,
                                              @Param("useStaffCode") boolean useStaffCode);
}
