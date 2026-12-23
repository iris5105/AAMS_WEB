package com.kfp.aams.domain.dailyadvisory.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 일(종목)별 운용현황 (W_JA020K) 자료구분 1110 (고위험고수익) JasperReports 행 DTO.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ja020k1110ReportRowDto {

    /** 펀드코드 (그룹핑 키) */
    private String fund;

    /** 계좌명 */
    private String fundNm;

    /** 설정일자 (YYYY.MM.DD) */
    private String fstSeoljYmd;

    /** 설정액 (INVEST_AMT) */
    private BigDecimal wonbon;

    /** 자산합계 (TOTAL_ASSET) */
    private BigDecimal totalAsset;

    /** 비우량채 합계 (BOND_S_UNDER) */
    private BigDecimal bondSUnder;

    /** 채권합계 (BOND_S_B) */
    private BigDecimal bond;

    /** 코넥스 (STOCK_D) */
    private BigDecimal stockD;

    /** 주식총액 (STOCK_TOT) */
    private BigDecimal stockTot;

    /** 주식합계 (STOCK_TOT - STOCK_D) */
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

    /** 사채 (BBB+이하) 시가액 */
    private BigDecimal bondUnderAek;

    /** 사채 그 외 채권 시가액 */
    private BigDecimal bondWoAek;

    /** 전단채 (A3+이하) 시가액 */
    private BigDecimal bondSUnderAek;

    /** 전단채 그 외 채권 시가액 */
    private BigDecimal bondSWoAek;

    /** 현금자산 시가액 */
    private BigDecimal cashAek;

    /**
     * 그 외 채권 (우량(A-이상) 또는 무등급) = 사채 우량/무등급 + 전단채 우량/무등급
     */
    public BigDecimal getOtherBondAek() {
        BigDecimal w1 = bondWoAek != null ? bondWoAek : BigDecimal.ZERO;
        BigDecimal w2 = bondSWoAek != null ? bondSWoAek : BigDecimal.ZERO;
        return w1.add(w2);
    }
}
