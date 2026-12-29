package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

@Data
public class FwRolePgmTreeDto {
    private String sysId;
    private String roleNo;
    private String pgmNo;
    private String pgmNm;
    private String pgmId;
    private String pgmGo;
    private String parentPgm;
    private Integer treeLevel;
    private Integer pgmSeq;
    private String pgmType;
    private String pgmChk;
}
