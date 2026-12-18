package com.kfp.aams.domain.systemmanagement.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 회사별 일정보기(W_MON2TASK / 9552) 우측 발생거래/권리 내역 DTO (d_mon2task.srd)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mon2TaskEventDto {

    private String trYmd;
    private String trCd;
    private String trNm;
    private String fundCd;
    private String fundNm;
    private BigDecimal boyuJusu;
    private String description;
    private String runWindow;
}
