package com.kfp.aams.domain.codemanagement.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WeeklyReportRowDto {
    private String fymd;
    private String tymd;
    private String sbCd;
    private String userNm;
    private String subject;
    private String result;
    private String detail;
}
