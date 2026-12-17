package com.kfp.aams.domain.systemmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * LOG 테이블 관리(W_WLOG01M_LOG_TABLE / 9315) DTO
 * - PB d_wlog01m_log_table.srd (WLOG01M) 대응
 * - xx_table_id(xxTableId) <-> tableNm 양방향 매핑 준수
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Wlog01mLogTableDto {

    private String tableId;
    private String origTableId;
    private String xxTableId;
    private String insertYn;
    private String updateYn;
    private String deleteYn;

    // 표준 CUD 상태 필드
    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;

    public String getTableNm() {
        return this.xxTableId;
    }

    public void setTableNm(String tableNm) {
        this.xxTableId = tableNm;
    }
}
