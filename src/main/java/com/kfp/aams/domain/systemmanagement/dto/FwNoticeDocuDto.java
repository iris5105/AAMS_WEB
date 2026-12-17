package com.kfp.aams.domain.systemmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 공지사항 등록(FW_W_NOTICE: 9501 전체공지 / 9503 회사별공지 / 9505 IT개선사항) 문서 DTO
 * - PB fw_d_notice_1.srd / fw_d_notice_2.srd (FW_DOCU_MST) 대응
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FwNoticeDocuDto {

    private String sysId;
    private String corpGr;
    private String boardNo;
    private Long docuNo;
    private String docuTitle;
    private String docuContent;   // CLOB (HTML)
    private Integer treeLevel;
    private String startDtm;      // YYYY-MM-DD (조회/입력 표시용)
    private String endDtm;        // YYYY-MM-DD (nullable)
    private String membType;      // all: 전체조회, part: 부분조회, itchk: IT개선사항
    private String roleNo;
    private String errType;       // SYSE001 코드 (membType='itchk' 일 때 표시)
    private String holdYn;        // N: 공지허가, Y: 공지보류
    private String ontopYn;       // Y: 상단고정, N: 일반
    private String writerName;
    private String linkedPgmNo;
    private String regDt;
    private String regId;
    private String updDt;
    private String updId;
    private String show;          // Y: 게시중, N: 미게시

    // 표준 CUD 상태 필드
    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
