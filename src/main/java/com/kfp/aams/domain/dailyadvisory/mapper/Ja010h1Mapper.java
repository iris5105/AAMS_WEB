package com.kfp.aams.domain.dailyadvisory.mapper;

import com.kfp.aams.domain.dailyadvisory.dto.Ja010h1ReportRowDto;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * MyBatis Mapper for W_JA010H1 JasperReports (rd_ja010h1.mrd 5개 쿼리)
 */
@Mapper
public interface Ja010h1Mapper {

    /** 쿼리 1: 계좌/기준가/수익률/순자산/평잔/계약액 헤더 정보 */
    Map<String, Object> selectJa010h1Header(
            @Param("corpGr") String corpGr,
            @Param("ymd") LocalDate ymd,
            @Param("fundCd") String fundCd);

    /** 쿼리 2: 주식 보유종목 */
    List<Ja010h1ReportRowDto> selectJa010h1StockRows(
            @Param("corpGr") String corpGr,
            @Param("ymd") LocalDate ymd,
            @Param("fundCd") String fundCd);

    /** 쿼리 3: 채권 보유종목 */
    List<Ja010h1ReportRowDto> selectJa010h1BondRows(
            @Param("corpGr") String corpGr,
            @Param("ymd") LocalDate ymd,
            @Param("fundCd") String fundCd);

    /** 쿼리 4: 기타 보유종목 */
    List<Ja010h1ReportRowDto> selectJa010h1EtcRows(
            @Param("corpGr") String corpGr,
            @Param("ymd") LocalDate ymd,
            @Param("fundCd") String fundCd);

    /** 쿼리 5: 예수금 잔액 (D일예수금, D+2일예수금, 비중) */
    Map<String, Object> selectJa010h1CashSummary(
            @Param("corpGr") String corpGr,
            @Param("ymd") LocalDate ymd,
            @Param("fundCd") String fundCd);
}
