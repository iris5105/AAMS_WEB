package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

@Data
public class FwRoleSettingDto {
    private String sysId;
    private String roleCatNo;
    private String roleCatNm;
    private String userTblCol;
    private String codeListDwo;
    private String codeListSql;
    private String searchType;
    private String roleCatDesc;

    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
