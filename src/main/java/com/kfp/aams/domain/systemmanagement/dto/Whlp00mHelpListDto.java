package com.kfp.aams.domain.systemmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 도움말 관리(W_WHLP00M_HELP_LIST / 9314) 목록 및 상세 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Whlp00mHelpListDto {

    private String pgmNo;
    private String pgmId;
    private String pgmGo;
    private String pgmNm;
    private String fullpgm2;
    private String regist;      // 'Y': 등록, 'N': 미등록
    private String helpContent; // 도움말 본문 텍스트

    // 표준 CUD 상태 필드
    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
