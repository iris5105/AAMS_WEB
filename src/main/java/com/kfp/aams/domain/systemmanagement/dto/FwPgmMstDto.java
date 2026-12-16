package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

@Data
public class FwPgmMstDto {
    private String sysId;
    private String pgmNo;
    private String pgmId;
    private String pgmGo;
    private String pgmNm;
    private String pgmEnm;
    private String pgmLnm;
    private String pgmKindCode;
    private String pgmUseYn;
    private String menuUseYn;
    private String parentPgm;
    private String parentPgmNm;
    private Integer sortOrder;
    private String pgmIcon;
    private String urlLinkYn;
    private String linkedUrl;
    private String pgmDesc;
    private String ioType;
    private String platformType;
    private String platformType1;
    private String platformType2;
    private String platformType3;
    private String parameter1;
    private String parameter2;
    private String parameter3;
    private Integer treeLevel;
    private String treeLine;
    private Integer childCnt;

    private Boolean isNew;
    private Boolean isUpdated;
}
