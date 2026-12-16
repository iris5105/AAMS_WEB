package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

@Data
public class FwBtnRoleAssignRoleDto {
    private String sysId;
    private String roleNo;
    private String pgmNo;
    private String roleNm;
    private String roleDesc;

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
