package com.kfp.aams.domain.foreignassetmanagement.mapper;

import com.kfp.aams.domain.foreignassetmanagement.dto.Ja036iDto;
import com.kfp.aams.domain.foreignassetmanagement.dto.Ja036iReportDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * W_JA036I 외국납부세액 환급신청 대상 계좌 MyBatis 매퍼.
 */
@Mapper
public interface Ja036iMapper {

    List<Ja036iDto> selectList(@Param("corpGr") String corpGr,
                               @Param("ymd") String ymd);

    String selectReportFundCurrency(@Param("corpGr") String corpGr, @Param("fundCd") String fundCd);

    Ja036iReportDto.Amounts selectReportAmounts(@Param("corpGr") String corpGr, @Param("fundCd") String fundCd,
                                                 @Param("ymd") LocalDate ymd,
                                                 @Param("fundCurrency") String fundCurrency);

    Ja036iReportDto.Applicant selectReportApplicant(@Param("corpGr") String corpGr, @Param("fundCd") String fundCd,
                                                     @Param("ymd") LocalDate ymd);

    List<Ja036iReportDto.Detail> selectReportDetails(@Param("corpGr") String corpGr, @Param("fundCd") String fundCd,
                                                     @Param("ymd") LocalDate ymd);
}
