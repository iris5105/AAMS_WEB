package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

@Data
public class PgmMstRowDto {
    private String sysId;
    private String pgmNo;
    private String pgmId;
    private String pgmGo;
    private String pgmNm;
    private String pgmIcon;
    private Integer sortOrder;
    private String parentPgm;
    private String ioType;
    private String treeLine;

    private Boolean isUpdated;
    private String rowStatus;
}
