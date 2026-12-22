package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.domain.codemanagement.dto.WeeklyDto;
import com.kfp.aams.domain.codemanagement.mapper.WeeklyMapper;
import com.kfp.aams.domain.codemanagement.entity.Weekly;
import com.kfp.aams.domain.codemanagement.entity.WeeklyId;
import com.kfp.aams.domain.codemanagement.entity.History;
import com.kfp.aams.domain.codemanagement.entity.HistoryBlob;
import com.kfp.aams.common.service.DddwService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import com.kfp.aams.security.SecurityPrincipalResolver;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WeeklyService {
    private final WeeklyMapper mapper;
    private final EntityManager em;
    private final DddwService dddwService;

    public LocalDate initialDate() { return mapper.selectInitialDate(); }
    public LocalDate currentDate() { return mapper.selectNow().toLocalDate(); }
    public List<WeeklyDto> list(String corpGr, LocalDate ymd, String userNm) {
        return markEditable(mapper.selectList(corpGr, ymd, userNm), corpGr, ymd, userNm);
    }
    public List<WeeklyDto> search(String corpGr, String keyword, String userNm) {
        return mapper.search(corpGr, keyword, userNm);
    }

    private List<WeeklyDto> markEditable(List<WeeklyDto> rows, String corpGr, LocalDate ymd, String userNm) {
        boolean admin = SecurityPrincipalResolver.isAdmin();
        LocalDate inputDate = admin ? null : mapper.selectInputDate(corpGr);
        for (WeeklyDto row : rows) {
            row.setEditable(userNm.equals(row.getSbNm()) && (admin || (inputDate != null && ymd != null && !ymd.isBefore(inputDate)
                    && (row.getTymd() == null || !row.getTymd().isBefore(inputDate)))));
        }
        return rows;
    }

    @Transactional
    public int save(String corpGr, String userNm, List<WeeklyDto> rows, LocalDate ymd, HttpSession session) {
        if (rows == null || rows.isEmpty()) throw new IllegalArgumentException("저장할 변경사항이 없습니다.");
        boolean admin = SecurityPrincipalResolver.isAdmin();
        LocalDate inputDate = admin ? null : mapper.selectInputDate(corpGr);
        if (!admin && (inputDate == null || ymd == null || ymd.isBefore(inputDate)))
            throw new IllegalArgumentException("조회기준일자가 입력 가능 기간을 벗어났습니다.");
        int count = 0;
        for (WeeklyDto row : rows) {
            String status = row.getRowStatus();
            Weekly entity;
            if ("C".equals(status)) {
                entity = new Weekly();
                entity.setCorpGr(corpGr);
                entity.setSbNm(userNm);
                entity.setCreYmd(mapper.selectNow());
                if (em.find(Weekly.class, new WeeklyId(corpGr, userNm, entity.getCreYmd())) != null)
                    throw new IllegalArgumentException("같은 시각에 등록된 업무가 있습니다. 다시 저장하세요.");
            } else if ("U".equals(status) || "D".equals(status)) {
                if (!corpGr.equals(row.getCorpGr()) || !userNm.equals(row.getSbNm()) || row.getCreYmd() == null)
                    throw new IllegalArgumentException("본인이 작성한 업무만 변경할 수 있습니다.");
                entity = em.find(Weekly.class, new WeeklyId(corpGr, userNm, row.getCreYmd()), LockModeType.PESSIMISTIC_WRITE);
                if (entity == null) throw new IllegalArgumentException("업무가 삭제되었거나 존재하지 않습니다.");
                if (!admin && entity.getTymd() != null && entity.getTymd().isBefore(inputDate))
                    throw new IllegalArgumentException("입력 기준일 이전에 완료된 업무는 변경할 수 없습니다.");
                if ("D".equals(status)) { em.remove(entity); count++; continue; }
            } else {
                throw new IllegalArgumentException("변경 상태가 올바르지 않습니다.");
            }
            if (!admin && row.getTymd() != null && row.getTymd().isBefore(inputDate))
                throw new IllegalArgumentException("완료일자는 " + inputDate + "부터 입력할 수 있습니다.");
            if (row.getYmd() == null || row.getBgroup() == null || row.getBgroup().isBlank())
                throw new IllegalArgumentException("작업일자와 분류를 입력하세요.");
            if (row.getBgroup().length() > 20 || (row.getSubject() != null && row.getSubject().length() > 150))
                throw new IllegalArgumentException("분류 또는 작업내용이 너무 깁니다.");
            if (row.getReport() != null && row.getReport().length() > 1)
                throw new IllegalArgumentException("보고 구분을 확인하세요.");
            entity.setYmd(row.getYmd()); entity.setTymd(row.getTymd());
            entity.setSubject(row.getSubject()); entity.setReport(row.getReport()); entity.setBgroup(row.getBgroup());
            entity.setClobD(row.getClobD()); entity.setClobR(row.getClobR());
            String oldCode = entity.getSebuCd();
            String newCode = row.getSebuCd() == null || row.getSebuCd().isBlank() ? null : row.getSebuCd().trim();
            if (oldCode != null && !oldCode.isBlank() && !Objects.equals(oldCode.trim(), newCode))
                throw new IllegalArgumentException("이력이 생성된 세부코드는 변경할 수 없습니다.");
            if ((oldCode == null || oldCode.isBlank()) && newCode != null) {
                boolean validCode = dddwService.getDddwList("sebu_cd", 1, corpGr, "", null, session).stream()
                        .anyMatch(item -> newCode.equals(item.getCode()));
                if (!validCode) throw new IllegalArgumentException("세부코드가 유효하지 않습니다.");
                String historyKey = UUID.randomUUID().toString().replace("-", "");
                History history = new History();
                history.setBfname(historyKey); history.setYmd(row.getYmd());
                history.setSebuCd(newCode); history.setTitle(row.getSubject());
                HistoryBlob historyBlob = new HistoryBlob();
                historyBlob.setBfname(historyKey); historyBlob.setClobS(row.getClobD());
                em.persist(history); em.persist(historyBlob);
                entity.setSebuCd(newCode);
            }
            if ("C".equals(status)) em.persist(entity);
            em.flush();
            count++;
        }
        return count;
    }
}
