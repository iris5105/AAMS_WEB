package com.kfp.aams.domain.systemmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 공지사항 확인내역(FW_W_NOTICE_CHECK) 열람자 / 미열람자 DTO
 * - PB fw_d_board_doc_check_03.srd (열람자) / fw_d_board_doc_check_04.srd (미열람자) 대응
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FwNoticeCheckUserDto {

    private String corpGr;
    private String corpNm;     // SZX0AA.COMPANY_NAME (PB d_dddwctl corp_gr 명칭)
    private String userId;     // 열람자: read_user, 미열람자: user_id
    private String userNm;
    private String readDtm;    // 열람자 읽은 일시 (YYYY-MM-DD HH24:MI:SS)
}
