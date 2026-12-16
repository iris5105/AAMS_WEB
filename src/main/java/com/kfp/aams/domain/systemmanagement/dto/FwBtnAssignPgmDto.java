package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

@Data
public class FwBtnAssignPgmDto {
    private String sysId;
    private String roleNo;
    private String pgmNo;

    private Integer treeLevel;
    private String pgmId;
    private String pgmGo;
    private String pgmNm;
    private String pgmKindCode;
    private Long sortOrder;
    private String parentPgm;
    private Integer childCnt;

    private String validDtYn;
    private String validDtFrom;
    private String validDtTo;

    private String commBtnAuthYn;
    private String cancelAuthYn;
    private String retrieveAuthYn;
    private String inputAuthYn;
    private String ext1AuthYn;
    private String deleteAuthYn;
    private String updateAuthYn;
    private String printAuthYn;
    private String excelAuthYn;
    private String executeAuthYn;
    private String indivBtnAuthYn;

    private Boolean isUpdated;
    private String rowStatus;
}
