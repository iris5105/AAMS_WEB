package com.kfp.aams.domain.codemanagement.repository;

import com.kfp.aams.domain.codemanagement.entity.Szx0ga;
import com.kfp.aams.domain.codemanagement.entity.Szx0gaId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface Szx0gaRepository extends JpaRepository<Szx0ga, Szx0gaId> {
    void deleteByTrCd(String trCd);
}
