package com.kfp.aams.security;

import com.kfp.aams.auth.dto.UserDto;
import com.kfp.aams.common.mapper.WorkDateMapper;
import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.security.interceptor.ViewAccessInterceptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.ModelAndView;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InputDateScreensTests {
    private int lookups;
    private final WorkDateMapper mapper = new WorkDateMapper() {
        public LocalDate selectInputDate(String group) {
            lookups++;
            return "2402".equals(group) ? LocalDate.of(2026, 12, 10) : null;
        }
        public String selectWorkDate(String group) { throw new AssertionError(); }
        public String selectWorkDateFor2402Junyong(String group) { throw new AssertionError(); }
        public String selectJunyongDate(String group) { throw new AssertionError(); }
        public String selectGijungaDate(String group) { throw new AssertionError(); }
        public List<String> selectHolidays(String nation) { throw new AssertionError(); }
    };
    private final WorkDateService dates = new WorkDateService(mapper);
    private final ViewAccessInterceptor views = new ViewAccessInterceptor(null, dates);
    private final LocalDate cutoff = LocalDate.of(2026, 12, 10);

    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    @Test void weeklyRunAndCashUseCompanyDate() {
        for (String name : List.of("codemanagement/w_weekly", "common/w_run", "dailyadvisory/w_shm0hj")) {
            var view = new ModelAndView("views/" + name, "corpGr", "2402");
            views.postHandle(null, null, null, view);
            assertEquals("2026-12-10", view.getModel().get("pbEditFrom"));
        }
        for (String uri : List.of("/api/codemanagement/weekly/save", "/api/shm0hj/save",
                "/api/shm0hj/generate-interest", "/api/common/run/execute-step", "/api/daily/run/execute-step")) {
            assertTrue(InputDateScreens.appliesToApi(uri));
        }
        assertFalse(InputDateScreens.appliesToView("views/ledgerinquiry/w_ja015c"));
    }

    @Test void businessDateIsInclusiveAcrossViewsAndWrites() {
        var view = new ModelAndView("views/usportfoliomodel/w_ja032e_call", "corpGr", "2402");
        views.postHandle(null, null, null, view);
        assertEquals("2026-12-10", view.getModel().get("pbEditFrom"));
        assertTrue(InputDateScreens.appliesToApi("/api/usportfoliomodel/ja032e-call/create-orders"));
        assertFalse(InputDateScreens.appliesToView("views/systemmanagement/w_notice_file"));
        assertFalse(InputDateScreens.appliesToView("views/differentialprofit/w_szze170"));
        assertFalse(InputDateScreens.appliesToApi("/api/assetmanagement/ja030a/save"));
        assertThrows(IllegalArgumentException.class, () -> dates.requireInputDate("2402", "20261209"));
        dates.requireInputDate("2402", "2026.12.10");
        dates.requireInputDate("2402", cutoff.plusDays(1));
        assertThrows(IllegalArgumentException.class, () -> dates.requireInputDate("other", cutoff));
        assertThrows(IllegalArgumentException.class, () ->
                dates.requireRowDates("2402", List.of("20261211", "20261209"), value -> value));
        WorkDateService.checkRowDate("20261210", "2026-12-10");
        assertThrows(IllegalArgumentException.class, () -> WorkDateService.checkRowDate("20261210", "20261209"));
    }

    @Test void adminIsExemptOnlyFromTheCutoff() {
        var principal = new UserPrincipal(UserDto.builder().userId("admin").adminYn("Y").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
        var view = new ModelAndView("views/foreignassetmanagement/w_ja035h", "corpGr", "2402");
        views.postHandle(null, null, null, view);
        assertEquals("admin", view.getModel().get("pbEditFrom"));
        dates.requireInputDate("2402", cutoff.minusYears(1));
        assertThrows(IllegalArgumentException.class, () -> dates.requireInputDate("2402", ""));
        assertEquals(0, lookups);
    }
}
