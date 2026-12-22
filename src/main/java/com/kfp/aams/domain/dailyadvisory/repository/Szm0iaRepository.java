package com.kfp.aams.domain.dailyadvisory.repository;

import com.kfp.aams.domain.dailyadvisory.entity.Szm0ia;
import com.kfp.aams.domain.dailyadvisory.entity.Szm0iaId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface Szm0iaRepository extends JpaRepository<Szm0ia, Szm0iaId> {

    Optional<Szm0ia> findByCorpGrAndFundCd(String corpGr, String fundCd);

    List<Szm0ia> findByCorpGrOrderByFundCdAsc(String corpGr);
}
