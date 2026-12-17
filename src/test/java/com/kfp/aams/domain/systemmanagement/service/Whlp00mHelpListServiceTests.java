package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.mapper.Whlp00mHelpListMapper;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class Whlp00mHelpListServiceTests {

    @Mock
    private Whlp00mHelpListMapper mapper;

    @InjectMocks
    private Whlp00mHelpListService service;

    @Test
    void koreanRtfRoundTripPreservesTextAndBullets() {
        String original = "■ 프로그램명\n    도움말 관리\n  ㆍ 세부항목\n    ∴ 참고사항\n      ※ 주의사항";
        String rtf = Whlp00mHelpListService.plainTextToRtf(original);

        assertThat(Whlp00mHelpListService.isRtf(rtf)).isTrue();
        byte[] utf16leBytes = rtf.getBytes(StandardCharsets.UTF_16LE);
        String decoded = Whlp00mHelpListService.decodeBlobBytes(utf16leBytes);
        String plain = Whlp00mHelpListService.rtfToPlainText(decoded);

        assertThat(plain).isEqualTo(original);
    }

    @Test
    void largeContentSplitsIntoPbChunksAndReconstructsCorrectly() {
        String largeLine = "■ 대용량 도움말 테스트 본문입니다. 1234567890 ABCDEFG\n";
        String largeText = largeLine.repeat(200);

        List<Map<String, Object>> stored = new ArrayList<>();
        when(mapper.selectMaxHelpSeq("SY", "00101")).thenReturn(null);
        doAnswer(inv -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("helpSeq", inv.getArgument(2));
            row.put("helpContent", inv.getArgument(3));
            stored.add(row);
            return 1;
        }).when(mapper).insertHelpChunk(eq("SY"), eq("00101"), anyInt(), any(byte[].class), eq("tester"));

        Map<String, Object> saveRes = service.saveHelpContent("00101", largeText, "tester");
        assertThat(saveRes.get("success")).isEqualTo(true);
        assertThat((Integer) saveRes.get("chunkCount")).isGreaterThan(1);

        when(mapper.selectHelpChunks("SY", "00101")).thenReturn(stored);
        String loaded = service.getHelpContent("00101");
        assertThat(loaded).isEqualTo(largeText);
    }

    @Test
    void templateSubstitutesProgramNamePathAndUserName() {
        when(mapper.selectProgramPath("SY", "00095"))
                .thenReturn("사무관리 > 시스템관리 > 시스템 이력관리");
        when(mapper.selectHelpChunks("SY", "00101")).thenReturn(List.of());

        String rendered = service.buildTemplateContent("00095", "시스템 이력관리", "", "홍길동");
        assertThat(rendered)
                .contains("시스템 이력관리")
                .contains("사무관리 > 시스템관리 > 시스템 이력관리")
                .contains("홍길동");
    }
}
