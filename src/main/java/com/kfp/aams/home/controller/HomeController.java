package com.kfp.aams.home.controller;

import com.kfp.aams.home.dto.*;
import com.kfp.aams.menu.dto.*;
import com.kfp.aams.security.UserPrincipal;
import com.kfp.aams.home.service.HomeService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.security.crypto.CryptoProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final HomeService homeService;
    private final MenuService menuService;
    private final WorkDateService workDateService;
    private final CryptoProperties cryptoProperties;

    @GetMapping("/")
    public String homePage(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr,
            Model model) {

        if (principal == null || principal.getUserId() == null) {
            return "redirect:/login";
        }

        String corpGr = resolveCorpGr(principal, paramCorpGr);
        String userId = resolveUserId(principal);
        String userNm = resolveUserNm(principal);
        String lastConnect = principal.getLastConnect();

        String today = java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));

        List<MenuDto> topMenuList = menuService.getTopMenuList(userId, userNm);
        String activePgmNo = (topMenuList != null && !topMenuList.isEmpty()) ? topMenuList.get(0).getPgmNo() : "00804";
        List<MenuDto> sideMenuList = menuService.getSideMenuList(activePgmNo, userId, userNm);

        // 파워빌더 SZX0AA.HYUN_YMD 기준 작업일자 연동 (Zero-LocalDate-Now 원칙)
        String workDate = workDateService.getWorkDateOrDefault(corpGr);
        String junyongDate = workDateService.getJunyongDateOrDefault(corpGr);

        String tokenCorpGr = (principal != null && principal.getCorpGr() != null) ? principal.getCorpGr().trim() : "";
        model.addAttribute("tokenCorpGr", tokenCorpGr);
        model.addAttribute("corpGr", corpGr);
        model.addAttribute("companyName", principal.getCompanyName());
        model.addAttribute("userNm", userNm);
        model.addAttribute("userId", userId);
        model.addAttribute("adminYn", principal.getAdminYn() != null ? principal.getAdminYn() : "N");
        model.addAttribute("lastConnect", lastConnect);
        model.addAttribute("today", today);
        model.addAttribute("workDate", workDate);
        model.addAttribute("junyongDate", junyongDate);
        model.addAttribute("topMenuList", topMenuList);
        model.addAttribute("sideMenuList", sideMenuList);
        model.addAttribute("activePgmNo", activePgmNo);
        // 암호화 파이프라인 활성화 여부 및 키 주입 (Dual Fallback: prod 프로파일 또는 Linux 감지)
        boolean encEnabled = cryptoProperties.isEncryptionEnabled();
        model.addAttribute("encryptionEnabled", encEnabled);
        model.addAttribute("encryptionKey", encEnabled ? cryptoProperties.getSecretKey() : "");
        // 카드 데이터는 클라이언트 비동기 REST API(/api/home/...)를 통해 지연 로딩(Lazy Loading)으로 조회
        model.addAttribute("pointColors", homeService.getPointColors());
        return "w_home5";
    }

    @GetMapping({ "/home", "/w_home5" })
    public String redirectToRoot(@RequestParam(name = "corpGr", required = false) String corpGr) {
        if (corpGr != null && !corpGr.isBlank()) {
            return "redirect:/?corpGr=" + corpGr;
        }
        return "redirect:/";
    }

    @GetMapping("/api/common/security-config")
    @ResponseBody
    public Map<String, Object> getSecurityConfig() {
        boolean encEnabled = cryptoProperties.isEncryptionEnabled();
        return Map.of(
                "encryptionEnabled", encEnabled,
                "encryptionKey", encEnabled ? cryptoProperties.getSecretKey() : "",
                "reason", cryptoProperties.getDetectionReason(),
                "os", System.getProperty("os.name", "")
        );
    }

    @GetMapping("/api/home/companies")
    @ResponseBody
    public List<CompanyDto> getCompanies() {
        return homeService.getCompanyList();
    }

    @GetMapping("/api/home/day-tr")
    @ResponseBody
    public List<DayTrDto> getDayTr(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr) {
        return homeService.getDayTrList(resolveCorpGr(principal, paramCorpGr));
    }

    @GetMapping("/api/home/gyul-accounts")
    @ResponseBody
    public List<GyulAccountDto> getGyulAccounts(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr) {
        return homeService.getGyulAccountList(resolveCorpGr(principal, paramCorpGr));
    }

    @GetMapping("/api/home/rate-changes")
    @ResponseBody
    public List<RateChangeDto> getRateChanges(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr) {
        return homeService.getRateChangeList(resolveCorpGr(principal, paramCorpGr));
    }

    @GetMapping("/api/home/public-stocks")
    @ResponseBody
    public List<PublicStockDto> getPublicStocks(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr) {
        return homeService.getPublicStockList(resolveCorpGr(principal, paramCorpGr));
    }

    @GetMapping("/api/home/subscriptions")
    @ResponseBody
    public List<SubscriptionDto> getSubscriptions(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr) {
        return homeService.getSubscriptionList(resolveCorpGr(principal, paramCorpGr));
    }

    @GetMapping("/api/home/proposals")
    @ResponseBody
    public List<ProposalDto> getProposals(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr) {
        return homeService.getProposalList(resolveCorpGr(principal, paramCorpGr));
    }

    @GetMapping("/api/home/notices")
    @ResponseBody
    public List<NoticeDto> getNotices(@AuthenticationPrincipal UserPrincipal principal) {
        return homeService.getNoticeList(resolveUserId(principal));
    }

    @GetMapping("/api/home/chart-data")
    @ResponseBody
    public List<ChtDataDto> getChartData(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr,
            @RequestParam(name = "ymd", required = false) String ymd) {
        return homeService.getChtDataList(resolveCorpGr(principal, paramCorpGr), ymd);
    }

    private String resolveCorpGr(UserPrincipal principal, String paramCorpGr) {
        if (paramCorpGr != null && !paramCorpGr.isBlank()) {
            return paramCorpGr;
        }
        if (principal != null) {
            return principal.getCorpGr();
        }
        return null;
    }

    private String resolveUserId(UserPrincipal principal) {
        if (principal != null && principal.getUserId() != null) {
            return principal.getUserId();
        }
        return "ADMIN";
    }

    private String resolveUserNm(UserPrincipal principal) {
        if (principal != null && principal.getUserNm() != null) {
            return principal.getUserNm();
        }
        return null;
    }
}
