package com.kfp.aams.domain.assetmanagement.repository;

import com.kfp.aams.domain.assetmanagement.entity.Skt0hs;
import com.kfp.aams.domain.assetmanagement.entity.Skt0hsId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

public interface Skt0hsRepository extends JpaRepository<Skt0hs, Skt0hsId> {

    boolean existsByCorpGrAndTrYmdAndFundCdAndTrCd(String corpGr, LocalDate trYmd, String fundCd, String trCd);
}
