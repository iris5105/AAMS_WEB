package com.kfp.aams.domain.systemmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 개인일정(W_PLANUSER / 9541) 단건 일정 저장/삭제 DTO
 * - PB d_planuser_pop_1.srd (FW_PLANUSER) 대응
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlanUserItemDto {

    private String corpGr;
    private String sysId;
    private String userId;
    private String ymd;          // YYYYMMDD
    private String description;  // 일정 내용
    private String importance;   // 3: 상, 2: 중, 1: 하
    private String regId;
    private String regDt;
    private String updId;
    private String updDt;
}
