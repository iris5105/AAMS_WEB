package com.kfp.aams.domain.internalcontrol.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name="RCHK")
@IdClass(Rchk.Key.class)
@Getter @NoArgsConstructor
public class Rchk {
    public static final int METHOD_LENGTH = 1600;
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class Key implements java.io.Serializable {
        private String scale, resp, rdtlCd;
    }
    @Id @Column(length=1) private String scale;
    @Id @Column(length=4) private String resp;
    @Id @Column(name="RDTL_CD",length=4) private String rdtlCd;
    @Setter @Column(length=800) private String rdtl;
    @Setter @Column(length=800) private String rdut;
    @Setter @Column(name="RCHK_ITEM",length=800) private String rchkItem;
    @Setter @Column(name="RCHK_MTHD",length=METHOD_LENGTH) private String rchkMthd;

    public Rchk(Key key) {
        scale=key.scale;
        resp=key.resp;
        rdtlCd=key.rdtlCd;
    }
}