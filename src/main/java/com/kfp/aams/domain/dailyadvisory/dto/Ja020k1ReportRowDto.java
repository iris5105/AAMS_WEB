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

    /** 기준일자 (YYYY.MM.DD) */
    private String ymd;

    /** 펀드코드 */
    private String fund;

    /** 펀드명 */
    private String fundNm;

    /** 시리즈명 (예: 일임, 고위험고수익 등) */
    private String seriesNm;

    /** 설정일자 (YYYY.MM.DD) */
    private String fstSeoljYmd;

    /** 설정액 (INVEST_AMT) */
    private BigDecimal wonbon;

    /** 편입자산 합계 (TOTAL_ASSET) */
    private BigDecimal totalAsset;

    /** 비우량채 합계 (BOND_S_UNDER) */
    private BigDecimal bondSUnder;

    /** 국내채권 합계 (BOND_S_B AS BOND) */
    private BigDecimal bond;

    /** 코넥스 (STOCK_D) */
    private BigDecimal stockD;

    /** 주식 편입금액 (STOCK_TOT) */
    private BigDecimal stockTot;

    /** 주식(코넥스 제외, STOCK_TOT - STOCK_D) */
    private BigDecimal stockA;

    /** 종목코드 */
    private String jmCd;

    /** 종목명 */
    private String jmNm;

    /** 신용등급 */
    private String pgNm;

    /** 매입액면 */
    private BigDecimal aekm;

    /** 취득액 */
    private BigDecimal aek;

    /** 사채 BBB+이하 (b1) */
    private BigDecimal bondUnderAek;

    /** 사채 A등급 (b2) */
    private BigDecimal bondWoAek;

    /** 단기사채 A3+이하 (a1) */
    private BigDecimal bondSUnderAek;

    /** 단기사채 A2등급 (a2) */
    private BigDecimal bondSWoAek;

    /** 현금자산 편입금액 */
    private BigDecimal cashAek;

    /** 레거시 호환 필드 */
    private String jmGr;
    private String jmGrNm;
    private BigDecimal sise;
    private BigDecimal sigaAek;
    private BigDecimal weightPer;

    /** 비우량채권 (A1 = a1 + b1) */
    public BigDecimal getNonPrimeBondAek() {
        BigDecimal a1 = bondSUnderAek != null ? bondSUnderAek : BigDecimal.ZERO;
        BigDecimal b1 = bondUnderAek != null ? bondUnderAek : BigDecimal.ZERO;
        return a1.add(b1);
    }

    /** 우량채권 (A2 = a2 + b2) */
    public BigDecimal getPrimeBondAek() {
        BigDecimal a2 = bondSWoAek != null ? bondSWoAek : BigDecimal.ZERO;
        BigDecimal b2 = bondWoAek != null ? bondWoAek : BigDecimal.ZERO;
        return a2.add(b2);
    }
}
