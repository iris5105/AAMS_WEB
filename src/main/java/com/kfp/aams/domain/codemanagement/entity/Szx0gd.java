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
@Table(name = "\"SZX0GD\"")
@IdClass(Szx0gdId.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Szx0gd {

    @Id
    @Column(name = "\"TR_CD\"", length = 3, nullable = false)
    private String trCd;

    @Id
    @Column(name = "\"DANC_GB\"", length = 1, nullable = false)
    private String dancGb;
}
