package com.kfp.aams.domain.dailyadvisory.service;

import org.junit.jupiter.api.Test;
import java.io.*;
import java.nio.charset.Charset;
import java.util.zip.*;
import static org.junit.jupiter.api.Assertions.*;

class ProposalArchiveTests {
    @Test void extractInSeparateFolders(@org.junit.jupiter.api.io.TempDir java.nio.file.Path root) throws IOException {
        var row = com.kfp.aams.home.entity.Proposal.builder().orgFname("의뢰.pdf")
                .data(ProposalArchive.packTemporary("의뢰.pdf", new ByteArrayInputStream(document))).build();
        var first = ProposalFileOpener.extract(row, root);
        assertArrayEquals(document, java.nio.file.Files.readAllBytes(first));
        assertNotEquals(first, ProposalFileOpener.extract(row, root));
        row.setOrgFname("../의뢰.pdf");
        assertThrows(IOException.class, () -> ProposalFileOpener.extract(row, root));
        row.setOrgFname("의뢰.exe");
        assertThrows(IOException.class, () -> ProposalFileOpener.extract(row, root));
    }

    @Test @org.junit.jupiter.api.condition.EnabledOnOs(org.junit.jupiter.api.condition.OS.WINDOWS)
    void resolveWindowsShell() {
        assertNotNull(com.sun.jna.NativeLibrary.getInstance("shell32").getFunction("ShellExecuteW"));
    }
    private final byte[] document = {1, 2, 3};

    @Test void unpackOnlyOuterArchive() throws IOException {
        byte[] office = ProposalArchive.pack("[Content_Types].xml", new ByteArrayInputStream(document));
        byte[] packed = ProposalArchive.pack("의뢰서.xlsx", new ByteArrayInputStream(office));
        assertTrue(packed.length > 22);
        assertArrayEquals(office, ProposalArchive.unpack("의뢰서.xlsx", packed));
        assertArrayEquals(office, ProposalArchive.unpack("변경.xlsx", packed));
        assertArrayEquals(office, ProposalArchive.unpack(null, packed));
    }

    @Test void rejectInvalidArchive() {
        assertThrows(IOException.class, () -> ProposalArchive.unpack("원본.pdf", document));
        assertThrows(IOException.class, () -> ProposalArchive.unpack("원본.pdf", new byte[]{'P','K',3,4}));
        assertThrows(IOException.class, () -> ProposalArchive.unpack("원본.pdf", null));
    }

    @Test void multipleFilesRequireMatchingName() throws IOException {
        var out = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("a.txt"));
            zip.write(7);
            zip.putNextEntry(new ZipEntry("b.txt"));
            zip.write(document);
        }
        assertArrayEquals(document, ProposalArchive.unpack("b.txt", out.toByteArray()));
        assertThrows(IOException.class, () -> ProposalArchive.unpack("c.txt", out.toByteArray()));
    }

    @Test void legacyKoreanZip() throws IOException {
        var out = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(out, Charset.forName("MS949"))) {
            zip.putNextEntry(new ZipEntry("자료/건의.hwp"));
            zip.write(document);
        }
        assertArrayEquals(document, ProposalArchive.unpack("건의.hwp", out.toByteArray()));
        assertArrayEquals(document, ProposalArchive.unpack("건의사항.hwp", out.toByteArray()));
    }

    @Test void rejectEmpty() {
        assertThrows(IOException.class, () -> ProposalArchive.pack("empty.pdf", InputStream.nullInputStream()));
    }
}
