package com.kfp.aams.domain.systemmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 회사일정(W_PLAN4U / 9551) 단건 저장/삭제 DTO
 * - PB w_plan4u_pop / d_planuser_pop_1.srd (FW_PLANUSER[user_id='all']) 대응
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Plan4uItemDto {

    private String corpGr;
    private String sysId;
    private String userId;       // 'all'
    private String ymd;          // YYYYMMDD
    private String description;  // 일정 내용
    private String importance;   // 3: 상, 2: 중, 1: 하
    private String regId;
    private String regDt;
    private String updId;
    private String updDt;
}
