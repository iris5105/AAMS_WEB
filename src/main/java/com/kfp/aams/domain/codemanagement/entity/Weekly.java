package com.kfp.aams.domain.codemanagement.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Table(name = "WEEKLY")
@IdClass(WeeklyId.class)
@Getter @Setter @NoArgsConstructor
public class Weekly {
    @Id @Column(name = "CORP_GR") private String corpGr;
    @Id @Column(name = "SB_NM") private String sbNm;
    @Id @Column(name = "CRE_YMD") private LocalDateTime creYmd;
    @Column(name = "YMD") private LocalDate ymd;
    @Column(name = "TYMD") private LocalDate tymd;
    @Column(name = "SUBJECT") private String subject;
    @Column(name = "REPORT") private String report;
    @Column(name = "BGROUP") private String bgroup;
    @Column(name = "SEBU_CD") private String sebuCd;
    @Lob @Column(name = "CLOB_D") private String clobD;
    @Lob @Column(name = "CLOB_R") private String clobR;
}
