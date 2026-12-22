package com.kfp.aams.domain.usportfoliomodel.controller;

import com.kfp.aams.common.dto.ButtonAuthDto;
import com.kfp.aams.common.service.ButtonAuthService;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * 개별버튼(서브액션) 및 관리자 권한 검증 헬퍼
 */
@Component
@RequiredArgsConstructor
public class PortfolioActions {

    private final MenuService menuService;
    private final ButtonAuthService buttonAuthService;

    /**
     * 슈퍼관리자(ADMIN_YN = 'Y') 여부 판별
     */
    public static boolean admin(Object principal) {
        return principal instanceof UserPrincipal user
                && user.getAdminYn() != null
                && "Y".equalsIgnoreCase(user.getAdminYn().trim());
    }

    /**
     * 프로그램별 개별버튼 권한(INDIV_BTN_AUTH_YN) 검증
     */
    public boolean allowed(Object principal, String pgmId) {
        if (!(principal instanceof UserPrincipal user) || pgmId == null || pgmId.isBlank()) {
            return false;
        }

        String trimmed = pgmId.trim();
        MenuDto menu = menuService.getMenuByPgmId(trimmed);
        if (menu == null) {
            menu = menuService.getMenuByPgmId(trimmed.toLowerCase(Locale.ROOT));
        }
        if (menu == null) {
            menu = menuService.getMenuByPgmId(trimmed.toUpperCase(Locale.ROOT));
        }
        if (menu == null || menu.getPgmNo() == null || menu.getPgmNo().isBlank()) {
            return false;
        }

        ButtonAuthDto auth = buttonAuthService.getButtonAuth(
                user.getUserId(),
                user.getCorpGr(),
                user.getAdminYn(),
                user.getUserNm(),
                menu.getPgmNo());
        return auth != null && auth.isIndivBtnAuthYn();
    }
}
