package com.kfp.aams.domain.usportfoliomodel.repository;

import com.kfp.aams.domain.usportfoliomodel.entity.Syx2mm;
import com.kfp.aams.domain.usportfoliomodel.entity.Syx2mmId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface Syx2mmRepository extends JpaRepository<Syx2mm, Syx2mmId> {

    Optional<Syx2mm> findFirstByCorpGrAndTrustee(String corpGr, String trustee);
}
