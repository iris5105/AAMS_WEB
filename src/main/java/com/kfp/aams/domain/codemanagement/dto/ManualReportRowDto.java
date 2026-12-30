package com.kfp.aams.domain.codemanagement.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ManualReportRowDto {
    private String bun;
    private String timeNm;
    private String title;
    private String workUser;
    private String sbNm;
    private String manualRowid;
    private String manualCwork;
    private Integer manualHighlight;
    private String detailCwork;
    private Integer detailHighlight;
    private String objId;
    private String objNo;
    private String objHelp;
}
