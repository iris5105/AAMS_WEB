package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

@Data
public class FwBtnRoleAssignMenuDto {
    private Integer levelNo;
    private String sysId;
    private String pgmNo;
    private String pgmId;
    private String pgmGo;
    private String pgmNm;
    private String pgmKindCode;
    private String pgmIcon;
    private Long sortOrder;
    private String parentPgm;
    private Integer childCnt;
}
