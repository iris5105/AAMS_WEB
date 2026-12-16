package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

@Data
public class FwWebErrLogDto {
    private String traceId;
    private String occurredAt;
    private Integer httpStatus;
    private String errorCode;
    private String screenId;
    private String requestMethod;
    private String requestUri;
    private String userId;
    private String userNm;
    private String clientIp;
    private String corpGr;
    private String corpNm;
    private String errorClass;
    private String errorService;
    private String errorMessage;
    private String requestParams;
    private String detailReport;
    private String procStatus;
    private String procUserId;
    private String procUserNm;
    private String procDt;
    private String procMemo;

    private Boolean isUpdated;
    private String rowStatus;
}
