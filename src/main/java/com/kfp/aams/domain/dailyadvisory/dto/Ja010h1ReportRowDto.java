package com.kfp.aams.domain.dailyadvisory.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 자산명세표 (W_JA010H1) JasperReports 통합 보유종목 행 DTO
 * - rd_ja010h1.mrd 쿼리 2(주식), 쿼리 3(채권), 쿼리 4(기타) 통합 매핑
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ja010h1ReportRowDto {

    /** 섹션 순서: "1"=주식, "2"=채권, "3"=기타 */
    private String sectionOrder;
    private String jasanNm;
    private String sosok;
    private String jmNm;
    private String jmCd;
    private BigDecimal aekm;
    private BigDecimal chuiAek;
    private BigDecimal sigaAek;
    private BigDecimal pyungaSonik;
    private BigDecimal danga;
    private BigDecimal sise;
    /** 주식: 수익률(sonik_per), 채권/기타: 표면이율(pyom_per) */
    private BigDecimal rateOrYield;
    private BigDecimal per;
    private BigDecimal miAek;
    /** 채권/기타: 매입기준 신용등급(rate) */
    private String creditRate;
    /** 채권/기타: 잔존월(jan_mn) */
    private BigDecimal janMn;
    /** 채권/기타: 매입일(buy_date) */
    private String buyDate;
    /** 주식: 액면가(balh_ymd), 채권/기타: 발행일(balh_ymd) */
    private String balhYmd;
    /** 주식: 결산월(sanghw_ymd), 채권/기타: 만기일(sanghw_ymd) */
    private String sanghwYmd;
}
