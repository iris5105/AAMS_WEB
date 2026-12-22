package com.kfp.aams.domain.usportfoliomodel.repository;

import com.kfp.aams.domain.usportfoliomodel.entity.CronQ;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CronQRepository extends JpaRepository<CronQ, String> {

    List<CronQ> findAllByOrderByCronKeyAscProcNameAsc();
}
