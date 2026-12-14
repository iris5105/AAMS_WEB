package com.kfp.aams.domain.codemanagement.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "HISTORY_BLOB")
@Getter @Setter @NoArgsConstructor
public class HistoryBlob {
    @Id @Column(name = "BFNAME") private String bfname;
    @Lob @Column(name = "CLOB_S") private String clobS;
}
