package com.kfp.aams.domain.dailyadvisory.repository;

import com.kfp.aams.domain.dailyadvisory.entity.Szm0gi;
import com.kfp.aams.domain.dailyadvisory.entity.Szm0giId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface Szm0giRepository extends JpaRepository<Szm0gi, Szm0giId> {

    List<Szm0gi> findByCorpGrAndFundCdOrderByBfGyulYmdDesc(String corpGr, String fundCd);
}
