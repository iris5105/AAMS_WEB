package com.kfp.aams.domain.dailyadvisory.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.OutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public final class ProposalArchive {
    private static final int MAX_BYTES = 100 * 1024 * 1024;

    private ProposalArchive() {}

    static Path tempDirectory() throws IOException {
        Path root = System.getProperty("os.name").startsWith("Windows")
                ? Path.of("C:/AAMS/(TEMP)") : Path.of(System.getProperty("java.io.tmpdir"));
        return Files.createDirectories(root);
    }

    static byte[] packTemporary(String name, InputStream source) throws IOException {
        Path zip = Files.createTempFile(tempDirectory(), "proposal-", ".zip");
        try {
            writeZip(name, source, Files.newOutputStream(zip));
            if (Files.size(zip) <= 22) throw new IOException("첨부파일 압축 실패");
            return Files.readAllBytes(zip);
        } finally {
            Files.deleteIfExists(zip);
        }
    }

    static byte[] pack(String name, InputStream source) throws IOException {
        var buffer = new ByteArrayOutputStream();
        writeZip(name, source, buffer);
        return buffer.toByteArray();
    }

    private static void writeZip(String name, InputStream source, OutputStream output) throws IOException {
        try (var zip = new ZipOutputStream(output)) {
            zip.putNextEntry(new ZipEntry(name));
            long size = source.transferTo(zip);
            if (size == 0 || size > MAX_BYTES) throw new IOException("첨부파일 크기 오류");
            zip.closeEntry();
        }
    }

    public static byte[] unpack(String name, byte[] data) throws IOException {
        if (data == null || data.length == 0) throw new IOException("첨부파일 압축 데이터가 없습니다.");
        try (var zip = new ZipInputStream(new ByteArrayInputStream(data), Charset.forName("MS949"))) {
            ZipEntry entry;
            byte[] single = null;
            int files = 0;
            int remaining = MAX_BYTES;
            while ((entry = zip.getNextEntry()) != null) {
                byte[] original = zip.readNBytes(remaining + 1);
                remaining -= original.length;
                if (remaining < 0) throw new IOException("첨부파일 크기 오류");
                if (entry.isDirectory()) continue;
                if (original.length == 0) throw new IOException("첨부파일 크기 오류");
                String path = entry.getName().replace('\\', '/');
                if (name != null && path.substring(path.lastIndexOf('/') + 1).equalsIgnoreCase(name.trim()))
                    return original;
                if (++files == 1) single = original;
            }
            // 기존 첨부파일은 ZIP 내부 이름과 DB 파일명이 달라도 한 파일이면 복원한다.
            if (files == 1) return single;
            if (files > 1) throw new IOException("압축 파일에서 해당 첨부파일을 찾을 수 없습니다.");
            throw new IOException("첨부파일 압축 해제 실패");
        } catch (IllegalArgumentException ex) {
            throw new IOException("첨부파일 압축 해제 실패", ex);
        }
    }
}
