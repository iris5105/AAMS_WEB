package com.kfp.aams.domain.systemmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 첨부파일관리(W_NOTICE_FILE / 9521) 통합 DTO
 * - Mode 1 (저장파일): d_notice_file_list
 * - Mode 2 (삭제파일): d_notice_file_list2
 * - Mode 3 (디렉토리체크): d_notice_file_list3
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NoticeFileDto {

    private String status;       // 1/2/3/4/S/F
    private String sysId;
    private String corpGr;
    private String companyName;
    private String boardNo;
    private Long docuNo;
    private String docuTitle;
    private Integer attachSeq;
    private String orgFileName;
    private String modFileName;
    private String fileName;
    private String serverPath;
    private Long fileSize;
    private String compression;

    // Mode 2 (삭제파일 - WLOG02T)
    private String logYmdt;
    private String logUser;
    private String logGb;
    private String tableId;
    private Long serialNo;

    // Mode 3 (디렉토리체크)
    private String exist;        // '1': 파일보유, '0': 없음
}
