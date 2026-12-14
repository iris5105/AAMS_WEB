package com.kfp.aams.domain.codemanagement.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "\"SZX0GC\"")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Szx0gc {

    @Id
    @Column(name = "\"TR_CD\"", length = 3, nullable = false)
    private String trCd;

    @Column(name = "\"TR_NM\"", length = 26)
    private String trNm;

    @Column(name = "\"TR_DR_GB\"", length = 1)
    private String trDrGb;
}
