package com.kfp.aams.domain.foreignassetmanagement.repository;

import com.kfp.aams.domain.foreignassetmanagement.entity.Szx2mm;
import com.kfp.aams.domain.foreignassetmanagement.entity.Szx2mmId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface Szx2mmRepository extends JpaRepository<Szx2mm, Szx2mmId> {

    Optional<Szx2mm> findFirstByCorpGrAndTrCoCd(String corpGr, String trCoCd);
}
