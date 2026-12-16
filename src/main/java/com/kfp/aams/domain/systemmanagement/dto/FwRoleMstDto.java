package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

@Data
public class FwRoleMstDto {
    private String sysId;
    private String roleNo;
    private String pgmLv2;
    private String roleNm;
    private String roleDesc;

    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
