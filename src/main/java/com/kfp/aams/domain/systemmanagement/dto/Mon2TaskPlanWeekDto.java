package com.kfp.aams.domain.systemmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 회사별 일정보기(W_MON2TASK / 9552) 월간 회사일정 주별 DTO (dc_mon2task.srd)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mon2TaskPlanWeekDto {

    private String weekSeq;

    private String sunYmd;
    private String sunUserId;
    private String sunImportance;
    private String sunDescription;
    private String sunHoliYn;
    private String sunHoliNm;

    private String monYmd;
    private String monUserId;
    private String monImportance;
    private String monDescription;
    private String monHoliYn;
    private String monHoliNm;

    private String tueYmd;
    private String tueUserId;
    private String tueImportance;
    private String tueDescription;
    private String tueHoliYn;
    private String tueHoliNm;

    private String wedYmd;
    private String wedUserId;
    private String wedImportance;
    private String wedDescription;
    private String wedHoliYn;
    private String wedHoliNm;

    private String thuYmd;
    private String thuUserId;
    private String thuImportance;
    private String thuDescription;
    private String thuHoliYn;
    private String thuHoliNm;

    private String friYmd;
    private String friUserId;
    private String friImportance;
    private String friDescription;
    private String friHoliYn;
    private String friHoliNm;

    private String satYmd;
    private String satUserId;
    private String satImportance;
    private String satDescription;
    private String satHoliYn;
    private String satHoliNm;
}
