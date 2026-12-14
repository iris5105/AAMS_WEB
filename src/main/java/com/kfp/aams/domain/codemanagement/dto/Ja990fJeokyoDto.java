package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

@Data
public class Ja990fJeokyoDto {
    private String jeokyoCd;
    private String jeokyoNm;
    private String jeokyoGr;
    private String origJeokyoCd;

    private boolean isNew;
    private boolean isUpdated;
    private boolean isDeleted;
    private String rowStatus;
}
