package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

@Data
public class FwUserMstManageDto {
    private String sysId;
    private String corpGr;
    private String userId;
    private String origUserId;
    private String userNm;
    private String naye1;
    private String adminYn;
    private String watchmanYn;
    private String inYmd;
    private String outYmd;
    private String deptCd;
    private String regNum;
    private String unSymd;
    private String naye2;
    private String naye4;
    private String bookmarkStart;
    private String eMail;
    private String telNo;

    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
