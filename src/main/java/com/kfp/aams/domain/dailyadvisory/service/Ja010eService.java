package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.domain.dailyadvisory.dto.Ja010eDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010eImportFundDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010eImportSecurityDto;
import com.kfp.aams.domain.dailyadvisory.mapper.Ja010eMapper;
import com.kfp.aams.domain.dailyadvisory.repository.Sjm0jjRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Collections;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Service for w_ja010e (주식체결LOAD(입고))
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class Ja010eService {

    private final com.kfp.aams.common.service.WorkDateService workDates;
    private final Ja010eMapper ja010eMapper;
    private final com.kfp.aams.domain.dailyadvisory.mapper.querydsl.Ja010eQueryDslRepository ja010eQueryDslRepository;
    private final Sjm0jjRepository sjm0jjRepository;

    /**
     * Retrieve Stock Trading Load List (d_ja010e1.srd)
     */
    public List<Ja010eDto> getList(String corpGr, java.time.LocalDate trYmd, String trCoCd) {
        if (corpGr == null || corpGr.isBlank() || trYmd == null) {
            return Collections.emptyList();
        }
        String coCd = (trCoCd != null && !trCoCd.isBlank() && !"%".equals(trCoCd.trim())) ? trCoCd.trim() : null;
        return ja010eMapper.selectJa010eList(corpGr.trim(), trYmd, coCd);
    }

    /**
     * Retrieve Available Dates for Calendar Highlighting (w_ja010e.srw / dw_c::ue_getdate / SJT1JG)
     */
    public List<String> getDates(String corpGr, String trCoCd) {
        if (corpGr == null || corpGr.isBlank()) {
            return Collections.emptyList();
        }
        String coCd = (trCoCd != null && !trCoCd.isBlank() && !"%".equals(trCoCd.trim())) ? trCoCd.trim() : null;
        return ja010eMapper.selectJa010eDates(corpGr.trim(), coCd);
    }

    @Transactional
    public void saveJa010e(com.kfp.aams.domain.dailyadvisory.dto.Ja010eSaveRequestDto req) {
        if (req == null || req.getCorpGr() == null || req.getCorpGr().isBlank()) {
            throw new IllegalArgumentException("회사그룹 정보가 누락되었습니다.");
        }
        String corpGr = req.getCorpGr().trim();
        java.time.LocalDate ymd = req.getYmd();

        // 1. 삭제 대기열(deletedList) 선행 삭제
        if (req.getDeletedList() != null) {
            for (Ja010eDto del : req.getDeletedList()) {
                if (del.getCorpGr() == null || del.getCorpGr().isBlank()) {
                    del.setCorpGr(corpGr);
                }
                if (del.getTrYmd() == null) {
                    del.setTrYmd(ymd);
                }
                ja010eQueryDslRepository.deleteSjt1jg(del);
            }
        }

        // 2. 추가 및 수정 항목 반영
        if (req.getItemList() != null) {
            for (Ja010eDto dto : req.getItemList()) {
                dto.setCorpGr(corpGr);
                if (dto.getTrYmd() == null) {
                    dto.setTrYmd(ymd);
                }
                if (dto.isNew()) {
                    if (dto.getOfferNo() == null || dto.getOfferNo() == 0L) {
                        Long nextNo = ja010eQueryDslRepository.getNextOfferNo(corpGr, dto.getTrYmd());
                        dto.setOfferNo(nextNo);
                    }
                    ja010eQueryDslRepository.insertSjt1jg(dto);
                } else if (dto.isUpdated()) {
                    ja010eQueryDslRepository.updateSjt1jg(dto);
                }
            }
        }
    }

    /** PowerBuilder w_ja010e::cb_del clicked. */
    @Transactional
    public int deleteLoadedRows(String corpGr, java.time.LocalDate trYmd, String trCoCd) {
        if (corpGr == null || corpGr.isBlank() || trYmd == null || trCoCd == null || trCoCd.isBlank()) {
            throw new IllegalArgumentException("회사그룹, 매매일자 및 매매증권사를 확인해주세요.");
        }
        if ("%".equals(trCoCd.trim()) || !trYmd.toString().equals(workDates.getWorkDate(corpGr.trim())))
            throw new IllegalArgumentException("작업일자와 개별 매매증권사를 선택하세요.");
        return ja010eQueryDslRepository.deleteLoadedSjt1jg(corpGr.trim(), trYmd, trCoCd.trim());
    }

    /**
     * Web equivalent of w_import_sjt1jg::btn_load.
     * The response-window step only normalizes and validates rows. Persistence
     * remains in {@link #commitBrokerTrades(String, LocalDate, String, List)},
     * matching the parent w_ja010e::wf_load close-return lifecycle.
     */
    public Map<String, Object> previewBrokerTrades(String corpGr, LocalDate trYmd, String trCoCd,
                                                    List<MultipartFile> files) throws Exception {
        validateImportRequest(corpGr, trYmd, trCoCd, files);

        String normalizedCorpGr = corpGr.trim();
        String normalizedTrCoCd = trCoCd.trim();
        List<String> errors = new ArrayList<>();
        List<Ja010eDto> itemList = new ArrayList<>();
        int sourceCount = 0;

        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                continue;
            }
            List<List<String>> rows = readRows(file);
            boolean opening = "2203".equals(normalizedCorpGr) && trYmd.equals(LocalDate.of(2022,12,26));
            List<RawTrade> trades = opening ? openingBalances(normalizedTrCoCd, rows)
                    : parseBrokerRows(normalizedCorpGr, normalizedTrCoCd, file.getOriginalFilename(), rows);
            for (RawTrade rawTrade : trades) {
                sourceCount++;
                String normalizedAccount = normalizeAccount(rawTrade.acctNo());
                Ja010eImportFundDto fund = !opening && "2203".equals(normalizedCorpGr) && "00002".equals(normalizedTrCoCd)
                        ? ja010eMapper.selectImportFundByAccountSuffix(normalizedCorpGr, normalizedAccount)
                        : ja010eMapper.selectActiveImportFund(normalizedCorpGr, normalizedTrCoCd, normalizedAccount);
                if (fund == null) {
                    errors.add(errorMessage(file, rawTrade.rowNumber(), "활성 계좌를 찾을 수 없습니다", rawTrade.acctNo()));
                    continue;
                }

                var securityOpt = (rawTrade.jjNm() != null && !rawTrade.jjNm().isBlank())
                        ? sjm0jjRepository.findFirstByJjNmAndDancGbIn(rawTrade.jjNm().trim(), List.of("A", "C", "D", "X"))
                        : sjm0jjRepository.findFirstByKoscomCdAndDancGbIn(normalizeKoscomCode(rawTrade.koscomCd()), List.of("A", "C", "D", "X"));
                Ja010eImportSecurityDto security = securityOpt.map(s -> {
                    Ja010eImportSecurityDto dtoItem = new Ja010eImportSecurityDto();
                    dtoItem.setJmCd(s.getJmCd());
                    dtoItem.setJjNm(s.getJjNm());
                    dtoItem.setKoscomCd(s.getKoscomCd());
                    dtoItem.setDancGb(s.getDancGb());
                    return dtoItem;
                }).orElse(null);
                if (security == null) {
                    String reference = rawTrade.jjNm() != null && !rawTrade.jjNm().isBlank()
                            ? rawTrade.jjNm() : rawTrade.koscomCd();
                    errors.add(errorMessage(file, rawTrade.rowNumber(), "등록 종목을 찾을 수 없습니다", reference));
                    continue;
                }

                Ja010eDto dto = Ja010eDto.builder()
                        .corpGr(normalizedCorpGr)
                        .trYmd(trYmd)
                        .trCd(rawTrade.trCd())
                        .trCoCd(normalizedTrCoCd)
                        .offerNo(rawTrade.offerNo())
                        .encAcctNo(fund.getEncAcctNo())
                        .acctNo(fund.getAcctNo() == null || fund.getAcctNo().isBlank()
                                ? rawTrade.acctNo() : fund.getAcctNo())
                        .fundCd(fund.getFundCd())
                        .fundNm(fund.getFundNm())
                        .jmCd(security.getJmCd())
                        .jjNm(security.getJjNm())
                        .koscomCd(security.getKoscomCd())
                        .dancGb(security.getDancGb())
                        .trJusu(rawTrade.quantity())
                        .trAek(rawTrade.amount())
                        .susu(rawTrade.fee())
                        .tax(rawTrade.tax())
                        .build();
                itemList.add(dto);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("sourceCount", sourceCount);
        result.put("previewCount", itemList.size());
        result.put("errorCount", errors.size());
        result.put("errors", errors);
        result.put("itemList", itemList);
        result.put("message", String.format("체결자료 %d건 중 %d건을 검증했습니다.", sourceCount, itemList.size()));
        return result;
    }

    /** Parent w_ja010e::wf_load: returned rows are de-duplicated and saved on close. */
    @Transactional
    public Map<String, Object> commitBrokerTrades(String corpGr, LocalDate trYmd, String trCoCd,
                                                   List<Ja010eDto> itemList) {
        if (corpGr == null || corpGr.isBlank() || trYmd == null || trCoCd == null || trCoCd.isBlank()) {
            throw new IllegalArgumentException("회사그룹, 매매일자 및 매매증권사를 확인해 주세요.");
        }
        List<String> brokers = switch (corpGr.trim()) {
            case "2201", "2202" -> List.of("00010","00020","00030","00056");
            case "2203" -> List.of("00002","00010","00021","00030");
            default -> List.of();
        };
        if (!brokers.contains(trCoCd.trim())) throw new IllegalArgumentException("체결등록 미지원 증권사입니다.");
        int savedCount = 0;
        int duplicateCount = 0;
        if (itemList != null) {
            for (Ja010eDto dto : itemList) {
                if (dto == null || dto.getTrCd() == null || dto.getFundCd() == null || dto.getJmCd() == null
                        || dto.getOfferNo() == null) {
                    continue;
                }
                if (!trCoCd.equals(dto.getTrCoCd()) || (dto.getTrYmd() != null && !trYmd.equals(dto.getTrYmd()))
                        || (dto.getCorpGr() != null && !corpGr.equals(dto.getCorpGr())))
                    throw new IllegalArgumentException("체결자료의 회사, 일자 또는 증권사가 다릅니다.");
                dto.setCorpGr(corpGr.trim());
                dto.setTrYmd(trYmd);
                dto.setTrCoCd(trCoCd.trim());
                if (ja010eMapper.insertImportedTrade(dto) == 1) savedCount++;
                else duplicateCount++;
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("savedCount", savedCount);
        result.put("duplicateCount", duplicateCount);
        result.put("message", String.format("체결자료 %d건을 등록했습니다.", savedCount));
        return result;
    }

    // 통합 문서1.xlsm Module2의 F1부터 시작하는 증권사별 열 번호
    record Layout(int side, int order, int code, int name, int quantity, int price, int account, int holder) {}
    record Group(String side, String code, String name, String account, String holder) {}

    List<RawTrade> aggregate(String broker, List<List<String>> rows) {
        Layout l = switch (broker) {
            case "00010" -> new Layout(3,1,5,6,9,10,13,14);
            case "00020" -> new Layout(7,2,0,6,12,13,4,5);
            case "00030" -> new Layout(6,5,1,2,9,11,3,4);
            default -> throw new IllegalArgumentException("NEW체결 미지원 증권사입니다.");
        };
        Map<Group,RawTrade> groups = new java.util.LinkedHashMap<>();
        for (int i = 0; i < rows.size(); i++) {
            String side = cell(rows,i,l.side()-1);
            if (!side.contains("매수") && !side.contains("매도")) continue;
            BigDecimal quantity = number(cell(rows,i,l.quantity()-1));
            if (quantity.signum() == 0) continue;
            String code = cell(rows,i,l.code()-1);
            String name = cell(rows,i,l.name()-1);
            String account = cell(rows,i,l.account()-1);
            Group key = new Group(tradeCode(side),code,name,account,cell(rows,i,l.holder()-1));
            BigDecimal order = number(cell(rows,i,l.order()-1));
            BigDecimal amount = quantity.multiply(number(cell(rows,i,l.price()-1)));
            if (account.isBlank() || (l.code()==0 ? name : code).isBlank() || order.signum() <= 0 || amount.signum() <= 0)
                throw new IllegalArgumentException((i+1) + "행 주문번호, 계좌, 종목 및 체결금액을 확인하세요.");
            RawTrade prev = groups.get(key);
            long min = order.longValueExact();
            if (prev != null) {
                quantity = quantity.add(prev.quantity());
                amount = amount.add(prev.amount());
                min = Math.min(prev.offerNo(), min);
            }
            groups.put(key, new RawTrade(i+1,account,l.code()==0 ? name : null,leftPadCode(code),
                    key.side(),min,quantity,amount,BigDecimal.ZERO,BigDecimal.ZERO));
        }
        return new ArrayList<>(groups.values());
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String,Object> newTrades(String corp, LocalDate date, String broker, List<MultipartFile> files) throws Exception {
        validateImportRequest(corp,date,broker,files);
        LocalDate settlement = ja010eMapper.settlement(date);
        if (settlement == null) throw new IllegalArgumentException("결제일을 확인하세요.");
        int saved = 0, duplicates = 0;
        List<String> errors = new ArrayList<>();
        for (var file : files) {
            if (file == null || file.isEmpty()) continue;
            for (var raw : aggregate(broker, readRows(file))) {
                String account = normalizeAccount(raw.acctNo());
                var fund = ja010eMapper.selectActiveImportFund(corp,broker,account);
                if (fund == null) fund = ja010eMapper.selectActiveImportFund(corp,broker,"0" + account);
                var types = List.of("A","C","D");
                var stock = (raw.jjNm() == null
                        ? sjm0jjRepository.findFirstByKoscomCdAndDancGbIn(raw.koscomCd(),types)
                        : sjm0jjRepository.findFirstByJjNmAndDancGbIn(raw.jjNm(),types)).orElse(null);
                if (stock == null || fund == null) {
                    errors.add(file.getOriginalFilename() + " " + raw.rowNumber() + "행 " + (stock == null ? "종목" : "계좌") + " 확인");
                    continue;
                }
                Ja010eDto dto = Ja010eDto.builder().corpGr(corp).trYmd(date)
                        .trCoCd(broker).trCd(raw.trCd()).fundCd(fund.getFundCd()).encAcctNo(fund.getEncAcctNo())
                        .jmCd(stock.getJmCd()).koscomCd(raw.koscomCd()).dancGb(stock.getDancGb())
                        .offerNo(raw.offerNo()).trJusu(raw.quantity()).trAek(raw.amount()).sudoYmd(settlement).build();
                if (ja010eMapper.insertImportedTrade(dto) == 1) saved++;
                else duplicates++;
            }
        }
        if (saved == 0 && duplicates == 0 && errors.isEmpty())
            throw new IllegalArgumentException("선택한 증권사 양식에 맞는 체결자료가 없습니다.");
        return Map.of("success",true,"savedCount",saved,"duplicateCount",duplicates,"errors",errors);
    }

    // cb_2402: 각 시트의 펀드로 증권사를 결정하고 저장 전 입고 행만 반환한다.
    public List<Ja010eDto> balances(String corp, LocalDate date, MultipartFile file) throws Exception {
        if (!"2402".equals(corp)) throw new IllegalArgumentException("2402 전용 기능입니다.");
        List<Ja010eDto> result = new ArrayList<>();
        long offer = ja010eQueryDslRepository.getNextOfferNo(corp,date);
        LocalDate settlement = date.toString().compareTo(workDates.getWorkDateOrDefault(corp)) < 0 ? date : null;
        try (var stream = file.getInputStream(); Workbook book = WorkbookFactory.create(stream)) {
            DataFormatter fmt = new DataFormatter(Locale.KOREA);
            for (int i=0; i<book.getNumberOfSheets(); i++) {
                Sheet sheet = book.getSheetAt(i);
                Row header = sheet.getRow(0);
                if (header == null) continue;
                int col = "종목번호".equals(fmt.formatCellValue(header.getCell(1)).trim()) ? 1
                        : "종목번호".equals(fmt.formatCellValue(header.getCell(2)).trim()) ? 2 : -1;
                if (col < 0) continue;
                String code = sheet.getSheetName().trim();
                Ja010eDto fund = ja010eMapper.balanceFund(corp,code);
                if (fund == null || fund.getTrCoCd() == null) throw new IllegalArgumentException(code+" 펀드와 증권사를 확인하세요.");
                for (int j=1; j<=sheet.getLastRowNum(); j++) {
                    Row row = sheet.getRow(j);
                    if (row == null || !"주식".equals(fmt.formatCellValue(row.getCell(0)).trim())) break;
                    String value = fmt.formatCellValue(row.getCell(col)).trim();
                    if (col == 1 && value.length() > 6) value = value.substring(1);
                    if (value.isBlank()) throw new IllegalArgumentException(code+" "+(j+1)+"행 종목번호가 없습니다.");
                    String koscom = leftPadCode(value);
                    var stock = sjm0jjRepository.findFirstByKoscomCdAndDancGbIn(koscom,List.of("A","C"))
                            .orElseThrow(() -> new IllegalArgumentException(code+" 종목번호 확인 "+koscom));
                    BigDecimal qty = number(fmt.formatCellValue(row.getCell(4)));
                    BigDecimal amount = number(fmt.formatCellValue(row.getCell(7)));
                    result.add(Ja010eDto.builder().isNew(true).corpGr(corp).trYmd(date).trCd("F").offerNo(offer++)
                            .fundCd(code).fundNm(fund.getFundNm()).acctNo(fund.getAcctNo()).encAcctNo(fund.getEncAcctNo())
                            .trCoCd(fund.getTrCoCd()).koscomCd(koscom).jmCd(stock.getJmCd()).jjNm(stock.getJjNm())
                            .dancGb(stock.getDancGb()).trJusu(qty).trAek(amount).sudoYmd(settlement)
                            .susu(BigDecimal.ZERO).tax(BigDecimal.ZERO).build());
                }
            }
        }
        if (result.isEmpty()) throw new IllegalArgumentException("종목번호가 B열 또는 C열인 주식 잔고 시트를 확인하세요.");
        return result;
    }

    private void validateImportRequest(String corpGr, LocalDate trYmd, String trCoCd, List<MultipartFile> files) {
        if (corpGr == null || corpGr.isBlank() || trYmd == null || trCoCd == null || trCoCd.isBlank()
                || "%".equals(trCoCd.trim())) {
            throw new IllegalArgumentException("회사그룹, 매매일자 및 매매증권사를 선택해 주세요.");
        }
        if (files == null || files.stream().allMatch(file -> file == null || file.isEmpty())) {
            throw new IllegalArgumentException("등록할 체결 Excel 또는 CSV 파일을 선택해 주세요.");
        }
    }

    private List<RawTrade> parseBrokerRows(String corpGr, String trCoCd, String filename, List<List<String>> rows) {
        if ("2201".equals(corpGr) || "2202".equals(corpGr)) {
            return switch (trCoCd) {
                case "00010" -> parseNh(rows);
                case "00020" -> parseMirae(rows);
                case "00030" -> parseShinyoung(rows);
                case "00056" -> parseHana(rows);
                default -> throw new IllegalArgumentException("선택한 증권사는 체결등록 파일 형식이 등록되어 있지 않습니다: " + trCoCd);
            };
        }
        if ("2203".equals(corpGr)) {
            return parse2203Trade(trCoCd, filename, rows);
        }
        throw new IllegalArgumentException("회사그룹 " + corpGr + "의 체결등록 파일 형식이 등록되어 있지 않습니다.");
    }

    /** PB wf_load / 00010 (NH): two column layouts distinguished by row 2's quantity header. */
    private List<RawTrade> parseNh(List<List<String>> rows) {
        boolean firstLayout = "수량".equals(cell(rows, 1, 8).trim());
        List<RawTrade> result = new ArrayList<>();
        for (int row = 2; row < rows.size(); row++) {
            BigDecimal quantity = number(cell(rows, row, firstLayout ? 8 : 9));
            if (quantity.signum() == 0 || cell(rows, row, 4).isBlank()) continue;
            String account = firstLayout ? cell(rows, row, 12) : "AAAAAAAAAAA=";
            result.add(new RawTrade(row + 1, account, null, cell(rows, row, 4),
                    tradeCode(cell(rows, row, 2)), offerNo(cell(rows, row, 0), row), quantity,
                    quantity.multiply(number(cell(rows, row, firstLayout ? 9 : 10))), BigDecimal.ZERO, BigDecimal.ZERO));
        }
        return result;
    }

    /** PB wf_load / 00020 (Mirae): normal and 1619 discretionary layouts. */
    private List<RawTrade> parseMirae(List<List<String>> rows) {
        boolean discretionary = "종목코드".equals(cell(rows, 0, 0).trim());
        List<RawTrade> result = new ArrayList<>();
        for (int row = 1; row < rows.size(); row++) {
            if (discretionary) {
                BigDecimal quantity = number(cell(rows, row, 3));
                if (quantity.signum() == 0) continue;
                result.add(new RawTrade(row + 1, "AAAAAAAAAAA=", null, leftPadCode(cell(rows, row, 0)),
                        tradeCode(cell(rows, row, 2)), (long) row + 1, quantity, number(cell(rows, row, 6)),
                        number(cell(rows, row, 8)), number(cell(rows, row, 7))));
            } else {
                BigDecimal quantity = number(cell(rows, row, 11));
                if (quantity.signum() == 0) continue;
                result.add(new RawTrade(row + 1, cell(rows, row, 3), cell(rows, row, 5), null,
                        tradeCode(cell(rows, row, 6)), offerNo(cell(rows, row, 1), row), quantity,
                        quantity.multiply(number(cell(rows, row, 12))), BigDecimal.ZERO, BigDecimal.ZERO));
            }
        }
        return result;
    }

    private List<RawTrade> parseShinyoung(List<List<String>> rows) {
        List<RawTrade> result = new ArrayList<>();
        for (int row = 1; row < rows.size(); row++) {
            BigDecimal quantity = number(cell(rows, row, 8));
            String tradeText = cell(rows, row, 5);
            if (quantity.signum() == 0 || tradeText.contains("정정")) continue;
            result.add(new RawTrade(row + 1, cell(rows, row, 2), null, cell(rows, row, 0), tradeCode(tradeText),
                    offerNo(cell(rows, row, 4), row), quantity,
                    number(cell(rows, row, 10)).add(number(cell(rows, row, 11))).multiply(quantity), BigDecimal.ZERO, BigDecimal.ZERO));
        }
        return result;
    }

    private List<RawTrade> parseHana(List<List<String>> rows) {
        List<RawTrade> result = new ArrayList<>();
        for (int row = 1; row < rows.size(); row++) {
            BigDecimal quantity = number(cell(rows, row, 6));
            if (quantity.signum() == 0) continue;
            String sourceCode = cell(rows, row, 3).trim();
            String koscomCode = sourceCode.startsWith("J") ? sourceCode : trimLeadingCharacter(sourceCode);
            result.add(new RawTrade(row + 1, cell(rows, row, 0), null, koscomCode,
                    cell(rows,row,5).contains("정정") ? "J" : tradeCode(cell(rows, row, 5)), (long) row + 1, quantity, number(cell(rows, row, 8)),
                    number(cell(rows, row, 9)), number(cell(rows, row, 10))));
        }
        return result;
    }

    // PB w_import_sjt1jg: 2203 최초 잔고 이관일
    private List<RawTrade> openingBalances(String broker, List<List<String>> rows) {
        List<RawTrade> result = new ArrayList<>();
        for (int i = "00002".equals(broker) ? 21 : 0; i < rows.size(); i++) {
            String account, code, name = null;
            BigDecimal qty, amount;
            switch (broker) {
                case "00002" -> {
                    account = cell(rows,5,9).replace("***","011");
                    code = cell(rows,i,1);
                    if (!code.startsWith("A")) continue;
                    code = code.substring(1);
                    qty = number(cell(rows,i,19));
                    amount = number(cell(rows,i,34)).subtract(number(cell(rows,i,28)));
                }
                case "00010" -> {
                    account = cell(rows,i,0);
                    code = cell(rows,i,3);
                    if (code.startsWith("A")) code = code.substring(1);
                    else name = code;
                    qty = number(cell(rows,i,4));
                    amount = number(cell(rows,i,5));
                }
                case "00021","00030" -> {
                    boolean hanwha = broker.equals("00021");
                    account = hanwha ? "500-662563-11" : "7132428916-01";
                    code = trimLeadingCharacter(cell(rows,i,0));
                    qty = number(cell(rows,i,2));
                    amount = number(cell(rows,i,hanwha ? 5 : 11));
                }
                default -> throw new IllegalArgumentException("잔고 이관 양식이 없습니다.");
            }
            if (qty.signum() != 0) result.add(new RawTrade(i+1,account,name,code,"F",(long)i+1,qty,amount,
                    BigDecimal.ZERO,BigDecimal.ZERO));
        }
        return result;
    }

    /** PB wf_2203_meme. The account source is the selected filename or the broker's fixed account. */
    private List<RawTrade> parse2203Trade(String trCoCd, String filename, List<List<String>> rows) {
        return switch (trCoCd) {
            case "00002" -> parse2203Shinhan(filename, rows);
            case "00010" -> parse2203Meritz(rows);
            case "00021" -> parse2203Hanwha(rows);
            case "00030" -> parse2203Samsung(rows);
            default -> throw new IllegalArgumentException("선택한 증권사의 2203 체결등록 파일 형식이 등록되어 있지 않습니다: " + trCoCd);
        };
    }

    private List<RawTrade> parse2203Shinhan(String filename, List<List<String>> rows) {
        String account = filename == null ? "" : filename;
        account = account.length() >= 11 ? account.substring(account.length() - 11, account.length() - 5) : account;
        List<RawTrade> result = new ArrayList<>();
        for (int row = 1; row < rows.size(); row++) {
            BigDecimal quantity = number(cell(rows, row, 4));
            if (quantity.signum() == 0) continue;
            result.add(new RawTrade(row + 1, account, null, trimLeadingCharacter(cell(rows, row, 1)),
                    tradeCode(cell(rows, row, 3)), (long) row + 1, quantity, number(cell(rows, row, 6)),
                    number(cell(rows, row, 7)), number(cell(rows, row, 8))));
        }
        return result;
    }

    private List<RawTrade> parse2203Meritz(List<List<String>> rows) {
        return parse2203PairRows(rows, "3017-8738-01", 2, 2,
                1, 4, 2, 0, 5, 1, 6, 1);
    }

    private List<RawTrade> parse2203Hanwha(List<List<String>> rows) {
        return parse2203PairRows(rows, "500-662563-11", 3, 3,
                2, 3, 2, 1, 4, 1, 5, 2);
    }

    private List<RawTrade> parse2203Samsung(List<List<String>> rows) {
        List<RawTrade> result = new ArrayList<>();
        for (int row = 2; row + 1 < rows.size(); row += 2) {
            BigDecimal quantity = number(cell(rows, row, 3));
            if (quantity.signum() == 0) continue;
            result.add(new RawTrade(row + 1, "7132428916-01", null, trimLeadingCharacter(cell(rows, row + 1, 2)),
                    tradeCode(cell(rows, row, 1)), (long) row + 1, quantity, number(cell(rows, row, 7)),
                    number(cell(rows, row + 1, 4)), number(cell(rows, row, 5)).add(number(cell(rows, row + 1, 5)))));
        }
        return result;
    }

    private List<RawTrade> parse2203PairRows(List<List<String>> rows, String account, int startRow, int step,
                                               int codeColumn, int quantityColumn, int tradeColumn,
                                               int tradeRowOffset, int amountColumn, int feeRowOffset,
                                               int taxColumn, int taxRowOffset) {
        List<RawTrade> result = new ArrayList<>();
        for (int row = startRow; row < rows.size(); row += step) {
            BigDecimal quantity = number(cell(rows, row, quantityColumn));
            if (quantity.signum() == 0) continue;
            result.add(new RawTrade(row + 1, account, null, trimLeadingCharacter(cell(rows, row, codeColumn)),
                    tradeCode(cell(rows, row + tradeRowOffset, tradeColumn)), (long) row + 1, quantity,
                    number(cell(rows, row, amountColumn)),
                    number(cell(rows, row + feeRowOffset, amountColumn)), (step == 3 ? BigDecimal.ZERO : number(cell(rows, row, taxColumn))).add(number(cell(rows, row + taxRowOffset, taxColumn)))));
        }
        return result;
    }

    private List<List<String>> readRows(MultipartFile file) throws Exception {
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (filename.endsWith(".csv")) {
            return readCsvRows(file);
        }
        try (var stream = file.getInputStream(); Workbook workbook = WorkbookFactory.create(stream)) {
            Sheet sheet = workbook.getSheetAt(0); // PB imports the first worksheet only.
            DataFormatter formatter = new DataFormatter(Locale.KOREA);
            List<List<String>> rows = new ArrayList<>();
            for (int i = 0; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) { rows.add(List.of()); continue; }
                List<String> values = new ArrayList<>();
                int lastCell = Math.max(row.getLastCellNum(), 0);
                for (int column = 0; column < lastCell; column++) {
                    values.add(formatter.formatCellValue(row.getCell(column)).trim());
                }
                rows.add(values);
            }
            return rows;
        }
    }

    private List<List<String>> readCsvRows(MultipartFile file) throws Exception {
        List<List<String>> rows = new ArrayList<>();
        byte[] bytes = file.getBytes();
        String csv;
        try {
            csv = StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString();
        } catch (java.nio.charset.CharacterCodingException e) {
            csv = new String(bytes, java.nio.charset.Charset.forName("MS949"));
        }
        try (BufferedReader reader = new BufferedReader(new java.io.StringReader(csv.replaceFirst("^\uFEFF","")))) {
            String line;
            while ((line = reader.readLine()) != null) {
                rows.add(parseCsvLine(line));
            }
        }
        return rows;
    }

    private List<String> parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder value = new StringBuilder();
        boolean quoted = false;
        for (int index = 0; index < line.length(); index++) {
            char character = line.charAt(index);
            if (character == '"') {
                if (quoted && index + 1 < line.length() && line.charAt(index + 1) == '"') {
                    value.append(character);
                    index++;
                } else {
                    quoted = !quoted;
                }
            } else if (character == ',' && !quoted) {
                values.add(value.toString().trim());
                value.setLength(0);
            } else {
                value.append(character);
            }
        }
        values.add(value.toString().trim());
        return values;
    }

    private String cell(List<List<String>> rows, int row, int column) {
        if (row < 0 || row >= rows.size() || column < 0 || column >= rows.get(row).size()) return "";
        return rows.get(row).get(column) == null ? "" : rows.get(row).get(column).trim();
    }

    private BigDecimal number(String value) {
        if (value == null || value.isBlank()) return BigDecimal.ZERO;
        String numeric = value.replace(",", "").replaceAll("[^0-9+.-]", "");
        if (numeric.isBlank() || "+".equals(numeric) || "-".equals(numeric) || ".".equals(numeric)) return BigDecimal.ZERO;
        try {
            return new BigDecimal(numeric);
        } catch (NumberFormatException ignored) {
            return BigDecimal.ZERO;
        }
    }

    private Long offerNo(String value, int fallbackRow) {
        BigDecimal number = number(value);
        return number.signum() == 0 ? (long) fallbackRow + 1 : number.longValue();
    }

    private String tradeCode(String tradeText) {
        return tradeText != null && tradeText.contains("매수") ? "J" : "K";
    }

    private String normalizeAccount(String account) {
        return account == null ? "" : account.replace("-", "").trim();
    }

    private String normalizeKoscomCode(String code) {
        String value = code == null ? "" : code.trim();
        return value.matches("[0-9]{1,5}") ? leftPadCode(value) : value;
    }

    private String leftPadCode(String code) {
        String normalized = code == null ? "" : code.trim();
        return normalized.length() >= 6 ? normalized.substring(normalized.length() - 6) : String.format("%6s", normalized).replace(' ', '0');
    }

    private String trimLeadingCharacter(String value) {
        String normalized = value == null ? "" : value.trim();
        return normalized.length() > 6 ? normalized.substring(1) : normalized;
    }

    private String errorMessage(MultipartFile file, int rowNumber, String message, String reference) {
        String filename = file.getOriginalFilename() == null ? "파일" : file.getOriginalFilename();
        return filename + " " + rowNumber + "행: " + message + " (" + (reference == null ? "" : reference) + ")";
    }

    record RawTrade(int rowNumber, String acctNo, String jjNm, String koscomCd,
                            String trCd, Long offerNo, BigDecimal quantity, BigDecimal amount,
                            BigDecimal fee, BigDecimal tax) {
    }
}
