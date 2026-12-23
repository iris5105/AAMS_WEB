package com.kfp.aams.domain.dailyadvisory.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 자산명세표 (W_JA010H) 입출금(원본증감) 내역 DTO
 * - rd_ja010h.mrd 쿼리 3 (SZM0IA + SZM0GI + SZT0IO)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ja010hIoRowDto {

    private String ioYmd;
    private BigDecimal wonbonAek;
    private BigDecimal inAek;
    private BigDecimal outAek;
    private BigDecimal ilsu;
}
