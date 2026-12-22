package com.kfp.aams.domain.usportfoliomodel.repository;

import com.kfp.aams.domain.usportfoliomodel.entity.SrsCd;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SrsCdRepository extends JpaRepository<SrsCd, String> {

    List<SrsCd> findAllByOrderByWeekAscStkprcAsc();

    List<SrsCd> findByIsinCdContainingOrderByWeekAscStkprcAsc(String isinCd);
}
