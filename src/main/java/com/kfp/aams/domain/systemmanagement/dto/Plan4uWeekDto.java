package com.kfp.aams.domain.systemmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 회사일정(W_PLAN4U / 9551) 주차별 달력 DTO
 * - PB d_plan4u_1.srd (FW_CALENDAR + FW_PLANUSER[user_id='all']) 대응
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Plan4uWeekDto {

    private String weekSeq;

    private String sunYmd;
    private String sunUserId;
    private String sunImportance;
    private String sunDescription;
    private String sunDayType;

    private String monYmd;
    private String monUserId;
    private String monImportance;
    private String monDescription;
    private String monDayType;

    private String tueYmd;
    private String tueUserId;
    private String tueImportance;
    private String tueDescription;
    private String tueDayType;

    private String wedYmd;
    private String wedUserId;
    private String wedImportance;
    private String wedDescription;
    private String wedDayType;

    private String thuYmd;
    private String thuUserId;
    private String thuImportance;
    private String thuDescription;
    private String thuDayType;

    private String friYmd;
    private String friUserId;
    private String friImportance;
    private String friDescription;
    private String friDayType;

    private String satYmd;
    private String satUserId;
    private String satImportance;
    private String satDescription;
    private String satDayType;
}
