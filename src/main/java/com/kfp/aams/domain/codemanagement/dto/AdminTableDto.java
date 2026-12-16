package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

@Data
public class AdminTableDto {
    private String owner;
    private String tableName;
    private String comments;
    private String tablespaceName;
    private Long numRows;
    private Long blocks;
    private Long avgRowLen;
    private String initialExtent;
    private String lastAnalyzed;
    private String bufferPool;
    private String partitioned;

    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
