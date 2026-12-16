package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

@Data
public class FwPgmLogsDto {
    private String siteId;
    private String sysId;
    private String issueDate;
    private String issueTime;
    private String deptCd;
    private String deptNm;
    private String userId;
    private String userNm;
    private String pgmId;
    private String pgmNm;
    private Long dateSum;
}
