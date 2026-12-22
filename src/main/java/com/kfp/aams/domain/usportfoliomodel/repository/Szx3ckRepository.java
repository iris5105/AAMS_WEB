package com.kfp.aams.domain.usportfoliomodel.repository;

import com.kfp.aams.domain.usportfoliomodel.entity.Szx3ck;
import com.kfp.aams.domain.usportfoliomodel.entity.Szx3ckId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface Szx3ckRepository extends JpaRepository<Szx3ck, Szx3ckId> {

    @Query("SELECT DISTINCT s.corpGr, s.errMsg, s.color FROM Szx3ck s " +
           "WHERE s.corpGr = :corpGr " +
           "ORDER BY s.color ASC, s.errMsg ASC")
    List<Object[]> findDistinctErrRows(@Param("corpGr") String corpGr);

    long countByCorpGr(String corpGr);
}
