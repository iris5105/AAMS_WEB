package com.kfp.aams.domain.codemanagement.entity;

import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode
public class WeeklyId implements Serializable {
    private String corpGr;
    private String sbNm;
    private LocalDateTime creYmd;
}
