package com.kfp.aams.domain.codemanagement.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.*;

@Entity
@Table(name = "HISTORY")
@Getter @Setter @NoArgsConstructor
public class History {
    @Id @Column(name = "BFNAME") private String bfname;
    @Column(name = "YMD") private LocalDate ymd;
    @Column(name = "SEBU_CD") private String sebuCd;
    @Column(name = "TITLE") private String title;
}
