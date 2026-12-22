package com.kfp.aams.domain.usportfoliomodel.repository;

import com.kfp.aams.domain.usportfoliomodel.entity.Sym0ya;
import com.kfp.aams.domain.usportfoliomodel.entity.Sym0yaId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface Sym0yaRepository extends JpaRepository<Sym0ya, Sym0yaId> {

    long countByCorpGrAndJmCdAndJasanGb(String corpGr, String jmCd, String jasanGb);

    Optional<Sym0ya> findFirstByCorpGrAndJmCd(String corpGr, String jmCd);

    Optional<Sym0ya> findFirstByCorpGrAndJmCdAndJasanGb(String corpGr, String jmCd, String jasanGb);

    Optional<Sym0ya> findFirstByCorpGrAndCurrencyAndGyuljeJm(String corpGr, String currency, String gyuljeJm);

    Optional<Sym0ya> findFirstByCorpGrAndCurrencyAndGyuljeJmAndJasanGb(
            String corpGr, String currency, String gyuljeJm, String jasanGb);

    @Query("SELECT COUNT(s) FROM Sym0ya s " +
           "WHERE s.corpGr = :corpGr " +
           "  AND s.jasanGb = :jasanGb " +
           "  AND (:keyword IS NULL OR :keyword = '' " +
           "       OR UPPER(s.jmCd) LIKE CONCAT('%', UPPER(:keyword), '%') " +
           "       OR UPPER(s.jmNm) LIKE CONCAT('%', UPPER(:keyword), '%'))")
    long countTotal(@Param("corpGr") String corpGr,
                    @Param("jasanGb") String jasanGb,
                    @Param("keyword") String keyword);
}
