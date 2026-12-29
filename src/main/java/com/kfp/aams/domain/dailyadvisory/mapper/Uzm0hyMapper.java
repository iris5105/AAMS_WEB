package com.kfp.aams.domain.dailyadvisory.mapper;

import com.kfp.aams.domain.dailyadvisory.dto.GuganDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1MasterDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1ReportRowDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface Uzm0hyMapper {

    List<Ja020k1MasterDto> selectUzm0hyList(@Param("corpGr") String corpGr, @Param("ymd") LocalDate ymd);

    GuganDto selectGugan(@Param("corpGr") String corpGr, @Param("fundCd") String fundCd, @Param("ymd") LocalDate ymd);

    List<Ja020k1ReportRowDto> selectJa020k1ReportRows(
            @Param("corpGr") String corpGr,
            @Param("fundCd") String fundCd,
            @Param("fymd") String fymd,
            @Param("tymd") String tymd);

    String selectCompanyName(@Param("corpGr") String corpGr);
}
