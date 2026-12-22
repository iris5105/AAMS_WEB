package com.kfp.aams.security;

import com.kfp.aams.auth.dto.UserDto;
import com.kfp.aams.common.dto.ButtonAuthDto;
import com.kfp.aams.common.service.ButtonAuthService;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PastDateMutationLockInterceptorTests {

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-12-17T06:00:00Z"),
            ZoneId.of("Asia/Seoul")
    );

    @Mock
    private ButtonAuthService buttonAuthService;

    @Mock
    private MenuService menuService;

    private PastDateMutationLockService lockService;
    private PastDateMutationLockInterceptor interceptor;

    @BeforeEach
    void setUp() {
        lockService = new PastDateMutationLockService(buttonAuthService, menuService, FIXED_CLOCK);
        interceptor = new PastDateMutationLockInterceptor(lockService);

        UserPrincipal principal = new UserPrincipal(UserDto.builder()
                .userId("tester")
                .userNm("테스터")
                .corpGr("2402")
                .adminYn("N")
                .build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void blocksMutationWhenInsertEnabledAndYmdIsInThePast() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/assetmanagement/ja030a/save");
        request.addHeader(PastDateMutationLockService.HEADER_PGM_NO, "00156");
        request.addHeader(PastDateMutationLockService.HEADER_FILTER_YMD, "2026-12-16");

        when(buttonAuthService.getButtonAuth("tester", "2402", "N", "테스터", "00156"))
                .thenReturn(ButtonAuthDto.builder().commBtnAuthYn(true).inputAuthYn(true).updateAuthYn(true).build());

        assertThatThrownBy(() -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("과거 일자");
    }

    @Test
    void blocksTodayWhenCompanyWorkDateIsLater() {
        var dates = org.mockito.Mockito.mock(com.kfp.aams.common.service.WorkDateService.class);
        when(dates.getWorkDate("2402")).thenReturn("2026-12-18");
        interceptor = new PastDateMutationLockInterceptor(
                new PastDateMutationLockService(buttonAuthService, menuService, FIXED_CLOCK, dates));
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/assetmanagement/ja030a/save");
        request.addHeader(PastDateMutationLockService.HEADER_PGM_NO, "00156");
        request.addHeader(PastDateMutationLockService.HEADER_FILTER_YMD, "2026-12-17");

        when(buttonAuthService.getButtonAuth("tester", "2402", "N", "테스터", "00156"))
                .thenReturn(ButtonAuthDto.builder().commBtnAuthYn(true).inputAuthYn(true).updateAuthYn(true).build());

        assertThatThrownBy(() -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("과거 일자");
    }

    @Test
    void allowsMutationOnToday() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/assetmanagement/ja030a/save");
        request.addHeader(PastDateMutationLockService.HEADER_PGM_NO, "00156");
        request.addHeader(PastDateMutationLockService.HEADER_FILTER_YMD, "2026-12-17");

        when(buttonAuthService.getButtonAuth("tester", "2402", "N", "테스터", "00156"))
                .thenReturn(ButtonAuthDto.builder().commBtnAuthYn(true).inputAuthYn(true).updateAuthYn(true).build());

        assertThatCode(() -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()))
                .doesNotThrowAnyException();
    }

    @Test
    void blocksMutationWhenRangeFilterFYmdIsInThePast() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/reportmanagement/ja060a/save");
        request.addHeader(PastDateMutationLockService.HEADER_PGM_ID, "W_JA060A");
        request.addHeader(PastDateMutationLockService.HEADER_FILTER_FYMD, "2026-12-16");
        request.addHeader(PastDateMutationLockService.HEADER_FILTER_TYMD, "2026-12-17");

        when(menuService.getMenuByPgmId("W_JA060A"))
                .thenReturn(MenuDto.builder().pgmNo("01010").build());
        when(buttonAuthService.getButtonAuth("tester", "2402", "N", "테스터", "01010"))
                .thenReturn(ButtonAuthDto.builder().commBtnAuthYn(true).inputAuthYn(true).updateAuthYn(true).build());

        assertThatThrownBy(() -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("2026-12-16");
    }

    @Test
    void allowsMutationWhenInsertButtonAuthIsDisabled() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/assetmanagement/ja030a/save");
        request.addHeader(PastDateMutationLockService.HEADER_PGM_NO, "00156");
        request.addHeader(PastDateMutationLockService.HEADER_FILTER_YMD, "2020-01-01");

        when(buttonAuthService.getButtonAuth("tester", "2402", "N", "테스터", "00156"))
                .thenReturn(ButtonAuthDto.builder().commBtnAuthYn(true).inputAuthYn(false).updateAuthYn(true).build());

        assertThatCode(() -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()))
                .doesNotThrowAnyException();
    }

    @Test
    void allowsMutationWhenNoDateFilterExists() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/codemanagement/ja990a/save");
        request.addHeader(PastDateMutationLockService.HEADER_PGM_NO, "00316");

        assertThatCode(() -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()))
                .doesNotThrowAnyException();

        verify(buttonAuthService, never()).getButtonAuth(anyString(), anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void skipsGetAndReadOnlyPostEndpoints() {
        MockHttpServletRequest getReq = new MockHttpServletRequest("GET", "/api/assetmanagement/ja030a/master");
        getReq.addHeader(PastDateMutationLockService.HEADER_PGM_NO, "00156");
        getReq.addHeader(PastDateMutationLockService.HEADER_FILTER_YMD, "2020-01-01");

        MockHttpServletRequest exportReq = new MockHttpServletRequest("POST", "/api/ledgerinquiry/ja015d/export-text");
        exportReq.addHeader(PastDateMutationLockService.HEADER_PGM_NO, "00051");
        exportReq.addHeader(PastDateMutationLockService.HEADER_FILTER_YMD, "2020-01-01");

        assertThat(interceptor.preHandle(getReq, new MockHttpServletResponse(), new Object())).isTrue();
        assertThat(interceptor.preHandle(exportReq, new MockHttpServletResponse(), new Object())).isTrue();
        verify(buttonAuthService, never()).getButtonAuth(anyString(), anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void allowsMutationForExemptHistoryScreenEvenWithOneMonthOldYmd() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/systemmanagement/w-history/save");
        request.addHeader(PastDateMutationLockService.HEADER_PGM_NO, "00095");
        request.addHeader(PastDateMutationLockService.HEADER_PGM_ID, "W_HISTORY");
        request.addHeader(PastDateMutationLockService.HEADER_FILTER_YMD, "2026-11-17");

        assertThatCode(() -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()))
                .doesNotThrowAnyException();
        verify(buttonAuthService, never()).getButtonAuth(anyString(), anyString(), anyString(), anyString(), anyString());
    }
}
