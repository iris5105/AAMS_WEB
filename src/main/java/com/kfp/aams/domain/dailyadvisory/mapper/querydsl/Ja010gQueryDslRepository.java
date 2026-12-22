package com.kfp.aams.domain.dailyadvisory.mapper.querydsl;

import com.kfp.aams.domain.dailyadvisory.entity.Sht0ye;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010gFilterDto.RowKey;

/**
 * JPA Repository for w_ja010g (자산보유잔액비교 점검)
 * - Pure JPA Entity (Sht0ye) update via Dirty Checking
 */
@Repository
@RequiredArgsConstructor
public class Ja010gQueryDslRepository {

    private final EntityManager em;

    public int updateConfirmYmd(String corpGr, LocalDate trYmd, Set<RowKey> targets) {
        if (corpGr == null || corpGr.isBlank() || trYmd == null) return 0;

        List<Sht0ye> list = em.createQuery("SELECT y FROM Sht0ye y WHERE y.corpGr = :corpGr AND y.trYmd = :trYmd", Sht0ye.class)
                .setParameter("corpGr", corpGr.trim())
                .setParameter("trYmd", trYmd)
                .getResultList();

        LocalDateTime now = (LocalDateTime) em.createNativeQuery("SELECT CAST(SYSDATE AS TIMESTAMP) FROM DUAL", LocalDateTime.class)
                .getSingleResult();
        int count = 0;
        for (Sht0ye y : list) {
            if (targets.contains(new RowKey(y.getFundCd(), y.getTrCoCd()))) {
                y.setConfYmd(now);
                count++;
            }
        }
        return count;
    }
}
