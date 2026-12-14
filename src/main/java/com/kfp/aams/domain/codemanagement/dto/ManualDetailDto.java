package com.kfp.aams.domain.codemanagement.dto;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ManualDetailDto {
    private String bfname, point, workTime, objId, cwork, xxObjId, objNo;
    private LocalDateTime creDt;
    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;
}
