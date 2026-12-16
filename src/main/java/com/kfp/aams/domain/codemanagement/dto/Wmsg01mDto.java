package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

@Data
public class Wmsg01mDto {
    private String id;
    private String title;
    private String text;
    private Integer icon;
    private Integer button;
    private Integer defaultValue;

    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
