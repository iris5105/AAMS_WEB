package com.kfp.aams.domain.usportfoliomodel.service;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.usportfoliomodel.dto.Ja035bDto;
import com.kfp.aams.domain.usportfoliomodel.mapper.Ja035bMapper;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.*;

@Service
@RequiredArgsConstructor
public class Ja035bExcelService {
    private final Ja035bMapper mapper;
    private final WorkDateService dates;

    @Transactional(rollbackFor = Exception.class)
    public int load(String corp, LocalDate filter, MultipartFile file) throws Exception {
        String base = dates.getWorkDate(corp);
        if (base == null || base.isBlank() || filter.isBefore(LocalDate.parse(base)))
            throw new IllegalArgumentException("작업일자 이후의 영업일자를 선택해주세요.");
        if (file.isEmpty()) throw new IllegalArgumentException("엑셀 파일을 선택해주세요.");
        List<Ja035bDto> trades = new ArrayList<>();
        Set<String> validatedDates = new HashSet<>();
        try (var in = file.getInputStream(); Workbook book = WorkbookFactory.create(in)) {
            Sheet sheet = book.getSheetAt(book.getActiveSheetIndex());
            for (Row row : sheet) {
                if (row.getRowNum() == 0) continue;
                try {
                    String[] v = new String[17];
                    for (int i = 0; i < v.length; i++) v[i] = i == 2 ? "" : text(row.getCell(i));
                    if (Arrays.stream(v).allMatch(text -> text.isEmpty())) continue;
                    String code = switch (v[4]) {
                        case "매수" -> "J20";
                        case "매도" -> "K20";
                        default -> throw new IllegalArgumentException("거래구분은 매수 또는 매도여야 합니다.");
                    };
                    String trDate = date(row.getCell(3), v[3]);
                    if (trDate.compareTo(base) < 0) throw new IllegalArgumentException("작업일자 이전 매매입니다.");
                    if (validatedDates.add(trDate)) dates.requireInputDate(corp, trDate);
                    String currency = v[14].toUpperCase(Locale.ROOT);
                    int width = "CNY".equals(currency) ? 6 : 5;
                    if (v[0].isBlank() || v[1].isBlank() || v[6].isBlank() || v[6].length() > width
                            || !currency.matches("[A-Z]{3}"))
                        throw new IllegalArgumentException("매매처, 펀드, 종목코드 및 통화를 확인해주세요.");
                    trades.add(Ja035bDto.builder().corpGr(corp).trCoCd(v[0]).fundCd(v[1]).trYmd(trDate)
                            .trCd(code).gyuljeYmd(date(row.getCell(5), v[5]))
                            .yjCd("0".repeat(width - v[6].length()) + v[6]).xxYjCd(v[7])
                            .trJusu(number(v[8])).trDanga(number(v[9])).trAek(number(v[10]))
                            .trCost(v[11].isEmpty() ? BigDecimal.ZERO : number(v[11]))
                            .trTax(v[12].isEmpty() ? BigDecimal.ZERO : number(v[12]))
                            .gyuljeAek(number(v[13])).currency(currency).trustee(currency + "01")
                            .transRt(number(v[15])).wonGyuljeAek(number(v[16])).bsType(0L).build());
                } catch (RuntimeException ex) {
                    throw new IllegalArgumentException((row.getRowNum() + 1) + "행 오류: " + ex.getMessage(), ex);
                }
            }
        }
        if (trades.isEmpty()) throw new IllegalArgumentException("2행부터 매매자료를 입력해주세요.");
        Map<String,Long> sequences = new HashMap<>();
        for (var trade : trades) {
            mapper.ensureExcelSecurity(trade);
            long next = sequences.computeIfAbsent(trade.getTrYmd(), d -> mapper.selectMaxTrSeq(corp, d, null)) + 1;
            sequences.put(trade.getTrYmd(), next);
            trade.setTrSeq(next);
            if (mapper.insertSyt0mg(trade) != 1) throw new IllegalStateException("매매내역 저장 실패");
        }
        return trades.size();
    }

    private static String text(Cell cell) {
        if (cell == null) return "";
        int type = cell.getCellType() == Cell.CELL_TYPE_FORMULA ? cell.getCachedFormulaResultType() : cell.getCellType();
        return switch (type) {
            case Cell.CELL_TYPE_BLANK -> "";
            case Cell.CELL_TYPE_STRING -> cell.getStringCellValue().replace(" ", "").trim();
            case Cell.CELL_TYPE_NUMERIC -> BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
            default -> throw new IllegalArgumentException((cell.getColumnIndex() + 1) + "열 값을 확인해주세요.");
        };
    }

    private static String date(Cell cell, String raw) {
        if (cell != null && raw.matches("\\d{4,5}(\\.\\d+)?") &&
                (cell.getCellType() == Cell.CELL_TYPE_NUMERIC || cell.getCellType() == Cell.CELL_TYPE_FORMULA))
            return cell.getDateCellValue().toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString();
        var format = raw.matches("\\d{8}") ? DateTimeFormatter.BASIC_ISO_DATE :
                DateTimeFormatter.ofPattern("uuuu-M-d").withResolverStyle(ResolverStyle.STRICT);
        return LocalDate.parse(raw.replaceAll("[./]", "-"), format).toString();
    }

    private static BigDecimal number(String raw) {
        try { return new BigDecimal(raw.replace(",", "")); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("숫자 항목을 확인해주세요."); }
    }
}
