package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

@Data
public class MemoDto {
    private String dt;
    private String title;
    private String creUser;
    private String priority;
    private String sort;
    private String text;
    private byte[] textBytes;
    private Boolean textModified;
    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
