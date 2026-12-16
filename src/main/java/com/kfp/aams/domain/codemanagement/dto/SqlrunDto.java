package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

@Data
public class SqlrunDto {
    private String sqlKey;
    private String sqlTitle;
    private String runSql;
    private String ddlSyntax;
    private String titleTable;
    private String keyColumn;

    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
