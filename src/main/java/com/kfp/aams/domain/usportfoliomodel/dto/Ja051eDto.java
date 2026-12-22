package com.kfp.aams.domain.usportfoliomodel.dto;

import lombok.Data;

/**
 * 자료교환용 테이블별 자료조회 및 생성 (w_ja051e / d_ja051e1) DTO
 */
@Data
public class Ja051eDto {
    private String chk;
    private String tableNm;
    private Long tableSeq;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private String selectSql;
    private String selectTable;
    private String fileCopy;
    private String headerNm;
    private String cmnt;
    private String sendGroup;
}
