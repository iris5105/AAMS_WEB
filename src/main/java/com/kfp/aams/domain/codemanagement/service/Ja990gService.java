package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.domain.codemanagement.dto.Ja990gRowDto;
import com.kfp.aams.domain.codemanagement.entity.Szx1pt;
import com.kfp.aams.domain.codemanagement.entity.Szx1ptId;
import com.kfp.aams.domain.codemanagement.mapper.Ja990gMapper;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class Ja990gService {
    private final Ja990gMapper mapper;
    private final EntityManager em;

    @Transactional(readOnly = true)
    public List<Ja990gRowDto> master(boolean program) {
        return program ? mapper.selectPrograms() : mapper.selectTransactions();
    }

    @Transactional(readOnly = true)
    public List<Ja990gRowDto> detail(boolean program, String key) {
        if (key == null || key.isBlank()) throw new IllegalArgumentException("조회할 코드를 선택하세요.");
        return program ? mapper.selectByProgram(key.trim()) : mapper.selectByTransaction(key.trim());
    }

    @Transactional
    public void save(List<Ja990gRowDto> rows) {
        if (rows == null || rows.isEmpty()) throw new IllegalArgumentException("저장할 변경사항이 없습니다.");
        for (Ja990gRowDto row : rows) {
            String status = row.getRowStatus();
            if (!"C".equals(status) && !"U".equals(status) && !"D".equals(status)) {
                throw new IllegalArgumentException("변경 상태가 올바르지 않습니다.");
            }
            if (!"C".equals(status)) {
                Szx1pt old = em.find(Szx1pt.class, key(row.getOrigObjId(), row.getOrigTrCd()));
                if (old == null) throw new IllegalArgumentException("기존 연결이 변경되었거나 삭제되었습니다. 다시 조회하세요.");
                em.remove(old);
            }
        }
        em.flush();
        for (Ja990gRowDto row : rows) {
            if (!"D".equals(row.getRowStatus())) {
                Szx1ptId id = key(row.getObjId(), row.getTrCd());
                if (em.find(Szx1pt.class, id) != null) throw new IllegalArgumentException("이미 등록된 프로그램과 거래코드입니다.");
                em.persist(new Szx1pt(id.getObjId(), id.getTrCd()));
                em.flush();
            }
        }
    }

    private Szx1ptId key(String objId, String trCd) {
        if (objId == null || objId.isBlank() || objId.trim().length() > 40
                || trCd == null || trCd.isBlank() || trCd.trim().length() > 3) {
            throw new IllegalArgumentException("Object와 거래코드를 확인하세요.");
        }
        return new Szx1ptId(objId.trim(), trCd.trim().toUpperCase(Locale.ROOT));
    }
}
