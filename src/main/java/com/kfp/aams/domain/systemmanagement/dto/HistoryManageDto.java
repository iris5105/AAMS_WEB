package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

@Data
public class HistoryManageDto {
    private String bfname;
    private String ymd;
    private String sebuCd;
    private String client;
    private String basis;
    private String title;
    private String fexp;
    private String orgFname;
    private String clobS;

    private Boolean clobUpdated;
    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
