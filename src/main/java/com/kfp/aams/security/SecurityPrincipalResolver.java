package com.kfp.aams.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityPrincipalResolver {

    public static boolean isAdmin() {
        UserPrincipal principal = getPrincipal();
        return principal != null && "Y".equalsIgnoreCase(principal.getAdminYn());
    }

    private SecurityPrincipalResolver() {
    }

    static UserPrincipal getPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            return principal;
        }
        return null;
    }
}
