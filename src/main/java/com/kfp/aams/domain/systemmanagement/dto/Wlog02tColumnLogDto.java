package com.kfp.aams.domain.systemmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 테이블 LOG 조회(W_WLOG02T_LOG_LIST / 9316) 컬럼 상세 DTO
 * - PB d_wlog02t_log_list.srd 대응
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Wlog02tColumnLogDto {

    private String corpGr;
    private String columnId;
    private String keyYn;
    private String data;
    private String oldData;
}
