package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

@Data
public class FwRoleMembDto {
    private String sysId;
    private String roleNo;
    private Integer membSeq;

    private String membCode1;
    private String membName1;
    private String membCode2;
    private String membName2;
    private String membCode3;
    private String membName3;
    private String membCode4;
    private String membName4;
    private String membCode5;
    private String membName5;
    private String membCode6;
    private String membName6;
    private String membCode7;
    private String membName7;
    private String membCode8;
    private String membName8;

    private String validDtYn;
    private String validDtFrom;
    private String validDtTo;
    private String ioType;

    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
