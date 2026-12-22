package com.kfp.aams.domain.usportfoliomodel.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.nio.file.*;
import java.util.*;

final class ExchangeFile {
    private ExchangeFile() {}

    static Path file(String date, String name) {
        if (!date.matches("[0-9]{8}") || !name.matches("[\\p{L}0-9_$#-]+\\.txt")) {
            throw new IllegalArgumentException("자료 파일명을 확인하세요.");
        }
        return Path.of("C:/up", date, name);
    }

    static void write(String date, String name, List<String> headers, List<Map<String, Object>> rows) {
        write(file(date, name), headers, rows);
    }

    static void write(Path destination, List<String> headers, List<Map<String, Object>> rows) {
        if (headers.isEmpty()) {
            throw new IllegalArgumentException("자료 파일명 또는 헤더를 확인하세요.");
        }
        Path dir = destination.getParent();
        try {
            Files.createDirectories(dir);
            Path temp = Files.createTempFile(dir, "exchange-", ".tmp");
            try {
                try (var out = Files.newBufferedWriter(temp, Charset.forName("EUC-KR"))) {
                    out.write("<?xml version='1.0'  encoding='euc-kr' ?>\r\n<RESULTS>\r\n");
                    for (var row : rows) {
                        out.write("    <ROW>\r\n");
                        var values = row.values().iterator();
                        for (String header : headers) {
                            String key = header.replace("&", "&amp;").replace("<", "&lt;").replace("\"", "&quot;");
                            String value = values.hasNext() ? Objects.toString(values.next(), "") : "";
                            out.write("        <COLUMN NAME=\"" + key + "\"><![CDATA[" +
                                    value.replace("]]>", "]]]]><![CDATA[>") + "]]></COLUMN>\r\n");
                        }
                        out.write("    </ROW>\r\n");
                    }
                    out.write("</RESULTS>");
                }
                Files.move(temp, destination, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException ex) {
            throw new UncheckedIOException("자료 파일 저장 실패 " + destination.getFileName(), ex);
        }
    }
}
