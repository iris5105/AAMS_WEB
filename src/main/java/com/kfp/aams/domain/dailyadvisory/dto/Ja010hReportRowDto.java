package com.kfp.aams.domain.dailyadvisory.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 자산명세표 (W_JA010H) JasperReports 메인 보유종목 행 DTO
 * - rd_ja010h.mrd 쿼리 1 + ja010h_coll.jrxml 담보 컬럼
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ja010hReportRowDto {

    private String ymd;
    private String fundCd;
    private String fundNm;
    private String acctNo;
    private String trCoNm;
    private String jmCd;
    private String jasanNm;
    private String jmNm;
    private BigDecimal jusu;
    private BigDecimal sise;
    private BigDecimal sigaAek;
    private BigDecimal sungCost;
    private BigDecimal misuIja;
    private BigDecimal chuiAek;
    private BigDecimal pyungaSonik;
    private BigDecimal yesuTax;
    private String sanghwYmd;
    private BigDecimal pyomPer;
    private BigDecimal maemaeRt;
    private BigDecimal misuBaedAek;
    private BigDecimal anbunAek;
    private BigDecimal dangMisuIja;
    private BigDecimal sunnTax;
    private BigDecimal ilsu;
    private String jmGr;
    private BigDecimal sunJasanAek;
    private BigDecimal weightPer;

    // 담보 포함 자산명세표 (ja010h_coll.jrxml) 전용 필드
    private BigDecimal collJusu;
    private BigDecimal collateral;
    private String collPeriod;
}
