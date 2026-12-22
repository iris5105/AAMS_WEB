package com.kfp.aams.domain.dailyadvisory.repository;

import com.kfp.aams.domain.dailyadvisory.entity.Sjm0jj;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface Sjm0jjRepository extends JpaRepository<Sjm0jj, String> {

    List<Sjm0jj> findByBalhCoAndDancGbInOrderByJmCdDesc(String balhCo, Collection<String> dancGbs);

    Optional<Sjm0jj> findFirstByKoscomCd(String koscomCd);

    Optional<Sjm0jj> findFirstByJjNm(String jjNm);

    Optional<Sjm0jj> findFirstByKoscomCdAndDancGbIn(String koscomCd, Collection<String> dancGbs);

    Optional<Sjm0jj> findFirstByJjNmAndDancGbIn(String jjNm, Collection<String> dancGbs);
}
