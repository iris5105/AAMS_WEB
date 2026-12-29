package com.kfp.aams.domain.dailyadvisory.mapper;

import com.kfp.aams.domain.dailyadvisory.dto.Ja010qDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010qReportData;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface Ja010qMapper {

    List<Ja010qDto> selectJa010qList(@Param("corpGr") String corpGr, @Param("ymd") LocalDate ymd);

    Ja010qReportData.Contract selectReportContract(@Param("corpGr") String corpGr, @Param("fundCd") String fundCd,
            @Param("asOf") LocalDate asOf);

    Ja010qReportData.Commission selectReportCommission(@Param("corpGr") String corpGr, @Param("fundCd") String fundCd,
            @Param("asOf") LocalDate asOf);

    List<Ja010qReportData.Trade> selectReportTrades(@Param("corpGr") String corpGr, @Param("fundCd") String fundCd,
            @Param("startDate") LocalDate startDate, @Param("asOf") LocalDate asOf);
}
