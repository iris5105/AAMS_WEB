package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

@Data
public class PgmMstAllDto {
    private String sysId;
    private String pgmNo;
    private String pgmId;
    private String pgmGo;
    private String pgmNm;
    private String pgmIcon;
    private String parentPgm;
    private String pgmDesc;
    private String ioType;
    private String platformType;
    private Integer treeLevel;
    private String parameter1;
    private Integer sortOrder;

    private Boolean isUpdated;
    private String rowStatus;
}
