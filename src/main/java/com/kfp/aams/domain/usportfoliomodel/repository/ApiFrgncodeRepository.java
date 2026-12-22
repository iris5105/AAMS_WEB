package com.kfp.aams.domain.usportfoliomodel.repository;

import com.kfp.aams.domain.usportfoliomodel.entity.ApiFrgncode;
import com.kfp.aams.domain.usportfoliomodel.entity.ApiFrgncodeId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ApiFrgncodeRepository extends JpaRepository<ApiFrgncode, ApiFrgncodeId> {

    @Query("SELECT a FROM ApiFrgncode a " +
           "WHERE (:frid IS NULL OR :frid = '' OR :frid = 'ALL' OR a.frid = :frid) " +
           "  AND (:keyword IS NULL OR :keyword = '' " +
           "       OR UPPER(a.frgn) LIKE CONCAT('%', UPPER(:keyword), '%') " +
           "       OR UPPER(a.enam) LIKE CONCAT('%', UPPER(:keyword), '%') " +
           "       OR a.knam LIKE CONCAT('%', :keyword, '%') " +
           "       OR UPPER(a.symb) LIKE CONCAT('%', UPPER(:keyword), '%')) " +
           "ORDER BY a.frid ASC, a.frgn ASC")
    List<ApiFrgncode> searchList(@Param("frid") String frid, @Param("keyword") String keyword);
}
