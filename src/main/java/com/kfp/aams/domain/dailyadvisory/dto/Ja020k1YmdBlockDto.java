package com.kfp.aams.domain.dailyadvisory.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 계좌(종목)별 주간 운용현황 (W_JA020K1) 기준일자(ymd) 단위 블록 DTO.
 * 기준일자/설정일자/설정액 및 우측 요약 컬럼의 실제 세로 셀병합과 수직·수평 가운데 정렬을 위해 사용.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ja020k1YmdBlockDto {

    private String ymd;
    private String fstSeoljYmd;
    private BigDecimal wonbon;
    private BigDecimal totalAsset;
    private BigDecimal bond;
    private BigDecimal stockTot;

    private List<Ja020k1ReportRowDto> items;

    private BigDecimal sumAekm;
    private BigDecimal sumBondSUnderAek;
    private BigDecimal sumBondSWoAek;
    private BigDecimal sumBondUnderAek;
    private BigDecimal sumBondWoAek;
    private BigDecimal sumNonPrimeBondAek;
    private BigDecimal sumPrimeBondAek;
    private BigDecimal sumCashAek;

    private BigDecimal ratioNonPrimeBond;
    private BigDecimal ratioPrimeBond;
    private BigDecimal ratioBond;
    private BigDecimal ratioCash;
    private BigDecimal ratioStockTot;
    private BigDecimal ratioTotalAsset;

    public static Ja020k1YmdBlockDto fromRows(List<Ja020k1ReportRowDto> rows) {
        Ja020k1ReportRowDto first = rows.get(0);
        BigDecimal totalAsset = nvl(first.getTotalAsset());
        BigDecimal bond = nvl(first.getBond());
        BigDecimal stockTot = nvl(first.getStockTot());

        BigDecimal sumAekm = BigDecimal.ZERO;
        BigDecimal sumBondSUnderAek = BigDecimal.ZERO;
        BigDecimal sumBondSWoAek = BigDecimal.ZERO;
        BigDecimal sumBondUnderAek = BigDecimal.ZERO;
        BigDecimal sumBondWoAek = BigDecimal.ZERO;
        BigDecimal sumNonPrimeBondAek = BigDecimal.ZERO;
        BigDecimal sumPrimeBondAek = BigDecimal.ZERO;
        BigDecimal sumCashAek = BigDecimal.ZERO;

        for (Ja020k1ReportRowDto row : rows) {
            sumAekm = sumAekm.add(nvl(row.getAekm()));
            sumBondSUnderAek = sumBondSUnderAek.add(nvl(row.getBondSUnderAek()));
            sumBondSWoAek = sumBondSWoAek.add(nvl(row.getBondSWoAek()));
            sumBondUnderAek = sumBondUnderAek.add(nvl(row.getBondUnderAek()));
            sumBondWoAek = sumBondWoAek.add(nvl(row.getBondWoAek()));
            sumNonPrimeBondAek = sumNonPrimeBondAek.add(nvl(row.getNonPrimeBondAek()));
            sumPrimeBondAek = sumPrimeBondAek.add(nvl(row.getPrimeBondAek()));
            sumCashAek = sumCashAek.add(nvl(row.getCashAek()));
        }

        boolean hasTotal = totalAsset.compareTo(BigDecimal.ZERO) != 0;

        return Ja020k1YmdBlockDto.builder()
                .ymd(first.getYmd())
                .fstSeoljYmd(first.getFstSeoljYmd())
                .wonbon(nvl(first.getWonbon()))
                .totalAsset(totalAsset)
                .bond(bond)
                .stockTot(stockTot)
                .items(rows)
                .sumAekm(sumAekm)
                .sumBondSUnderAek(sumBondSUnderAek)
                .sumBondSWoAek(sumBondSWoAek)
                .sumBondUnderAek(sumBondUnderAek)
                .sumBondWoAek(sumBondWoAek)
                .sumNonPrimeBondAek(sumNonPrimeBondAek)
                .sumPrimeBondAek(sumPrimeBondAek)
                .sumCashAek(sumCashAek)
                .ratioNonPrimeBond(hasTotal ? calcRatio(sumNonPrimeBondAek, totalAsset) : BigDecimal.ZERO)
                .ratioPrimeBond(hasTotal ? calcRatio(sumPrimeBondAek, totalAsset) : BigDecimal.ZERO)
                .ratioBond(hasTotal ? calcRatio(bond, totalAsset) : BigDecimal.ZERO)
                .ratioCash(hasTotal ? calcRatio(sumCashAek, totalAsset) : BigDecimal.ZERO)
                .ratioStockTot(hasTotal ? calcRatio(stockTot, totalAsset) : BigDecimal.ZERO)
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
