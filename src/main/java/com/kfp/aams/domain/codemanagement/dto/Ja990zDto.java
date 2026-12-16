package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

@Data
public class Ja990zDto {
    private Integer procSeq;
    private String pgmId;
    private String origPgmId;
    private String pgmNm;

    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
