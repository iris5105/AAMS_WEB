package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

@Data
public class Ja990fMarketDto {
    private String trCd;
    private String dancGb;

    private String origTrCd;
    private String origDancGb;

    private boolean isNew;
    private boolean isUpdated;
    private boolean isDeleted;
    private String rowStatus;
}
