package com.kfp.aams.domain.systemmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 공지사항관리(FW_W_NOTICE_CONFIG / 9500) 게시판 기본정보 DTO
 * - PB fw_d_notice_config_1.srd (FW_BOARD_MST) 대응
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FwNoticeConfigDto {

    private String sysId;
    private String boardNo;
    private String boardNm;
    private String boardType;     // notice: 공지사항, qna: 질의응답
    private String boardDesc;
    private String makeLogYn;     // Y: 읽음로그생성, N: 읽음로그미생성
    private Integer maxFileSize;  // MB 단위
    private String regDt;
    private String regId;
    private String updDt;
    private String updId;

    // 표준 CUD 상태 필드
    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
