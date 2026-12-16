package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

@Data
public class FwWebErrHistDto {
    private Long histId;
    private String traceId;
    private String procStatus;
    private String procUserId;
    private String procUserNm;
    private String procDt;
    private String procMemo;
}
