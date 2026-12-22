package com.kfp.aams.domain.subscriptionrights.service;

import com.kfp.aams.domain.subscriptionrights.mapper.Ja020qMapper;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class Ja020qImportService {
    private final Ja020qMapper mapper;
    private static final List<String> HEADERS = List.of("bond_s", "bond_under", "bond_a", "bond_s_under",
            "stock_d", "stock_tot", "cash", "total", "nav", "wonbon");

    record SheetData(String fund, Map<LocalDate, BigDecimal[]> rows, List<String> missing) {}
    public record Summary(String fundCd, int count, LocalDate first, LocalDate last, List<String> missing) {}

    @Transactional
    public Summary process(String corpGr, LocalDate cutoff, MultipartFile file, String confirmedFund) {
        if (corpGr == null || corpGr.isBlank() || cutoff == null || file.isEmpty())
            throw new IllegalArgumentException("회사, 기준일자와 파일을 확인해주세요.");
        SheetData data;
        try (var stream = file.getInputStream(); Workbook book = WorkbookFactory.create(stream)) {
            data = read(book.getSheetAt(book.getActiveSheetIndex()), cutoff);
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException("엑셀 파일을 읽을 수 없습니다. 파일 형식과 암호 설정을 확인해주세요.", ex);
        }
        String fund = data.fund();
        if (confirmedFund != null && !fund.equals(confirmedFund))
            throw new IllegalArgumentException("확인한 관리번호와 활성 시트명이 다릅니다.");
        if (mapper.lockImportFund(corpGr, fund) == null)
            throw new IllegalArgumentException("선택한 회사에 활성 시트명과 일치하는 관리번호가 없습니다. (" + fund + ")");
        if (confirmedFund != null) {
            mapper.deleteHistory(corpGr, fund);
            data.rows().forEach((ymd, values) -> {
                if (mapper.insertHistory(corpGr, fund, ymd, values) != 1)
                    throw new IllegalStateException("IMPORT 저장 실패");
            });
        }
        var dates = data.rows().keySet();
        return new Summary(fund, dates.size(), Collections.min(dates), Collections.max(dates), data.missing());
    }

    static SheetData read(Sheet sheet, LocalDate cutoff) {
        Map<String, Integer> columns = new HashMap<>();
        int start = 20;
        scan: for (int r = 0; r < 20; r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;
            for (int c = 0; c < 50; c++) {
                Cell cell = row.getCell(c);
                if (cell == null || type(cell) != Cell.CELL_TYPE_STRING) continue;
                String title = cell.getStringCellValue().replaceAll("\\s", "").toLowerCase(Locale.ROOT);
                if ("브레이크".equals(title)) {
                    start = r;
                    break scan;
                }
                if (HEADERS.contains(title)) columns.put(title, c);
            }
        }
        if (columns.isEmpty()) throw new IllegalArgumentException("활성 시트에서 IMPORT 항목을 찾을 수 없습니다.");
        var missing = HEADERS.stream().filter(h -> !columns.containsKey(h)).toList();
        Map<LocalDate, BigDecimal[]> rows = new LinkedHashMap<>();
        for (Row row : sheet) {
            if (row.getRowNum() < start) continue;
            LocalDate date = date(row.getCell(1));
            if (date == null) continue;
            if (date.equals(cutoff)) break;
            BigDecimal[] values = new BigDecimal[HEADERS.size()];
            for (int i = 0; i < values.length; i++) {
                Integer col = columns.get(HEADERS.get(i));
                values[i] = amount(col == null ? null : row.getCell(col));
            }
            if (rows.put(date, values) != null) throw new IllegalArgumentException("날짜가 중복되었습니다. " + date);
        }
        if (rows.isEmpty()) throw new IllegalArgumentException("기준일자까지 읽을 자료가 없습니다. 활성 시트와 B열 날짜를 확인해주세요.");
        return new SheetData(sheet.getSheetName(), rows, missing);
    }

    private static int type(Cell cell) {
        return cell.getCellType() == Cell.CELL_TYPE_FORMULA ? cell.getCachedFormulaResultType() : cell.getCellType();
    }

    private static LocalDate date(Cell cell) {
        if (cell == null) return null;
        try {
            if (type(cell) == Cell.CELL_TYPE_NUMERIC) {
                double n = cell.getNumericCellValue();
                if (n >= 1 && n < 2958466) return cell.getDateCellValue().toInstant()
                        .atZone(java.time.ZoneId.systemDefault()).toLocalDate();
                return LocalDate.parse(Long.toString((long) n), DateTimeFormatter.BASIC_ISO_DATE);
            }
            if (type(cell) == Cell.CELL_TYPE_STRING) {
                String s = cell.getStringCellValue().trim().replaceAll("[./]", "-").split("\\s+")[0];
                if (s.matches("\\d{8}")) return LocalDate.parse(s, DateTimeFormatter.BASIC_ISO_DATE);
                return LocalDate.parse(s, DateTimeFormatter.ofPattern("uuuu-M-d")
                        .withResolverStyle(java.time.format.ResolverStyle.STRICT));
            }
        } catch (java.time.DateTimeException ignored) {
            // PB는 날짜가 아닌 행을 건너뛴다.
        }
        return null;
    }

    private static BigDecimal amount(Cell cell) {
        if (cell == null || type(cell) == Cell.CELL_TYPE_BLANK) return BigDecimal.ZERO;
        if (type(cell) == Cell.CELL_TYPE_NUMERIC) return BigDecimal.valueOf(cell.getNumericCellValue());
        if (type(cell) == Cell.CELL_TYPE_STRING) {
            String s = cell.getStringCellValue().trim().replace(",", "");
            if (s.isEmpty() || "-".equals(s)) return BigDecimal.ZERO;
            try {
                return new BigDecimal(s);
            } catch (NumberFormatException ignored) {
                // 아래에서 오류 셀의 위치를 안내한다.
            }
        }
        throw new IllegalArgumentException((cell.getRowIndex() + 1) + "행 " + (cell.getColumnIndex() + 1) + "열 금액을 확인해주세요.");
    }
}
