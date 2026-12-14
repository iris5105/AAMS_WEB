package com.kfp.aams.domain.codemanagement.dto;

import java.util.List;
import lombok.Data;

@Data
public class ManualSaveRequest {
    private String bun;
    private List<ManualDto> masters;
    private List<ManualDetailDto> details;
}
