package com.kfp.aams.domain.dailyadvisory.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 일(종목)별 운용현황 (W_JA020K) 자료구분 1110 계좌(펀드) 단위 블록 DTO.
 * 계좌명/설정일자/설정액 및 우측 요약 컬럼의 실제 세로 셀병합과 수직·수평 가운데 정렬을 위해 사용.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ja020k1110FundBlockDto {

    private String fund;
    private String fundNm;
    private String fstSeoljYmd;
    private BigDecimal wonbon;
    private BigDecimal totalAsset;
    private BigDecimal bondSUnder;
    private BigDecimal bond;
    private BigDecimal stockD;
    private BigDecimal stockTot;
    private BigDecimal stockA;

    private List<Ja020k1110ReportRowDto> items;

    private BigDecimal sumAekm;
    private BigDecimal sumBondSUnderAek;
    private BigDecimal sumBondUnderAek;
    private BigDecimal sumOtherBondAek;
    private BigDecimal sumCashAek;

    private BigDecimal ratioStockD;
    private BigDecimal ratioBondSUnder;
    private BigDecimal ratioOtherBond;
    private BigDecimal ratioBond;
    private BigDecimal ratioCash;
    private BigDecimal ratioStockA;
    private BigDecimal ratioTotalAsset;

    public static Ja020k1110FundBlockDto fromRows(List<Ja020k1110ReportRowDto> rows) {
        Ja020k1110ReportRowDto first = rows.get(0);
        BigDecimal totalAsset = nvl(first.getTotalAsset());
        BigDecimal stockD = nvl(first.getStockD());
        BigDecimal bondSUnder = nvl(first.getBondSUnder());
        BigDecimal bond = nvl(first.getBond());
        BigDecimal stockA = nvl(first.getStockA());

        BigDecimal sumAekm = BigDecimal.ZERO;
        BigDecimal sumBondSUnderAek = BigDecimal.ZERO;
        BigDecimal sumBondUnderAek = BigDecimal.ZERO;
        BigDecimal sumOtherBondAek = BigDecimal.ZERO;
        BigDecimal sumCashAek = BigDecimal.ZERO;

        for (Ja020k1110ReportRowDto row : rows) {
            sumAekm = sumAekm.add(nvl(row.getAekm()));
            sumBondSUnderAek = sumBondSUnderAek.add(nvl(row.getBondSUnderAek()));
            sumBondUnderAek = sumBondUnderAek.add(nvl(row.getBondUnderAek()));
            sumOtherBondAek = sumOtherBondAek.add(nvl(row.getOtherBondAek()));
            sumCashAek = sumCashAek.add(nvl(row.getCashAek()));
        }

        boolean hasTotal = totalAsset.compareTo(BigDecimal.ZERO) != 0;

        return Ja020k1110FundBlockDto.builder()
                .fund(first.getFund())
                .fundNm(first.getFundNm())
                .fstSeoljYmd(first.getFstSeoljYmd())
                .wonbon(nvl(first.getWonbon()))
                .totalAsset(totalAsset)
                .bondSUnder(bondSUnder)
                .bond(bond)
                .stockD(stockD)
                .stockTot(nvl(first.getStockTot()))
                .stockA(stockA)
                .items(rows)
                .sumAekm(sumAekm)
                .sumBondSUnderAek(sumBondSUnderAek)
                .sumBondUnderAek(sumBondUnderAek)
                .sumOtherBondAek(sumOtherBondAek)
                .sumCashAek(sumCashAek)
                .ratioStockD(hasTotal ? calcRatio(stockD, totalAsset) : BigDecimal.ZERO)
                .ratioBondSUnder(hasTotal && bondSUnder.compareTo(BigDecimal.ZERO) != 0 ? calcRatio(bondSUnder, totalAsset) : null)
                .ratioOtherBond(hasTotal && sumOtherBondAek.compareTo(BigDecimal.ZERO) != 0 ? calcRatio(sumOtherBondAek, totalAsset) : null)
                .ratioBond(hasTotal && bond.compareTo(BigDecimal.ZERO) != 0 ? calcRatio(bond, totalAsset) : null)
                .ratioCash(hasTotal ? calcRatio(sumCashAek, totalAsset) : BigDecimal.ZERO)
                .ratioStockA(hasTotal ? calcRatio(stockA, totalAsset) : BigDecimal.ZERO)
                .ratioTotalAsset(hasTotal ? new BigDecimal("100") : BigDecimal.ZERO)
                .build();
    }

    private static BigDecimal nvl(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private static BigDecimal calcRatio(BigDecimal part, BigDecimal total) {
        return part.multiply(new BigDecimal("100")).divide(total, 2, RoundingMode.HALF_UP);
    }
}
