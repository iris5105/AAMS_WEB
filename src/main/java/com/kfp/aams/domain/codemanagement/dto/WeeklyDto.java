package com.kfp.aams.domain.codemanagement.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class WeeklyDto {
    private String corpGr;
    private LocalDate ymd;
    private LocalDate tymd;
    private String sbNm;
    private LocalDateTime creYmd;
    private String subject;
    private String report;
    private String bgroup;
    private String fexp;
    private String clobD;
    private String clobR;
    private String orgFname;
    private String sebuCd;
    private Integer pVisible;
    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
    private boolean editable;
}
