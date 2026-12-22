package com.kfp.aams.domain.subscriptionrights.repository;

import com.kfp.aams.domain.subscriptionrights.entity.Sjg1fc;
import com.kfp.aams.domain.subscriptionrights.entity.Sjg1fcId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface Sjg1fcRepository extends JpaRepository<Sjg1fc, Sjg1fcId> {

    long countByJcJoin(String jcJoin);
}
