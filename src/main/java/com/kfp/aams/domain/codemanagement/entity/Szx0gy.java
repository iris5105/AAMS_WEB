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
@Table(name = "\"SZX0GY\"")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Szx0gy {

    @Id
    @Column(name = "\"JEOKYO_CD\"", length = 3, nullable = false)
    private String jeokyoCd;

    @Column(name = "\"JEOKYO_NM\"", length = 30)
    private String jeokyoNm;

    @Column(name = "\"JEOKYO_GR\"", length = 3)
    private String jeokyoGr;
}
