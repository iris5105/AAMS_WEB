package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

public final class AdminTableReportDto {
    private AdminTableReportDto() {
    }

    @Data
    public static class Table {
        private String selectTable;
        private String tableInfo;
    }

    @Data
    public static class Column {
        private Integer columnId;
        private String columnName;
        private String columnType;
        private String nullable;
        private String colComment;
        private String columnLength;
    }

    @Data
    public static class IndexColumn {
        private String indexName;
        private String tablespaceName;
        private String uniq;
        private Integer columnPosition;
        private String columnName;
        private Integer columnLength;
    }
}
