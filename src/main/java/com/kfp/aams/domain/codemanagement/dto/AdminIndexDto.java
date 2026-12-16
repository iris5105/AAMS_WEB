package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

@Data
public class AdminIndexDto {
    private String tableName;
    private String indexName;
    private String tablespaceName;
    private String initialExtent;
    private String uniqueness;
    private Long pctFree;
    private Long blevel;
    private String status;
    private String created;
    private Long columnPosition;
    private String columnName;
    private Long columnLength;
    private String nextExtent;
    private Long numRows;
    private String lastAnalyzed;
    private String partitioned;
    private String bufferPool;
}
