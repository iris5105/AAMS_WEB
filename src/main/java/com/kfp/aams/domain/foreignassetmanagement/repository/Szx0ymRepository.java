package com.kfp.aams.domain.foreignassetmanagement.repository;

import com.kfp.aams.domain.foreignassetmanagement.entity.Szx0ym;
import com.kfp.aams.domain.foreignassetmanagement.entity.Szx0ymId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface Szx0ymRepository extends JpaRepository<Szx0ym, Szx0ymId> {

    Optional<Szx0ym> findFirstByYmdGbAndYmdId(String ymdGb, String ymdId);
}
