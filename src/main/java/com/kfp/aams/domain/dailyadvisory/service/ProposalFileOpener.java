package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.home.entity.Proposal;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.WString;
import com.sun.jna.win32.StdCallLibrary;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.regex.Pattern;

public final class ProposalFileOpener {
    private static final Pattern DOCUMENT = Pattern.compile(
            "(?i)[^\\p{Cntrl}\\p{Cf}\\\\/:*?\"<>|]+\\.(pdf|docx?|hwp|xlsx?)");

    private ProposalFileOpener() {}

    interface Shell32 extends StdCallLibrary {
        Pointer ShellExecuteW(Pointer window, WString operation, WString file, WString parameters,
                              WString directory, int show);
    }

    static Path extract(Proposal proposal, Path root) throws IOException {
        String original = proposal.getOrgFname();
        String name = original == null || original.isBlank()
                ? "proposal." + proposal.getFexp() : original.trim();
        if (!DOCUMENT.matcher(name).matches()) throw new IOException("허용되지 않은 파일명입니다.");
        byte[] content = ProposalArchive.unpack(original, proposal.getData());
        Path directory = Files.createTempDirectory(root, "proposal-");
        Path file = directory.resolve(name);
        try {
            Files.write(file, content, StandardOpenOption.CREATE_NEW);
            return file;
        } catch (IOException e) {
            Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
            throw e;
        }
    }

    public static void open(Proposal proposal) throws IOException {
        Path file = extract(proposal, ProposalArchive.tempDirectory());
        Path directory = file.getParent();
        // 연결 프로그램이 비동기로 읽으므로 종료 시 정리한다.
        directory.toFile().deleteOnExit();
        file.toFile().deleteOnExit();
        Shell32 shell = Native.load("shell32", Shell32.class);
        Pointer result = shell.ShellExecuteW(null, new WString("open"), new WString(file.toString()),
                null, new WString(directory.toString()), 1);
        if (Pointer.nativeValue(result) <= 32) throw new IOException("Windows 연결 프로그램 실행 실패");
    }
}
