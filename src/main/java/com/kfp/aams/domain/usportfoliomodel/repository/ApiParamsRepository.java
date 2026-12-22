package com.kfp.aams.domain.usportfoliomodel.repository;

import com.kfp.aams.domain.usportfoliomodel.entity.ApiParams;
import com.kfp.aams.domain.usportfoliomodel.entity.ApiParamsId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * API_PARAMS JPA 리포지토리
 */
public interface ApiParamsRepository extends JpaRepository<ApiParams, ApiParamsId> {

    List<ApiParams> findByTrCoCdOrderByGrCdAscScdAscCompanyAsc(String trCoCd);
}
