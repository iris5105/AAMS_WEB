package com.kfp.aams.domain.internalcontrol.controller;

import com.kfp.aams.common.dto.ButtonAuthDto;
import com.kfp.aams.common.service.ButtonAuthService;
import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.internalcontrol.dto.Ibs10aDto;
import com.kfp.aams.domain.internalcontrol.mapper.Ibs10aMapper;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.CompanyGroupAuthorizationService;
import com.kfp.aams.security.UserPrincipal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
public class Ibs10aController {
    private static final String API = "/api/internalcontrol/ibs10a";
    private final Ibs10aMapper sql;
    private final WorkDateService dates;
    private final ButtonAuthService buttons;
    private final MenuService menus;
    private final CompanyGroupAuthorizationService companies;

    private ButtonAuthDto access(UserPrincipal user, String corp) {
        var menu = menus.getMenuByPgmId("W_IBS10A");
        if (user == null || menu == null || menu.getPgmNo() == null)
            throw new AccessDeniedException("W_IBS10A 메뉴 권한을 확인하세요.");
        if (corp == null || corp.isBlank()) throw new AccessDeniedException("회사를 선택하세요.");
        companies.assertAuthorized(user, List.of(corp));
        if (!"Y".equalsIgnoreCase(user.getAdminYn())) {
            var allowed = menus.getPermittedPgmSet(user.getUserId(), user.getUserNm());
            if (!allowed.contains("W_IBS10A") && !allowed.contains("IBS10A") && !allowed.contains(menu.getPgmNo()))
                throw new AccessDeniedException("메뉴 권한이 없습니다.");
        }
        var auth = buttons.getButtonAuth(user.getUserId(), corp, user.getAdminYn(),
                user.getUserNm(), menu.getPgmNo());
        if (auth == null || !auth.isCommBtnAuthYn() || !auth.isRetrieveAuthYn())
            throw new AccessDeniedException("조회 권한이 없습니다.");
        return auth;
    }

    @GetMapping({"/views/w_ibs10a", "/views/internalcontrol/w_ibs10a"})
    public String view(@AuthenticationPrincipal UserPrincipal user, Model model) {
        access(user, user == null ? null : user.getCorpGr());
        model.addAttribute("fullpgm2", menus.getMenuByPgmId("W_IBS10A").getFullpgm2());
        model.addAttribute("program", "W_IBS10A");
        model.addAttribute("ymd", dates.getWorkDate(user.getCorpGr()));
        return "views/internalcontrol/w_ibs10a";
    }

    @GetMapping(API + "/list")
    @ResponseBody
    public Map<String,Object> list(@AuthenticationPrincipal UserPrincipal user, @RequestParam LocalDate ymd, @RequestParam String corpGr) {
        var auth = access(user, corpGr);
        return Map.of("rows", sql.list(ymd), "editable",
                auth.isUpdateAuthYn() && dates.canManage(corpGr, ymd));
    }

    @GetMapping(API + "/choices")
    @ResponseBody
    public List<Ibs10aMapper.Choice> choices(@AuthenticationPrincipal UserPrincipal user,
            @RequestParam String corpGr, @RequestParam String field, @RequestParam LocalDate ymd,
            @RequestParam(required=false) String fund, @RequestParam(required=false) LocalDate day) {
        access(user, corpGr);
        return switch (field) {
            case "fundCd" -> sql.funds(ymd, day);
            case "sellCo" -> sql.sellers(fund, day);
            case "sicsYmd" -> sql.days(fund);
            default -> throw new IllegalArgumentException("코드 구분을 확인하세요.");
        };
    }

    public record Changes(String corpGr, LocalDate ymd, List<Ibs10aDto> rows) {}

    @PostMapping(API + "/save")
    @ResponseBody
    @Transactional
    public Map<String,Boolean> save(@AuthenticationPrincipal UserPrincipal user, @RequestBody Changes changes) {
        String corpGr = changes.corpGr();
        var auth = access(user, corpGr);
        if (!auth.isUpdateAuthYn()) throw new AccessDeniedException("저장 권한이 없습니다.");
        dates.requireInputDate(corpGr, changes.ymd());
        for (var row : changes.rows()) {
            String op = row.getRowStatus();
            if (row.getYmd() == null || row.getYmd().isBefore(changes.ymd()))
                throw new IllegalArgumentException("입력일자를 확인하세요.");
            if (!"C".equals(op) && (row.getOriginal() == null || !row.getYmd().equals(row.getOriginal().ymd())))
                throw new IllegalArgumentException("원본 키를 확인하세요.");
            if (!"D".equals(op) && (row.getFundCd() == null || row.getFundCd().isBlank()
                    || row.getSellCo() == null || row.getSellCo().isBlank() || row.getSicsYmd() == null))
                throw new IllegalArgumentException("펀드, 판매사, 발송기준일을 입력하세요.");
            int count = switch (op) {
                case "C" -> {
                    if (!auth.isInputAuthYn() || !row.getYmd().equals(changes.ymd()))
                        throw new AccessDeniedException("입력 권한 또는 입력일자를 확인하세요.");
                    yield sql.insert(row);
                }
                case "U" -> sql.update(row);
                case "D" -> {
                    if (!auth.isDeleteAuthYn()) throw new AccessDeniedException("삭제 권한이 없습니다.");
                    yield sql.delete(row);
                }
                default -> throw new IllegalArgumentException("저장 구분을 확인하세요.");
            };
            if (count != 1) throw new IllegalStateException("이미 인출되었거나 변경된 자료입니다. 다시 조회하세요.");
        }
        return Map.of("success", true);
    }
}
