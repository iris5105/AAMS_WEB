package com.kfp.aams.domain.dailyadvisory.dto;

import lombok.Data;

/** d_ja990d_t1c 조회 전용 종목 변경이력 */
@Data
public class Ja990dHistoryDto {
    private String jmCd;
    private String ymd;
    private String chgColumn;
    private String bfData;
    private String afData;
    private String updUser;
}
