package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

@Data
public class HistoryReportRowDto {
    private String ymd;
    private String basis;
    private String title;
    private String sebuCd;
    private String sebuCdNm;
    private String subject;
}
