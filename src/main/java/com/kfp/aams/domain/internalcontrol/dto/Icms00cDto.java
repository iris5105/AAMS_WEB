package com.kfp.aams.domain.internalcontrol.dto;

import com.kfp.aams.domain.internalcontrol.entity.Rchk;

public record Icms00cDto(String scale, String resp, String rdtl_cd, String rdtl,
                         String rdut, String rchk_item, String rchk_mthd) {
    public Icms00cDto(Rchk r) {
        this(r.getScale(),r.getResp(),r.getRdtlCd(),r.getRdtl(),r.getRdut(),r.getRchkItem(),r.getRchkMthd());
    }
}