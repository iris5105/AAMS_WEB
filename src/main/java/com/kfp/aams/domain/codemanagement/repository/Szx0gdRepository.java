package com.kfp.aams.domain.codemanagement.repository;

import com.kfp.aams.domain.codemanagement.entity.Szx0gd;
import com.kfp.aams.domain.codemanagement.entity.Szx0gdId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface Szx0gdRepository extends JpaRepository<Szx0gd, Szx0gdId> {
    void deleteByTrCd(String trCd);
}
