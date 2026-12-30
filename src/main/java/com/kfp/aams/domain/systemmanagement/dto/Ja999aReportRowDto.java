package com.kfp.aams.domain.systemmanagement.dto;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class Ja999aReportRowDto {
    private String fundCd;
    private String fundNm;
    private BigDecimal aek1;
    private BigDecimal aek2;
    private BigDecimal jwa1;
    private BigDecimal jwa2;
    private String comDt;
}
