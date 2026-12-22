package com.kfp.aams.domain.usportfoliomodel.dto;

import lombok.Data;

/**
 * W_JA051C 핀케치 주문자료 발송 우측 전송대상 테이블 DTO (d_ja051c2.srd 1:1 매핑)
 */
@Data
public class Ja051cDetailDto {

    private String chk;
    private String tableNm;
    private Long tableSeq;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private String selectSql;
    private String headerNm;
    private String cmnt;
    private String selectTable;
    private String fileCopy;
    private String copyFileName;
    private String dataGb;
    private String dataDirection;
    private String dataName;
    private String ftpIp;
    private String ftpPort;
    private String ftpPassive;
    private String ftpUser;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private String ftpPw;
    private String ftpPath;
    private String hostIp;
    private String hostUser;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private String hostPw;
    private String hostPath;
    private String bigo;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private String shellCmd;
}
