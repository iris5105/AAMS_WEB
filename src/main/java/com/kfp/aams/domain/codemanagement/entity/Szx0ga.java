package com.kfp.aams.domain.codemanagement.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "\"SZX0GA\"")
@IdClass(Szx0gaId.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Szx0ga {

    @Id
    @Column(name = "\"TR_CD\"", length = 3, nullable = false)
    private String trCd;

    @Id
    @Column(name = "\"UPMU_GB\"", length = 1, nullable = false)
    private String upmuGb;

    @Id
    @Column(name = "\"JASAN_GB\"", length = 4, nullable = false)
    private String jasanGb;

    @Id
    @Column(name = "\"ROW_NO\"", nullable = false)
    private Long rowNo;

    @Column(name = "\"GWAMOK\"", length = 5)
    private String gwamok;

    @Column(name = "\"CHADAE_GB\"", length = 1)
    private String chadaeGb;

    @Column(name = "\"JEOKYO_CD\"", length = 3)
    private String jeokyoCd;
}
