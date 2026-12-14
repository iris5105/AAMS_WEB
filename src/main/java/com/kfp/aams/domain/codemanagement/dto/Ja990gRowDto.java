package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

@Data
public class Ja990gRowDto {
    private String objId;
    private String xxObjId;
    private String trCd;
    private String xxTrCd;
    private String colorNaye;
    private String origObjId;
    private String origTrCd;
    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
