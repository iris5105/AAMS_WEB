package com.kfp.aams.domain.systemmanagement.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * SZT0CK 점검관리(W_SZT0CK / 9398) DTO
 * - PB d_szt0ck.srd (SZT0CK) 대응
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Szt0ckDto {

    private String corpGr;
    private String ymd;
    private String fundCd;
    private String fundNm;
    private String jmCd;
    private String trCd;
    private Long seq;
    private String checkYn;
    private String checkGb;
    private String checkItem;
    private String checkSayu;
    private String tgKsdChr;
    private BigDecimal tgKsdAek1;
    private BigDecimal tgKsdAek2;
    private String icamChr;
    private BigDecimal icamAek1;
    private BigDecimal icamAek2;
    private String checkYmd;
    private String checkPgmid;
    private String bigo;
    private Long fontColor;
    private String group1;

    // 표준 CUD 상태 필드
    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
