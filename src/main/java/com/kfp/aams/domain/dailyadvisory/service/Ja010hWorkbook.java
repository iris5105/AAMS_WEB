package com.kfp.aams.domain.dailyadvisory.service;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;

final class Ja010hWorkbook {
    private Ja010hWorkbook() {}

    static void append(XSSFWorkbook target, byte[] bytes, String name) throws IOException {
        try (var source = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            if (source.getNumberOfSheets() == 0) throw new IOException(name + " 시트가 없습니다.");
            var styles = new HashMap<Short, CellStyle>();
            for (int i = 0; i < source.getNumberOfSheets(); i++) {
                var from = source.getSheetAt(i);
                var to = target.createSheet(i == 0 ? name : name + " " + (i + 1));
                int columns = 0;
                for (var row : from) {
                    var copy = to.createRow(row.getRowNum());
                    copy.setHeight(row.getHeight());
                    copy.setZeroHeight(row.getZeroHeight());
                    columns = Math.max(columns, row.getLastCellNum());
                    for (var cell : row) {
                        var dest = copy.createCell(cell.getColumnIndex());
                        dest.setCellStyle(styles.computeIfAbsent(cell.getCellStyle().getIndex(), key -> {
                            var style = target.createCellStyle();
                            style.cloneStyleFrom(cell.getCellStyle());
                            return style;
                        }));
                        switch (cell.getCellType()) {
                            case Cell.CELL_TYPE_STRING -> dest.setCellValue(cell.getStringCellValue());
                            case Cell.CELL_TYPE_NUMERIC -> dest.setCellValue(cell.getNumericCellValue());
                            case Cell.CELL_TYPE_BOOLEAN -> dest.setCellValue(cell.getBooleanCellValue());
                            case Cell.CELL_TYPE_FORMULA -> dest.setCellFormula(cell.getCellFormula());
                            case Cell.CELL_TYPE_ERROR -> dest.setCellErrorValue(cell.getErrorCellValue());
                        }
                    }
                }
                for (int c = 0; c < columns; c++) {
                    to.setColumnWidth(c, from.getColumnWidth(c));
                    to.setColumnHidden(c, from.isColumnHidden(c));
                }
                for (int m = 0; m < from.getNumMergedRegions(); m++) to.addMergedRegion(from.getMergedRegion(m));
            }
        }
    }
}
