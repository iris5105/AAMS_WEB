package com.kfp.aams.domain.assetmanagement.repository;

import com.kfp.aams.domain.assetmanagement.entity.Ga;
import com.kfp.aams.domain.assetmanagement.entity.GaId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GaRepository extends JpaRepository<Ga, GaId> {

    int countByCorpGrAndYm(String corpGr, String ym);
}
