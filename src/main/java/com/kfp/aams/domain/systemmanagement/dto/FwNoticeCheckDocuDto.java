package com.kfp.aams.domain.systemmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 공지사항 확인내역(FW_W_NOTICE_CHECK: 9502/9504/9506) 공지 목록 DTO
 * - PB fw_d_board_doc_check_02.srd 대응
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FwNoticeCheckDocuDto {

    private String sysId;
    private String corpGr;
    private String boardNo;
    private Long docuNo;
    private String docuTitle;
    private Integer treeLevel;
    private String startDtm;      // YYYY-MM-DD
    private String endDtm;        // YYYY-MM-DD
    private String membType;      // all: 전체공지, part: 회사공지, itchk: IT요청
    private String roleNo;
    private String holdYn;
    private String ontopYn;
    private String writerName;
    private String linkedPgmNo;
    private String regDt;
    private String regId;
    private String updDt;
    private String updId;
    private Long cnt;             // 조회수 (FW_DOCU_LOG 건수)
    private String show;          // Y: 게시중, N: 미게시
}
