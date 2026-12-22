package com.kfp.aams.domain.dailyadvisory.repository;

import com.kfp.aams.domain.dailyadvisory.entity.Skt0bm;
import com.kfp.aams.domain.dailyadvisory.entity.Skt0bmId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface Skt0bmRepository extends JpaRepository<Skt0bm, Skt0bmId> {

    List<Skt0bm> findByCorpGrAndColIdOrderByYmdDesc(String corpGr, String colId);
}
