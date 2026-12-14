package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.domain.codemanagement.dto.Ja990fEntryDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990fJeokyoDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990fMarketDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990fSaveRequestDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990fTrDto;
import com.kfp.aams.domain.codemanagement.entity.Szx0ga;
import com.kfp.aams.domain.codemanagement.entity.Szx0gaId;
import com.kfp.aams.domain.codemanagement.entity.Szx0gc;
import com.kfp.aams.domain.codemanagement.entity.Szx0gd;
import com.kfp.aams.domain.codemanagement.entity.Szx0gdId;
import com.kfp.aams.domain.codemanagement.entity.Szx0gy;
import com.kfp.aams.domain.codemanagement.mapper.Ja990fMapper;
import com.kfp.aams.domain.codemanagement.repository.Szx0gaRepository;
import com.kfp.aams.domain.codemanagement.repository.Szx0gcRepository;
import com.kfp.aams.domain.codemanagement.repository.Szx0gdRepository;
import com.kfp.aams.domain.codemanagement.repository.Szx0gyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * W_JA990F (거래코드별 분개유형과 시장구분) 서비스
 */
@Service
@RequiredArgsConstructor
public class Ja990fService {

    private final Ja990fMapper ja990fMapper;
    private final Szx0gcRepository szx0gcRepository;
    private final Szx0gyRepository szx0gyRepository;
    private final Szx0gaRepository szx0gaRepository;
    private final Szx0gdRepository szx0gdRepository;

    @Transactional(readOnly = true)
    public List<Ja990fTrDto> getTransactions() {
        return ja990fMapper.selectTransactions();
    }

    @Transactional(readOnly = true)
    public List<Ja990fJeokyoDto> getDescriptions() {
        return ja990fMapper.selectDescriptions();
    }

    @Transactional(readOnly = true)
    public List<Ja990fEntryDto> getEntries(String trCd) {
        if (!StringUtils.hasText(trCd)) {
            return Collections.emptyList();
        }
        return ja990fMapper.selectEntries(trCd.trim());
    }

    @Transactional(readOnly = true)
    public List<Ja990fMarketDto> getMarkets(String trCd) {
        if (!StringUtils.hasText(trCd)) {
            return Collections.emptyList();
        }
        return ja990fMapper.selectMarkets(trCd.trim());
    }

    @Transactional
    public int save(Ja990fSaveRequestDto request) {
        if (request == null) {
            return 0;
        }
        int saved = 0;
        saved += saveTransactions(request.getTransactions());
        saved += saveDescriptions(request.getDescriptions());
        saved += saveEntries(request.getEntries());
        saved += saveMarkets(request.getMarkets());
        return saved;
    }

    private int saveTransactions(List<Ja990fTrDto> rows) {
        if (rows == null || rows.isEmpty()) return 0;
        int count = 0;
        for (Ja990fTrDto dto : rows) {
            String status = resolveStatus(dto.isDeleted(), dto.isNew(), dto.isUpdated(), dto.getRowStatus());
            if (status == null) continue;
            String trCd = trimOrNull(dto.getTrCd());
            String origTrCd = trimOrNull(dto.getOrigTrCd());

            if ("D".equals(status)) {
                String delKey = origTrCd != null ? origTrCd : trCd;
                if (delKey != null) {
                    szx0gaRepository.deleteByTrCd(delKey);
                    szx0gdRepository.deleteByTrCd(delKey);
                    if (szx0gcRepository.existsById(delKey)) {
                        szx0gcRepository.deleteById(delKey);
                    }
                    count++;
                }
                continue;
            }

            if (trCd == null) {
                throw new IllegalArgumentException("거래코드는 필수 입력 항목입니다.");
            }
            if ("U".equals(status) && origTrCd != null && !origTrCd.equals(trCd) && szx0gcRepository.existsById(origTrCd)) {
                szx0gcRepository.deleteById(origTrCd);
            }
            Szx0gc entity = new Szx0gc(trCd, trimOrNull(dto.getTrNm()), trimOrNull(dto.getTrDrGb()));
            szx0gcRepository.save(entity);
            count++;
        }
        return count;
    }

    private int saveDescriptions(List<Ja990fJeokyoDto> rows) {
        if (rows == null || rows.isEmpty()) return 0;
        int count = 0;
        for (Ja990fJeokyoDto dto : rows) {
            String status = resolveStatus(dto.isDeleted(), dto.isNew(), dto.isUpdated(), dto.getRowStatus());
            if (status == null) continue;
            String jeokyoCd = trimOrNull(dto.getJeokyoCd());
            String origJeokyoCd = trimOrNull(dto.getOrigJeokyoCd());

            if ("D".equals(status)) {
                String delKey = origJeokyoCd != null ? origJeokyoCd : jeokyoCd;
                if (delKey != null && szx0gyRepository.existsById(delKey)) {
                    szx0gyRepository.deleteById(delKey);
                    count++;
                }
                continue;
            }

            if (jeokyoCd == null) {
                throw new IllegalArgumentException("적요코드는 필수 입력 항목입니다.");
            }
            if ("U".equals(status) && origJeokyoCd != null && !origJeokyoCd.equals(jeokyoCd) && szx0gyRepository.existsById(origJeokyoCd)) {
                szx0gyRepository.deleteById(origJeokyoCd);
            }
            Szx0gy entity = new Szx0gy(jeokyoCd, trimOrNull(dto.getJeokyoNm()), trimOrNull(dto.getJeokyoGr()));
            szx0gyRepository.save(entity);
            count++;
        }
        return count;
    }

    private int saveEntries(List<Ja990fEntryDto> rows) {
        if (rows == null || rows.isEmpty()) return 0;
        int count = 0;
        for (Ja990fEntryDto dto : rows) {
            String status = resolveStatus(dto.isDeleted(), dto.isNew(), dto.isUpdated(), dto.getRowStatus());
            if (status == null) continue;

            String trCd = trimOrNull(dto.getTrCd());
            String upmuGb = trimOrNull(dto.getUpmuGb());
            String jasanGb = trimOrNull(dto.getJasanGb());
            Long rowNo = dto.getRowNo();

            String origTrCd = trimOrNull(dto.getOrigTrCd());
            String origUpmuGb = trimOrNull(dto.getOrigUpmuGb());
            String origJasanGb = trimOrNull(dto.getOrigJasanGb());
            Long origRowNo = dto.getOrigRowNo();

            if ("D".equals(status)) {
                Szx0gaId delId = new Szx0gaId(
                        origTrCd != null ? origTrCd : trCd,
                        origUpmuGb != null ? origUpmuGb : upmuGb,
                        origJasanGb != null ? origJasanGb : jasanGb,
                        origRowNo != null ? origRowNo : rowNo
                );
                if (delId.getTrCd() != null && delId.getUpmuGb() != null && delId.getJasanGb() != null && delId.getRowNo() != null
                        && szx0gaRepository.existsById(delId)) {
                    szx0gaRepository.deleteById(delId);
                    count++;
                }
                continue;
            }

            if (trCd == null || upmuGb == null || jasanGb == null || rowNo == null) {
                throw new IllegalArgumentException("분개유형의 거래코드, 분개업무분류, 유형, 순번은 필수 입력 항목입니다.");
            }
            if ("U".equals(status) && origTrCd != null && origUpmuGb != null && origJasanGb != null && origRowNo != null) {
                Szx0gaId origId = new Szx0gaId(origTrCd, origUpmuGb, origJasanGb, origRowNo);
                Szx0gaId newId = new Szx0gaId(trCd, upmuGb, jasanGb, rowNo);
                if (!Objects.equals(origId, newId) && szx0gaRepository.existsById(origId)) {
                    szx0gaRepository.deleteById(origId);
                }
            }
            Szx0ga entity = new Szx0ga(
                    trCd, upmuGb, jasanGb, rowNo,
                    trimOrNull(dto.getGwamok()),
                    trimOrNull(dto.getChadaeGb()),
                    trimOrNull(dto.getJeokyoCd())
            );
            szx0gaRepository.save(entity);
            count++;
        }
        return count;
    }

    private int saveMarkets(List<Ja990fMarketDto> rows) {
        if (rows == null || rows.isEmpty()) return 0;
        int count = 0;
        for (Ja990fMarketDto dto : rows) {
            String status = resolveStatus(dto.isDeleted(), dto.isNew(), dto.isUpdated(), dto.getRowStatus());
            if (status == null) continue;

            String trCd = trimOrNull(dto.getTrCd());
            String dancGb = trimOrNull(dto.getDancGb());
            String origTrCd = trimOrNull(dto.getOrigTrCd());
            String origDancGb = trimOrNull(dto.getOrigDancGb());

            if ("D".equals(status)) {
                Szx0gdId delId = new Szx0gdId(
                        origTrCd != null ? origTrCd : trCd,
                        origDancGb != null ? origDancGb : dancGb
                );
                if (delId.getTrCd() != null && delId.getDancGb() != null && szx0gdRepository.existsById(delId)) {
                    szx0gdRepository.deleteById(delId);
                    count++;
                }
                continue;
            }

            if (trCd == null || dancGb == null) {
                throw new IllegalArgumentException("시장구분의 거래코드와 시장구분은 필수 입력 항목입니다.");
            }
            if ("U".equals(status) && origTrCd != null && origDancGb != null) {
                Szx0gdId origId = new Szx0gdId(origTrCd, origDancGb);
                Szx0gdId newId = new Szx0gdId(trCd, dancGb);
                if (!Objects.equals(origId, newId) && szx0gdRepository.existsById(origId)) {
                    szx0gdRepository.deleteById(origId);
                }
            }
            szx0gdRepository.save(new Szx0gd(trCd, dancGb));
            count++;
        }
        return count;
    }

    private String resolveStatus(boolean isDeleted, boolean isNew, boolean isUpdated, String rowStatus) {
        if (isDeleted || "D".equalsIgnoreCase(rowStatus)) return "D";
        if (isNew || "C".equalsIgnoreCase(rowStatus)) return "C";
        if (isUpdated || "U".equalsIgnoreCase(rowStatus)) return "U";
        return null;
    }

    private String trimOrNull(String val) {
        if (val == null) return null;
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
