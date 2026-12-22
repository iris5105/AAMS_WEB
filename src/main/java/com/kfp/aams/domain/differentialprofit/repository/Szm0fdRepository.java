package com.kfp.aams.domain.differentialprofit.repository;

import com.kfp.aams.domain.differentialprofit.entity.Szm0fd;
import com.kfp.aams.domain.differentialprofit.entity.Szm0fdId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface Szm0fdRepository extends JpaRepository<Szm0fd, Szm0fdId> {

    @Query("SELECT f FROM Szm0fd f " +
           "WHERE f.corpGr = :corpGr " +
           "  AND f.mcCode = :mcCode " +
           "  AND f.fundCd <> f.mcCode " +
           "ORDER BY f.fundEnm DESC")
    List<Szm0fd> findDefaultSubFunds(@Param("corpGr") String corpGr, @Param("mcCode") String mcCode);
}
