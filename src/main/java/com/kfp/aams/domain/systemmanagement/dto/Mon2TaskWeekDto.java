package com.kfp.aams.domain.systemmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 월별업무공지(W_MON2TASKLIIST / 9511) 주차별 달력 DTO
 * - PB d_mon2tasklist_1.srd (FW_CALENDAR + FW_PLANUSER) 대응
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mon2TaskWeekDto {

    private String weekSeq;

    private String sunYmd;
    private String sunUserId;
    private String sunImportance;
    private String sunDescription;

    private String monYmd;
    private String monUserId;
    private String monImportance;
    private String monDescription;

    private String tueYmd;
    private String tueUserId;
    private String tueImportance;
    private String tueDescription;

    private String wedYmd;
    private String wedUserId;
    private String wedImportance;
    private String wedDescription;

    private String thuYmd;
    private String thuUserId;
    private String thuImportance;
    private String thuDescription;

    private String friYmd;
    private String friUserId;
    private String friImportance;
    private String friDescription;

    private String satYmd;
    private String satUserId;
    private String satImportance;
    private String satDescription;
}
