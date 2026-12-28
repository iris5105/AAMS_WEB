package com.kfp.aams.domain.internalcontrol.controller;

import com.kfp.aams.common.service.ButtonAuthService;
import com.kfp.aams.domain.internalcontrol.controller.CompCheckFileController.Entry;
import com.kfp.aams.domain.internalcontrol.service.ControlWindowService;
import com.kfp.aams.security.UserPrincipal;
import java.io.IOException;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/internalcontrol/inspection-files")
@RequiredArgsConstructor
public class InspectionFileController {
    private final ControlWindowService windows;
    private final ButtonAuthService buttons;
    private final JdbcTemplate jdbc;
    private static final String OWNER=" WHERE corp_gr=? AND bs_cd=? AND check_ym=? AND start_ym=? AND gr=? AND gr_seq=?";

    public record Item(String corpGr,String bs_cd,String ym,String start_ym,String gr,String gr_seq) {}

    private String resolve(Item item,Map<String,String> params,UserPrincipal user,boolean write,boolean delete) {
        var c=windows.context("w_ibs23b",item.corpGr(),user);
        if (!c.corp().equals(item.corpGr())) throw new AccessDeniedException("회사그룹을 확인하세요.");
        var result=windows.retrieve(c,params);
        if (!(result.get("rows") instanceof List<?> rows) || rows.stream().noneMatch(o->o instanceof Map<?,?> r
                && item.bs_cd()!=null && item.bs_cd().equals(r.get("bs_cd")) && Objects.equals(item.ym(),r.get("check_ym"))
                && Objects.equals(item.start_ym(),r.get("start_ym")) && Objects.equals(item.gr(),r.get("gr"))
                && Objects.equals(item.gr_seq(),r.get("gr_seq"))))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (write) {
            if (!Boolean.TRUE.equals(result.get("allowUpdate")) || c.menu()==null) throw new AccessDeniedException("조회 전용입니다.");
            var auth=buttons.getButtonAuth(c.user(),c.corp(),user.getAdminYn(),user.getUserNm(),c.menu().getPgmNo());
            if (auth==null || !auth.isCommBtnAuthYn() || !auth.isUpdateAuthYn() || delete && !auth.isDeleteAuthYn())
                throw new AccessDeniedException("첨부 권한이 없습니다.");
        }
        var keys=jdbc.query("SELECT file_key FROM ic_check"+OWNER+
                (write?" AND conf_sb_cd IS NULL AND conf_ymd IS NULL FOR UPDATE":""),
                (rs,n)->rs.getString(1),c.corp(),item.bs_cd(),item.ym(),item.start_ym(),item.gr(),item.gr_seq());
        if (keys.size()!=1) throw new ResponseStatusException(HttpStatus.CONFLICT);
        return keys.getFirst();
    }

    @GetMapping("/division")
    public List<Entry> divisionList(@RequestParam Map<String,String> params,@AuthenticationPrincipal UserPrincipal user) {
        var c=windows.context("w_ibs23e",params.get("corpGr"),user);
        return new PopupFiles(jdbc).entries(c.corp(),windows.divisionFileKey(c,params));
    }

    @GetMapping("/division/download")
    public ResponseEntity<byte[]> divisionDownload(@RequestParam Map<String,String> params,@RequestParam long fileSeq,
                                                    @AuthenticationPrincipal UserPrincipal user) {
        var c=windows.context("w_ibs23e",params.get("corpGr"),user);
        return new PopupFiles(jdbc).download(c.corp(),windows.divisionFileKey(c,params),fileSeq);
    }

    @GetMapping("/approval")
    public List<Entry> approvalList(@RequestParam Map<String,String> params,@AuthenticationPrincipal UserPrincipal user) {
        var c=windows.context("w_ibs23d",params.get("corpGr"),user);
        return new PopupFiles(jdbc).entries(c.corp(),windows.approvalFileKey(c,params));
    }

    @GetMapping("/approval/download")
    public ResponseEntity<byte[]> approvalDownload(@RequestParam Map<String,String> params,@RequestParam long fileSeq,
                                                    @AuthenticationPrincipal UserPrincipal user) {
        var c=windows.context("w_ibs23d",params.get("corpGr"),user);
        return new PopupFiles(jdbc).download(c.corp(),windows.approvalFileKey(c,params),fileSeq);
    }

    @GetMapping
    public List<Entry> list(@ModelAttribute Item item,@RequestParam Map<String,String> params,
                            @AuthenticationPrincipal UserPrincipal user) {
        return new PopupFiles(jdbc).entries(item.corpGr(),resolve(item,params,user,false,false));
    }

    @GetMapping("/download")
    public ResponseEntity<byte[]> download(@ModelAttribute Item item,@RequestParam Map<String,String> params,
            @RequestParam long fileSeq,@AuthenticationPrincipal UserPrincipal user) {
        return new PopupFiles(jdbc).download(item.corpGr(),resolve(item,params,user,false,false),fileSeq);
    }

    @PostMapping
    @Transactional(rollbackFor=Exception.class)
    public List<Entry> change(@ModelAttribute Item item,@RequestParam Map<String,String> params,
            @AuthenticationPrincipal UserPrincipal user,@RequestParam(required=false) Long remove,
            @RequestParam(required=false) List<MultipartFile> files) throws IOException {
        var storage=new PopupFiles(jdbc);
        String key=storage.change(item.corpGr(),resolve(item,params,user,true,remove!=null),remove,files);
        var entries=storage.entries(item.corpGr(),key);
        if (jdbc.update("UPDATE ic_check SET file_key=?,file_count=?"+OWNER,key,entries.size(),item.corpGr(),
                item.bs_cd(),item.ym(),item.start_ym(),item.gr(),item.gr_seq())!=1)
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        return entries;
    }
}
