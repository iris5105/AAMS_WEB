package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.domain.dailyadvisory.dto.Ja010dDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010dSaveRequestDto;
import com.kfp.aams.domain.dailyadvisory.mapper.Ja010dMapper;
import com.kfp.aams.domain.dailyadvisory.mapper.querydsl.Ja010dQueryDslRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class Ja010dInputDateTests {
    private final Ja010dMapper mapper = mock(Ja010dMapper.class);
    private final Ja010dQueryDslRepository repo = mock(Ja010dQueryDslRepository.class);
    private final Ja010dService service = new Ja010dService(mapper, repo);
    private final LocalDate cutoff = LocalDate.of(2026, 12, 10);
    private final Ja010dSaveRequestDto req = Ja010dSaveRequestDto.builder()
            .corpGr("A").trYmd(cutoff).build();

    @Test void inclusiveCutoff() {
        when(mapper.selectInputDate("A")).thenReturn(cutoff);
        var added = Ja010dDto.builder().isNew(true).build();
        var edited = Ja010dDto.builder().isUpdated(true).build();
        var deleted = Ja010dDto.builder().build();
        req.setItemList(List.of(added, edited));
        req.setDeletedList(List.of(deleted));
        service.saveJa010d(req, "user");
        verify(repo).insertIo(added, "user");
        verify(repo).updateIo(edited, "user");
        verify(repo).deleteIo(deleted);
    }

    @Test void rejectBeforeCutoffOrMissingCutoff() {
        when(mapper.selectInputDate("A")).thenReturn(cutoff).thenReturn(null);
        req.setTrYmd(cutoff.minusDays(1));
        assertThrows(IllegalArgumentException.class, () -> service.saveJa010d(req, "user"));
        assertThrows(IllegalArgumentException.class, () -> service.saveJa010d(req, "user"));
        verifyNoInteractions(repo);
    }

    @Test void rejectMismatchedRowsBeforeAnyWrite() {
        when(mapper.selectInputDate("A")).thenReturn(cutoff);
        req.setDeletedList(List.of(Ja010dDto.builder().build()));
        req.setItemList(List.of(Ja010dDto.builder().trYmd(cutoff.minusDays(1)).build()));
        assertThrows(IllegalArgumentException.class, () -> service.saveJa010d(req, "user"));
        verifyNoInteractions(repo);
    }

    @Test void adminMayEditOlderDate() {
        req.setTrYmd(cutoff.minusDays(1));
        service.saveJa010d(req, "admin", true);
        verifyNoInteractions(mapper);
        verify(repo).updateGijungaYmd("A", req.getTrYmd());
    }
}
