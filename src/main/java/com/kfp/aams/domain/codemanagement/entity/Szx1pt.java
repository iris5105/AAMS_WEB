package com.kfp.aams.domain.codemanagement.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "\"SZX1PT\"")
@IdClass(Szx1ptId.class)
@Getter @Setter @NoArgsConstructor
public class Szx1pt {
    @Id @Column(name = "OBJ_ID") private String objId;
    @Id @Column(name = "TR_CD") private String trCd;

    public Szx1pt(String objId, String trCd) {
        this.objId = objId;
        this.trCd = trCd;
    }
}
