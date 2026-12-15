package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

@Data
public class Ja990jDto {
    private String nationCd;
    private String holiYmd;
    private String originalHoliYmd;
    private String holiNm;
    private String lunar;
    private String lunarYun;
    private Integer pVisible;
    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
