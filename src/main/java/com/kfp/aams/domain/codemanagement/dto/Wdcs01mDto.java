package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

@Data
public class Wdcs01mDto {
    private String columnNm;
    private Integer columnSeq;
    private String codeSelect;
    private String editSelect;
    private String headerNm;
    private String returnColumn;
    private String windowNm;
    private String cmnt;
    private String columnSize;

    private String origColumnNm;
    private Integer origColumnSeq;

    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
