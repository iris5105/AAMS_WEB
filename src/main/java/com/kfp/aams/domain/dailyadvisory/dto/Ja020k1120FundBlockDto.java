package com.kfp.aams.domain.dailyadvisory.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 일(종목)별 운용현황 (W_JA020K) 자료구분 1120 계좌(펀드) 단위 블록 DTO.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ja020k1120FundBlockDto {

    private String fund;
    private String fundNm;
    private String fstSeoljYmd;
    private BigDecimal wonbon;
    private BigDecimal totalAsset;
    private BigDecimal bondSB;
    private BigDecimal stockTot;

    private List<Ja020k1120ReportRowDto> items;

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
    private BigDecimal ratioBondSB;
    private BigDecimal ratioCash;
    private BigDecimal ratioStockTot;
    private BigDecimal ratioTotalAsset;

    public static Ja020k1120FundBlockDto fromRows(List<Ja020k1120ReportRowDto> rows) {
        Ja020k1120ReportRowDto first = rows.get(0);
        BigDecimal totalAsset = nvl(first.getTotalAsset());
        BigDecimal bondSB = nvl(first.getBondSB());
        BigDecimal stockTot = nvl(first.getStockTot());

        BigDecimal sumAekm = BigDecimal.ZERO;
        BigDecimal sumBondSUnderAek = BigDecimal.ZERO;
        BigDecimal sumBondSWoAek = BigDecimal.ZERO;
        BigDecimal sumBondUnderAek = BigDecimal.ZERO;
        BigDecimal sumBondWoAek = BigDecimal.ZERO;
        BigDecimal sumNonPrimeBondAek = BigDecimal.ZERO;
        BigDecimal sumPrimeBondAek = BigDecimal.ZERO;
        BigDecimal sumCashAek = BigDecimal.ZERO;

        for (Ja020k1120ReportRowDto row : rows) {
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

        return Ja020k1120FundBlockDto.builder()
                .fund(first.getFund())
                .fundNm(first.getFundNm())
                .fstSeoljYmd(first.getFstSeoljYmd())
                .wonbon(nvl(first.getWonbon()))
                .totalAsset(totalAsset)
                .bondSB(bondSB)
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
                .ratioBondSB(hasTotal ? calcRatio(bondSB, totalAsset) : BigDecimal.ZERO)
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
