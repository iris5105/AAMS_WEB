package com.kfp.aams.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;
import java.util.Locale;

/**
 * 과거 일자(오늘 이전) 필터 기준일에 대한 데이터 변조 API 요청을 서버 단에서 차단하는 MVC 인터셉터.
 * - 대상: /api/** 하위 변조 HTTP 메서드(POST/PUT/PATCH/DELETE)
 * - 제외: 인증(/api/auth/**), 공통(/api/common/**), 읽기 전용 미리보기·내보내기·검증 엔드포인트
 */
@Component
@RequiredArgsConstructor
public class PastDateMutationLockInterceptor implements HandlerInterceptor {

    private static final List<String> READ_ONLY_POST_SUFFIXES = List.of(
            "/preview",
            "/preview-sql",
            "/export",
            "/export-text",
            "/excel",
            "/validate-sql",
            "/report-key"
    );

    private final PastDateMutationLockService pastDateMutationLockService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!isMutationApiRequest(request)) {
            return true;
        }

        pastDateMutationLockService.assertMutationAllowed(
                SecurityPrincipalResolver.getPrincipal(), request);
        return true;
    }

    private boolean isMutationApiRequest(HttpServletRequest request) {
        if (request == null) {
            return false;
        }
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath() == null ? "" : request.getContextPath();
        if (uri == null || !uri.startsWith(contextPath + "/api/")) {
            return false;
        }
        if (uri.startsWith(contextPath + "/api/auth/")
                || uri.startsWith(contextPath + "/api/common/")) {
            return false;
        }

        String method = request.getMethod();
        boolean isMutationMethod = HttpMethod.POST.matches(method)
                || HttpMethod.PUT.matches(method)
                || HttpMethod.PATCH.matches(method)
                || HttpMethod.DELETE.matches(method);
        if (!isMutationMethod) {
            return false;
        }

        String lowerUri = uri.toLowerCase(Locale.ROOT);
        for (String suffix : READ_ONLY_POST_SUFFIXES) {
            if (lowerUri.endsWith(suffix)) {
                return false;
            }
        }
        return true;
    }
}
