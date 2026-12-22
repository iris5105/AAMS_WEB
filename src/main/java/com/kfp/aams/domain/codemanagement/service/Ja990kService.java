package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.codemanagement.dto.Ja990kDto;
import com.kfp.aams.domain.codemanagement.entity.Ssx0kj;
import com.kfp.aams.domain.codemanagement.entity.Ssx0kjId;
import com.kfp.aams.domain.codemanagement.mapper.Ja990kMapper;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * W_JA990K (선물/옵션 종목등록) 서비스
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class Ja990kService {

    private final Ja990kMapper ja990kMapper;
    private final WorkDateService workDateService;
    private final EntityManager em;

    @Transactional(readOnly = true)
    public String getWorkDate(String corpGr) {
        return workDateService.getWorkDateOrDefault(corpGr);
    }

    @Transactional(readOnly = true)
    public List<Ja990kDto> getList(String corpGr) {
        if (corpGr == null || corpGr.isBlank()) {
            return Collections.emptyList();
        }
        LocalDate workDate = LocalDate.parse(getWorkDate(corpGr.trim()));
        return ja990kMapper.selectList(corpGr.trim(), workDate);
    }

    /**
     * PB dw_list::itemchanged 로직 이식 (종목구분/기초자산/최종결제일/행사가격 변경 시 메타 계산)
     */
    @Transactional(readOnly = true)
    public Map<String, Object> resolveMeta(String corpGr, String changedField, String sjGb, String jasan,
                                           LocalDate lsyYmd, BigDecimal hangsaGa, BigDecimal currentUnitAek,
                                           String currentKoscomCd) {
        Map<String, Object> result = new HashMap<>();
        if (corpGr == null || corpGr.isBlank()) {
            return result;
        }
        LocalDate workDate = LocalDate.parse(getWorkDate(corpGr.trim()));
        String gb = sjGb != null ? sjGb.trim() : "";
        String asset = jasan != null ? jasan.trim() : "";

        BigDecimal unitAek = currentUnitAek;
        BigDecimal resolvedHangsaGa = hangsaGa;
        String koscomCd = currentKoscomCd;
        LocalDate resolvedLsyYmd = lsyYmd;

        // 1. 종목구분/기초자산에 따른 단위승수/행사가격/단축코드 계산
        if ("sjGb".equals(changedField) || "jasan".equals(changedField)) {
            if ("0".equals(gb)) {
                resolvedHangsaGa = null;
                unitAek = null;
                if ("sjGb".equals(changedField)) {
                    resolvedLsyYmd = null;
                } else {
                    koscomCd = null;
                }
            } else if ("1".equals(gb)) {
                resolvedHangsaGa = null;
                unitAek = BigDecimal.valueOf(250000L);
                if ("jasan".equals(changedField)) koscomCd = null;
            } else if ("2".equals(gb) || "3".equals(gb)) {
                unitAek = BigDecimal.valueOf(250000L);
                if ("jasan".equals(changedField)) koscomCd = null;
            }

            if ("XX".equalsIgnoreCase(asset)) {
                resolvedHangsaGa = null;
                unitAek = BigDecimal.valueOf(1000000L);
                koscomCd = null;
            } else if ("X1".equalsIgnoreCase(asset)) {
                resolvedHangsaGa = null;
                unitAek = BigDecimal.valueOf(2000000L);
                koscomCd = null;
            } else if ("KQ".equalsIgnoreCase(asset)) {
                resolvedHangsaGa = null;
                unitAek = BigDecimal.valueOf(200000L);
                koscomCd = null;
            } else if ("75".equals(asset) || "76".equals(asset)) {
                resolvedHangsaGa = null;
                unitAek = BigDecimal.valueOf(10000L);
                koscomCd = null;
            } else if (!asset.isEmpty() && !(asset.compareTo("01") >= 0 && asset.compareTo("09") <= 0 && asset.length() == 2)) {
                String foundKoscom = ja990kMapper.selectIndividualKoscomCd(asset);
                if (foundKoscom != null && !foundKoscom.isBlank()) {
                    BigDecimal preclose = ja990kMapper.selectPreclose(workDate, foundKoscom.trim());
                    if (preclose != null) {
                        unitAek = BigDecimal.TEN;
                        koscomCd = foundKoscom.trim();
                    } else {
                        koscomCd = null;
                    }
                } else {
                    koscomCd = null;
                }
            }
        }

        // 2. 최종결제일 검증
        if ("lsyYmd".equals(changedField) && resolvedLsyYmd != null) {
            if (resolvedLsyYmd.isBefore(workDate)) {
                result.put("error", "작업일전의 최종결제일은 입력할 수 없습니다.");
                return result;
            }
            if ("1".equals(gb) && !"75".equals(asset) && !"76".equals(asset)) {
                int m = resolvedLsyYmd.getMonthValue();
                if (m != 3 && m != 6 && m != 9 && m != 12) {
                    result.put("error", "선물 최종결제월은 3,6,9,12월만 가능합니다.");
                    return result;
                }
            }
            if ("75".equals(asset) || "76".equals(asset) || "XX".equalsIgnoreCase(asset) || "X1".equalsIgnoreCase(asset)) {
                LocalDate wed3 = resolvedLsyYmd.with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.WEDNESDAY));
                if (!resolvedLsyYmd.equals(wed3)) {
                    result.put("warning", "셋째주 수요일이 아닙니다. (" + wed3 + ")");
                }
            } else if (koscomCd != null && !koscomCd.isBlank()) {
                LocalDate thu2 = resolvedLsyYmd.with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.THURSDAY));
                if (!resolvedLsyYmd.equals(thu2)) {
                    result.put("warning", "둘째주 목요일이 아닙니다. (" + thu2 + ")");
                }
            }
        }

        result.put("unitAek", unitAek);
        result.put("hangsaGa", resolvedHangsaGa);
        result.put("koscomCd", koscomCd);
        result.put("lsyYmd", resolvedLsyYmd != null ? resolvedLsyYmd.toString() : null);
        result.put("xxJasan", !asset.isEmpty() ? ja990kMapper.selectSzx0grName("A6", asset) : "");

        // 3. 종목코드(sjCd) & 종목명(sjNm) 자동 생성
        if (!gb.isEmpty() && !asset.isEmpty()) {
            String base = "KR4" + gb + asset;
            String seq = "000";
            if ("0".equals(gb)) {
                base += "00000";
            } else {
                if (resolvedLsyYmd == null) {
                    return result;
                }
                String yyyy = String.valueOf(resolvedLsyYmd.getYear());
                String sY = ja990kMapper.selectYearDaeCd(yyyy);
                if (sY == null || sY.isBlank()) {
                    sY = yyyy.substring(yyyy.length() - 1);
                }
                int mm = resolvedLsyYmd.getMonthValue();
                String sM = (mm == 10) ? "A" : (mm == 11) ? "B" : (mm == 12) ? "C" : String.valueOf(mm);

                if ("1".equals(gb)) {
                    base += sY + sM + "000";
                } else {
                    int strikeInt = resolvedHangsaGa != null ? resolvedHangsaGa.intValue() : 0;
                    String s = String.valueOf(strikeInt);
                    seq = s.length() >= 3 ? s.substring(s.length() - 3) : String.format("%03d", strikeInt);
                    base += sY + sM + seq;
                }
            }

            String checkedCd = null;
            try {
                checkedCd = ja990kMapper.selectJmCheck(base);
            } catch (Exception ignored) {}
            String sjCd = (checkedCd != null && !checkedCd.isBlank()) ? checkedCd.trim() : base;
            result.put("sjCd", sjCd);
            result.put("seq", seq);

            if (base.length() >= 11) {
                String nm1 = ja990kMapper.selectSzx0grName("A6", asset);
                String nm2 = ja990kMapper.selectSzx0grName("A7", gb);
                String yymm = resolvedLsyYmd != null ? resolvedLsyYmd.format(DateTimeFormatter.ofPattern("yyMM")) : "";
                String sjNm = (nm1 != null ? nm1 : "") + (nm2 != null ? nm2 : "");
                if (!"0".equals(gb)) {
                    sjNm += yymm;
                }
                if ("2".equals(gb) || "3".equals(gb)) {
                    String gaStr = resolvedHangsaGa != null
                            ? String.format("%.2f", resolvedHangsaGa.doubleValue())
                            : "0.00";
                    sjNm += "(" + gaStr + ")";
                }
                result.put("sjNm", sjNm);
            }
        }

        return result;
    }

    /**
     * 일괄 저장 (SSX0KJ C/U/D)
     */
    @Transactional
    public void save(String corpGr, List<Ja990kDto> list) {
        if (corpGr == null || corpGr.isBlank()) {
            throw new IllegalArgumentException("회사그룹 정보가 누락되었습니다.");
        }
        if (list == null || list.isEmpty()) {
            return;
        }
        String cg = corpGr.trim();

        // 삭제 먼저 처리
        for (Ja990kDto dto : list) {
            if (Boolean.TRUE.equals(dto.getIsDeleted()) || "D".equalsIgnoreCase(dto.getRowStatus())) {
                if (dto.getSjCd() == null || dto.getSjCd().isBlank()) continue;
                Ssx0kj target = em.find(Ssx0kj.class, new Ssx0kjId(cg, dto.getSjCd().trim()));
                if (target != null) {
                    em.remove(target);
                }
            }
        }
        em.flush();

        // 등록/수정 처리
        for (int i = 0; i < list.size(); i++) {
            Ja990kDto dto = list.get(i);
            if (Boolean.TRUE.equals(dto.getIsDeleted()) || "D".equalsIgnoreCase(dto.getRowStatus())) {
                continue;
            }
            validateRow(dto, i + 1);

            String sjCd = dto.getSjCd().trim();
            Ssx0kjId id = new Ssx0kjId(cg, sjCd);
            boolean isCreate = Boolean.TRUE.equals(dto.getIsNew()) || "C".equalsIgnoreCase(dto.getRowStatus());
            boolean isUpdate = Boolean.TRUE.equals(dto.getIsUpdated()) || "U".equalsIgnoreCase(dto.getRowStatus());

            if (isCreate) {
                Ssx0kj existing = em.find(Ssx0kj.class, id);
                if (existing != null) {
                    applyFields(existing, dto);
                } else {
                    Ssx0kj created = Ssx0kj.builder().corpGr(cg).sjCd(sjCd).build();
                    applyFields(created, dto);
                    em.persist(created);
                }
            } else if (isUpdate) {
                Ssx0kj entity = em.find(Ssx0kj.class, id);
                if (entity != null) {
                    applyFields(entity, dto);
                }
            }
        }
    }

    private void validateRow(Ja990kDto dto, int rowNo) {
        if (dto.getSjCd() == null || dto.getSjCd().isBlank()) {
            throw new IllegalArgumentException(rowNo + " 행에서 선물종목코드가 누락되었습니다.");
        }
        if (dto.getSjNm() == null || dto.getSjNm().isBlank()) {
            throw new IllegalArgumentException(rowNo + " 행에서 선물종목명 오류");
        }
        if (dto.getSjGb() == null || dto.getSjGb().isBlank()) {
            throw new IllegalArgumentException(rowNo + " 행에서 선물종목구분 오류");
        }
        String gb = dto.getSjGb().trim();
        if (!"0".equals(gb)) {
            if (dto.getLsyYmd() == null) {
                throw new IllegalArgumentException(rowNo + " 행에서 최종결제일 오류");
            }
            if (!"1".equals(gb) && (dto.getHangsaGa() == null || dto.getHangsaGa().compareTo(BigDecimal.ZERO) == 0)) {
                throw new IllegalArgumentException(rowNo + " 행에서 행사가격 오류");
            }
            if (dto.getUnitAek() == null || dto.getUnitAek().compareTo(BigDecimal.ZERO) == 0) {
                throw new IllegalArgumentException(rowNo + " 행에서 단위승수 오류");
            }
        }
    }

    private void applyFields(Ssx0kj target, Ja990kDto dto) {
        target.setSjNm(dto.getSjNm());
        target.setLsyYmd(dto.getLsyYmd());
        target.setUnitAek(dto.getUnitAek());
        target.setSjGb(dto.getSjGb());
        target.setHangsaGa(dto.getHangsaGa());
        target.setJasan(dto.getJasan());
        target.setKsdSjCd(dto.getKsdSjCd());
        target.setKoscomCd(dto.getKoscomCd());
        target.setGyulGigan(dto.getGyulGigan());
    }
}
