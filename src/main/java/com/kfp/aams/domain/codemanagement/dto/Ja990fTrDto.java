package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

@Data
public class Ja990fTrDto {
    private String trCd;
    private String trNm;
    private String trDrGb;
    private String origTrCd;

    private boolean isNew;
    private boolean isUpdated;
    private boolean isDeleted;
    private String rowStatus;
}
