package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

/**
 * FW_W_LOG_VIEW1 기간별 프로그램 사용이력 조회 DTO (fw_d_log_view1_1.srd)
 */
@Data
public class FwLogView1Dto {

    private Long logSeq;
    private String siteId;
    private String userId;
    private String userNm;
    private String pcIp;
    private String deptNm;
    private String startYn;
    private String useCd;
    private String useCdnm;
    private String pgmNo;
    private String pgmId;
    private String pgmNm;
    private String errYn;
    private String pgmType;
    private String issueDate;
    private String issueTime;
    private String issueDatetime;
    private String nextIssueDatetime;
    private String endIssueDatetime;
    private String userFindtext;
}
