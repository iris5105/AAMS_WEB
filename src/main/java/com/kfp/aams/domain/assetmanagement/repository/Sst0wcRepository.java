package com.kfp.aams.domain.assetmanagement.repository;

import com.kfp.aams.domain.assetmanagement.entity.Sst0wc;
import com.kfp.aams.domain.assetmanagement.entity.Sst0wcId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

public interface Sst0wcRepository extends JpaRepository<Sst0wc, Sst0wcId> {

    boolean existsByCorpGrAndTrYmdAndTrCdAndFundCdAndTrSeqNoAndCurrency(
            String corpGr, LocalDate trYmd, String trCd, String fundCd, Integer trSeqNo, String currency);
}
