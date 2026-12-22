package com.kfp.aams.domain.dailyadvisory.mapper;

import com.kfp.aams.domain.dailyadvisory.dto.Ja010dDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface Ja010dMapper {
    LocalDate selectInputDate(@Param("corpGr") String corpGr);

    List<Ja010dDto> selectJa010dList(@Param("corpGr") String corpGr, @Param("trYmd") LocalDate trYmd);

    List<LocalDate> selectJa010dTrDates(@Param("corpGr") String corpGr);
}
