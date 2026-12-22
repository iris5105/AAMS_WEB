package com.kfp.aams.domain.foreignassetmanagement.repository;

import com.kfp.aams.domain.foreignassetmanagement.entity.Syt0mgLoad;
import com.kfp.aams.domain.foreignassetmanagement.entity.Syt0mgLoadId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface Syt0mgLoadRepository extends JpaRepository<Syt0mgLoad, Syt0mgLoadId> {

    List<Syt0mgLoad> findByCorpGrAndTrYmdOrderByTrSeqAsc(String corpGr, LocalDate trYmd);
}
