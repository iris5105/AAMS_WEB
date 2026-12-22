package com.kfp.aams.domain.usportfoliomodel.repository;

import com.kfp.aams.domain.usportfoliomodel.entity.CronStatus;
import com.kfp.aams.domain.usportfoliomodel.entity.CronStatusId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CronStatusRepository extends JpaRepository<CronStatus, CronStatusId> {

    List<CronStatus> findByCronKeyOrderByRunTimeDesc(String cronKey);
}
