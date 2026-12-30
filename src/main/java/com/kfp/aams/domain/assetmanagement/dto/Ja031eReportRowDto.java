package com.kfp.aams.domain.assetmanagement.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Ja031eReportRowDto {
    private LocalDate trYmd;
    private String trCd;
    private String trNm;
    private String fundCd;
    private String fundNm;
    private String tasaJmCd;
    private String tasaJmNm;
    private BigDecimal trJwa;
    private BigDecimal gijunga;
    private BigDecimal trAek;
    private BigDecimal gtrJwa;
    private BigDecimal susu;
    private LocalDate gijungaYmd;
}
