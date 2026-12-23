package com.kfp.aams.domain.dailyadvisory.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 자산명세표 (W_JA010H) 자산구분(jasanNm) 단위 블록 DTO.
 * 구분 셀의 실제 세로 병합 및 수직·수평 가운데 정렬을 위해 사용.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ja010hJasanBlockDto {

    private String jasanNm;
    private List<Ja010hReportRowDto> items;

    private BigDecimal grpJusu;
    private BigDecimal grpChuiAek;
    private BigDecimal grpSigaAek;
    private BigDecimal grpPyungaSonik;
    private BigDecimal grpMisu;
    private BigDecimal grpCollateral;
    private BigDecimal grpReturnRate;
    private boolean hasGroupSum;

    public static Ja010hJasanBlockDto fromRows(String jasanNm, List<Ja010hReportRowDto> rows) {
        BigDecimal grpJusu = BigDecimal.ZERO;
        BigDecimal grpChuiAek = BigDecimal.ZERO;
        BigDecimal grpSigaAek = BigDecimal.ZERO;
        BigDecimal grpPyungaSonik = BigDecimal.ZERO;
        BigDecimal grpMisu = BigDecimal.ZERO;
        BigDecimal grpCollateral = BigDecimal.ZERO;

        for (Ja010hReportRowDto row : rows) {
            if ("D+2일예수금".equals(row.getJmNm())) {
                continue;
            }
            grpJusu = grpJusu.add(nvl(row.getJusu()));
            grpChuiAek = grpChuiAek.add(nvl(row.getChuiAek()));
            grpSigaAek = grpSigaAek.add(nvl(row.getSigaAek()));
            grpPyungaSonik = grpPyungaSonik.add(nvl(row.getPyungaSonik()));
            grpMisu = grpMisu.add(nvl(row.getMisuIja())).add(nvl(row.getMisuBaedAek()));
            grpCollateral = grpCollateral.add(nvl(row.getCollateral()));
        }

        BigDecimal grpReturnRate = null;
        if ("주식".equals(jasanNm) && grpChuiAek.compareTo(BigDecimal.ZERO) != 0) {
            grpReturnRate = grpPyungaSonik
                    .multiply(new BigDecimal("100"))
                    .divide(grpChuiAek, 2, RoundingMode.HALF_UP);
        }

        boolean hasGroupSum = jasanNm != null && !"예금".equals(jasanNm);

        return Ja010hJasanBlockDto.builder()
                .jasanNm(jasanNm)
                .items(rows)
                .grpJusu(grpJusu)
                .grpChuiAek(grpChuiAek)
                .grpSigaAek(grpSigaAek)
                .grpPyungaSonik(grpPyungaSonik)
                .grpMisu(grpMisu)
                .grpCollateral(grpCollateral)
                .grpReturnRate(grpReturnRate)
                .hasGroupSum(hasGroupSum)
                .build();
    }

    private static BigDecimal nvl(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
