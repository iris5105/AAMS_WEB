package com.kfp.aams.domain.systemmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 테이블 LOG 조회(W_WLOG02T_LOG_LIST / 9316) 마스터 목록 DTO
 * - PB d_wlog02t_table_log_list.srd 대응
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Wlog02tTableLogDto {

    private String corpGr;
    private String logYmdt;
    private String logUser;
    private String logGb;      // I: 입력작업, U: 수정작업, D: 삭제작업
    private String tableId;
    private Long serialNo;
    private String tableNm;
}
