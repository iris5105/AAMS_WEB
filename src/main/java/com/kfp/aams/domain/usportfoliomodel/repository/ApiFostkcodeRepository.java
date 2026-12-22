package com.kfp.aams.domain.usportfoliomodel.repository;

import com.kfp.aams.domain.usportfoliomodel.entity.ApiFostkcode;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApiFostkcodeRepository extends JpaRepository<ApiFostkcode, String> {

    boolean existsBySrscd(String srscd);
}
