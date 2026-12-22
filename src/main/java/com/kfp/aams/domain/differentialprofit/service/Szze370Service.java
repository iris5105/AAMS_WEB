package com.kfp.aams.domain.differentialprofit.service;

import com.kfp.aams.domain.differentialprofit.dto.Szze370Dto;
import com.kfp.aams.domain.differentialprofit.dto.Szze370SaveRequestDto;
import com.kfp.aams.domain.differentialprofit.mapper.Szze370Mapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * W_SZZE370 분개장 등록 서비스
 */
@Service
@RequiredArgsConstructor
public class Szze370Service {

    private final Szze370Mapper mapper;

    @Transactional(readOnly = true)
    public List<String> getHighlightDates(String corpGr) {
        return mapper.selectHighlightDates(corpGr);
    }

    @Transactional(readOnly = true)
    public Long getNextSeqNo(String corpGr, String trYmd, String workGb, String fundCd, String upmuGb, String trCd) {
        return mapper.selectNextSeqNo(corpGr, trYmd, workGb, fundCd, upmuGb, trCd);
    }

    @Transactional(readOnly = true)
    public List<Szze370Dto> getList(String corpGr, String trYmd, String workGb, String fundCd, String upmuGb, String trCd, Long seqNo) {
        return mapper.selectList(corpGr, trYmd, workGb, fundCd, upmuGb, trCd, seqNo);
    }

    @Transactional
    public void save(Szze370SaveRequestDto req, String corpGr) {
        if (req == null || req.getRows() == null || req.getRows().isEmpty()) {
            return;
        }

        List<Szze370Dto> rows = req.getRows();

        for (Szze370Dto row : rows) {
            com.kfp.aams.common.service.WorkDateService.checkRowDate(req.getTrYmd(), row.getTrYmd());
            if (isDeleted(row)) {
                Integer rowNo = row.getOrigRowNo() != null ? row.getOrigRowNo() : row.getRowNo();
                if (rowNo != null) {
                    mapper.deleteRow(
                            corpGr,
                            nvlStr(row.getTrYmd(), req.getTrYmd()),
                            nvlStr(row.getWorkGb(), req.getWorkGb()),
                            nvlStr(row.getFundCd(), req.getFundCd()),
                            nvlStr(row.getUpmuGb(), req.getUpmuGb()),
                            nvlStr(row.getTrCd(), req.getTrCd()),
                            row.getSeqNo() != null ? row.getSeqNo() : req.getSeqNo(),
                            row.getChasu(),
                            rowNo
                    );
                }
            }
        }

        for (Szze370Dto row : rows) {
            if (isDeleted(row)) continue;
            row.setCorpGr(corpGr);
            if (isBlank(row.getTrYmd())) row.setTrYmd(req.getTrYmd());
            if (isBlank(row.getWorkGb())) row.setWorkGb(req.getWorkGb());
            if (isBlank(row.getFundCd())) row.setFundCd(req.getFundCd());
            if (isBlank(row.getUpmuGb())) row.setUpmuGb(req.getUpmuGb());
            if (isBlank(row.getTrCd())) row.setTrCd(req.getTrCd());
            if (row.getSeqNo() == null) row.setSeqNo(req.getSeqNo());

            if (isNew(row)) {
                mapper.insertRow(row);
            } else if (isUpdated(row)) {
                if (row.getOrigRowNo() == null) row.setOrigRowNo(row.getRowNo());
                mapper.updateRow(row);
            }
        }
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public int importLedger(String corpGr, Map<String, Object> payload) {
        String trYmd = String.valueOf(payload.getOrDefault("trYmd", ""));
        String workGb = String.valueOf(payload.getOrDefault("workGb", ""));
        String upmuGb = String.valueOf(payload.getOrDefault("upmuGb", ""));
        List<Map<String, Object>> sheets = (List<Map<String, Object>>) payload.get("sheets");
        if (sheets == null || sheets.isEmpty()) return 0;

        int importedCount = 0;
        for (Map<String, Object> sheet : sheets) {
            String fundCd = String.valueOf(sheet.getOrDefault("fundCd", "")).trim();
            if (fundCd.isEmpty()) continue;

            String prevYmd = mapper.selectPrevSkm0agYmd(corpGr, trYmd, workGb, fundCd);
            if (prevYmd != null && !prevYmd.isBlank()) {
                mapper.copyPrevSkm0ag(corpGr, trYmd, prevYmd, workGb, fundCd);
            }

            List<Map<String, Object>> items = (List<Map<String, Object>>) sheet.get("rows");
            if (items == null) continue;

            int rowNo = 0;
            for (Map<String, Object> item : items) {
                String samuGwamok = String.valueOf(item.getOrDefault("samuGwamok", "")).trim();
                BigDecimal dr = toDecimal(item.get("dr"));
                BigDecimal cr = toDecimal(item.get("cr"));
                if (dr.compareTo(BigDecimal.ZERO) == 0 && cr.compareTo(BigDecimal.ZERO) == 0) continue;

                String chadaeGb = dr.compareTo(BigDecimal.ZERO) == 0 ? "C" : "D";
                BigDecimal aek = dr.compareTo(BigDecimal.ZERO) == 0 ? cr : dr;

                List<Map<String, Object>> mappings = mapper.selectSamuGwamokMap(samuGwamok);
                if (mappings == null || mappings.isEmpty()) continue;

                for (Map<String, Object> map : mappings) {
                    rowNo++;
                    String gwamok = String.valueOf(map.get("gwamok"));
                    String gwamokGb = String.valueOf(map.get("gwamokGb"));
                    BigDecimal signMult = toDecimal(map.get("signMult"));
                    if (signMult.compareTo(BigDecimal.ZERO) == 0) signMult = BigDecimal.ONE;
                    BigDecimal delta = aek.multiply(signMult);

                    if ("9".equals(gwamokGb)) {
                        int updated = mapper.updateSkm0agDrAek(corpGr, fundCd, trYmd, workGb, gwamok, delta);
                        if (updated == 0) {
                            mapper.insertSkm0agDefault(corpGr, trYmd, workGb, fundCd, gwamok, delta);
                        }
                    } else {
                        mapper.insertSkt0buImport(corpGr, trYmd, workGb, fundCd, upmuGb, rowNo, chadaeGb, gwamok, delta);
                    }
                    importedCount++;
                }
            }
        }
        return importedCount;
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public int importMoFund(String corpGr, Map<String, Object> payload) {
        String trYmd = String.valueOf(payload.getOrDefault("trYmd", ""));
        List<Map<String, Object>> rows = (List<Map<String, Object>>) payload.get("rows");
        if (rows == null || rows.isEmpty()) return 0;

        int count = 0;
        for (Map<String, Object> r : rows) {
            String fundCd = String.valueOf(r.getOrDefault("fundCd", "")).trim();
            String moFundCd = String.valueOf(r.getOrDefault("moFundCd", "")).trim();
            if (fundCd.isEmpty() || moFundCd.isEmpty()) continue;

            mapper.insertSjm0sm(
                    corpGr,
                    trYmd,
                    fundCd,
                    moFundCd,
                    toDecimal(r.get("bfilJwa")),
                    toDecimal(r.get("bfilAek")),
                    toDecimal(r.get("sonik")),
                    toDecimal(r.get("gbfilAek")),
                    toDecimal(r.get("gsonik"))
            );
            count++;
        }
        return count;
    }

    private BigDecimal toDecimal(Object val) {
        if (val == null) return BigDecimal.ZERO;
        String s = String.valueOf(val).replace(",", "").trim();
        if (s.isEmpty()) return BigDecimal.ZERO;
        try {
            return new BigDecimal(s);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private boolean isDeleted(Szze370Dto row) {
        return Boolean.TRUE.equals(row.getIsDeleted()) || "D".equalsIgnoreCase(row.getRowStatus());
    }

    private boolean isNew(Szze370Dto row) {
        return Boolean.TRUE.equals(row.getIsNew()) || "C".equalsIgnoreCase(row.getRowStatus());
    }

    private boolean isUpdated(Szze370Dto row) {
        return Boolean.TRUE.equals(row.getIsUpdated()) || "U".equalsIgnoreCase(row.getRowStatus());
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private String nvlStr(String primary, String fallback) {
        return !isBlank(primary) ? primary : fallback;
    }
}
