package com.kfp.aams.domain.dailyadvisory.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 자산명세표 (W_JA010H) JasperReports 데이터 행 DTO
 * (ja010h_asset.jrxml / ja010h_coll.jrxml 공용)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ja010hReportRowDto {

    private String jmGr;
    private String jmGrNm;
    private String jmCd;
    private String jmNm;
    private String buyDate;
    private BigDecimal aekm;
    private BigDecimal sise;
    private BigDecimal sigaAek;
    private BigDecimal weightPer;

    // 담보 포함 자산명세표 (ja010h_coll.jrxml) 전용 필드
    private BigDecimal collJusu;
    private BigDecimal collateral;
    private String collPeriod;
}
