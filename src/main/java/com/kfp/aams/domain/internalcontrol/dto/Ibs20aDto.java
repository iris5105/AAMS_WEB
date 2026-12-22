package com.kfp.aams.domain.internalcontrol.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 준법감시인 사전/단독 승인 내역(W_IBS20A / 00257) 전용 DTO
 * - gu IN ('1','2','4'): COMP0MA
 * - gu = '3': COMP1MA
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ibs20aDto {

    private String corpGr;
    private String gu;
    private String ymd;
    private Long seq;
    private Long no;

    // 수정/삭제 시 원본 PK 추적
    private String origYmd;
    private Long origSeq;
    private Long origNo;

    // COMP0MA 전용/공통 컬럼
    private String gaRecNo;
    private String gaSimNo;
    private String confSeq;
    private String adCd;
    private String adMedia;
    private String adGb;
    private String local;
    private String frYmd;
    private String toYmd;
    private String format;
    private BigDecimal cnt;
    private String naKofiaYn;

    // COMP1MA 전용 컬럼
    private String adJa;
    private String sellCo;
    private String use;
    private String chgMemo;
    private String marketNo;
    private String xxSbCd;

    // 공통 컬럼
    private String fundNm;
    private String bigo;
    private String useId;

    // Tabulator CUD 상태 필드
    private String rowStatus;
    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
}
