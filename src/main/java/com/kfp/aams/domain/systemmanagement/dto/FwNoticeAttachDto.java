package com.kfp.aams.domain.systemmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 공지사항 첨부파일 DTO
 * - PB fw_d_notice_view_1.srd / fw_d_notice_3.srd (FW_DOCU_ATTACH) 대응
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FwNoticeAttachDto {

    private String sysId;
    private String corpGr;
    private String boardNo;
    private Long docuNo;
    private Integer attachSeq;
    private String orgFileName;
    private String modFileName;
    private String clientPath;
    private String serverPath;
    private Long fileSize;
    private String regDt;
    private String regId;
    private String updDt;
    private String updId;
    private String compression; // '1': zip 압축, '0': 비압축
}
