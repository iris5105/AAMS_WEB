package com.kfp.aams.domain.usportfoliomodel.dto;

import java.util.List;

/**
 * W_JA032D 오류 요청 재처리 대상.
 */
public class Ja032dErrorResetRequestDto {

    private String tableNm;
    private String ymd;
    private String errorType;
    private List<String> apiKeys;

    public String getTableNm() {
        return tableNm;
    }

    public void setTableNm(String tableNm) {
        this.tableNm = tableNm;
    }

    public String getYmd() {
        return ymd;
    }

    public void setYmd(String ymd) {
        this.ymd = ymd;
    }

    public String getErrorType() {
        return errorType;
    }

    public void setErrorType(String errorType) {
        this.errorType = errorType;
    }

    public List<String> getApiKeys() {
        return apiKeys;
    }

    public void setApiKeys(List<String> apiKeys) {
        this.apiKeys = apiKeys;
    }
}
