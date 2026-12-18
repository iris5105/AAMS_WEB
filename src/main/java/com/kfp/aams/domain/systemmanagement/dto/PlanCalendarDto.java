package com.kfp.aams.domain.systemmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 달력관리(W_PLAN4CALENDAR / 9531) DTO
 * - PB d_plancalendar_1.srd / d_plancalendar_ds.srd (FW_CALENDAR) 대응
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlanCalendarDto {

    private String sysId;
    private String ymd;          // YYYYMMDD
    private String ymdSeq;       // 1(일)~7(토)
    private String weekSeq;      // IYYYIW (YYYYWW)
    private String weekday;      // 일/월/화/수/목/금/토
    private String weekdayEn;    // SUN/MON/TUE/WED/THU/FRI/SAT
    private String dayType;      // NOR: 평일, HOL: 휴일
    private String remark;       // 비고 (공휴일명 등)
    private String approvedYn;   // Y/N
    private String regId;
    private String regDt;
    private String updId;
    private String updDt;

    // 표준 CUD 상태 필드
    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
