package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

@Data
public class Ja990fEntryDto {
    private String trCd;
    private String upmuGb;
    private String jasanGb;
    private Long rowNo;
    private String gwamok;
    private String chadaeGb;
    private String jeokyoCd;

    private String xxGwamok;
    private String xxJeokyoCd;

    private String origTrCd;
    private String origUpmuGb;
    private String origJasanGb;
    private Long origRowNo;

    private boolean isNew;
    private boolean isUpdated;
    private boolean isDeleted;
    private String rowStatus;

    public String getGwamokNm() {
        return xxGwamok;
    }

    public void setGwamokNm(String gwamokNm) {
        this.xxGwamok = gwamokNm;
    }

    public String getJeokyoNm() {
        return xxJeokyoCd;
    }

    public void setJeokyoNm(String jeokyoNm) {
        this.xxJeokyoCd = jeokyoNm;
    }
}
