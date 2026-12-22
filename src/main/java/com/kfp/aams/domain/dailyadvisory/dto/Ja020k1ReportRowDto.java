package com.kfp.aams.domain.dailyadvisory.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 계좌(종목)별 주간 운용현황 (W_JA020K1) JasperReports 데이터 행 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ja020k1ReportRowDto {

    private String ymd;
    private String jmGr;
    private String jmGrNm;
    private String jmCd;
    private String jmNm;
    private BigDecimal aekm;
    private BigDecimal sise;
    private BigDecimal sigaAek;
    private BigDecimal weightPer;
}
