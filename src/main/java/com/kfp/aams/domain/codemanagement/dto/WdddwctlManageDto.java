package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

@Data
public class WdddwctlManageDto {
    private String sqlRemark;
    private String dddwId;
    private Integer seq;
    private String sqlColumns;
    private String sqlTables;
    private String sqlWhere;

    private String origDddwId;
    private Integer origSeq;

    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
