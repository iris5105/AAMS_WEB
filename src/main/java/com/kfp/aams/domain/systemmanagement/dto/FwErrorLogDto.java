package com.kfp.aams.domain.systemmanagement.dto;

import lombok.Data;

/**
 * FW_W_LOG_VIEW1 에러 상세 로그 DTO (fw_d_error_log.srd)
 */
@Data
public class FwErrorLogDto {

    private Long logSeq;
    private Long errImageByte;
    private String errText;
}
