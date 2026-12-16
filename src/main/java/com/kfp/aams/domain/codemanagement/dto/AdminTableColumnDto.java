package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

@Data
public class AdminTableColumnDto {
    private String owner;
    private String tableName;
    private Long columnId;
    private String columnName;
    private String dataType;
    private String comments;
    private String nullable;
    private String length;

    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
