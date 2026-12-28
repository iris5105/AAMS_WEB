package com.kfp.aams.domain.internalcontrol.controller;

import com.kfp.aams.common.service.ButtonAuthService;
import com.kfp.aams.domain.internalcontrol.service.ControlWindowService;
import com.kfp.aams.security.UserPrincipal;
import java.io.*;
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
@RequestMapping("/api/internalcontrol/comp-check-files")
@RequiredArgsConstructor
public class CompCheckFileController {
    private final ControlWindowService windows;
    private final ButtonAuthService buttons;
    private final JdbcTemplate jdbc;
    private static final String OWNER = " FROM comp_check WHERE corp_gr=? AND comp_ck=? AND title=? AND seq=?";


    public record Item(String corpGr, String compCk, String title, long seq) {}
    public record Entry(long seq, String name, String created, long size) {}

    private String resolve(Item item, UserPrincipal user, boolean write, boolean delete) {
        var c = windows.context("w_comp_check_inp",item.corpGr(),user);
        if (!c.corp().equals(item.corpGr())) throw new AccessDeniedException("회사그룹을 확인하세요.");
        if (write) {
            if (c.menu()==null || !windows.canEdit(c)) throw new AccessDeniedException("저장 권한이 없습니다.");
            var auth = buttons.getButtonAuth(c.user(),c.corp(),user.getAdminYn(),user.getUserNm(),c.menu().getPgmNo());
            if (auth==null || !auth.isCommBtnAuthYn() || !auth.isUpdateAuthYn() || (delete && !auth.isDeleteAuthYn()))
                throw new AccessDeniedException("저장 권한이 없습니다.");
        }
        var keys = jdbc.query("SELECT file_key" + OWNER + (write ? " FOR UPDATE" : ""),
                (rs,n)->rs.getString(1),item.corpGr(),item.compCk(),item.title(),item.seq());
        if (keys.size()!=1) throw new ResponseStatusException(HttpStatus.CONFLICT);
        return keys.getFirst();
    }

    @GetMapping
    public List<Entry> list(@ModelAttribute Item item, @AuthenticationPrincipal UserPrincipal user) {
        return new PopupFiles(jdbc).entries(item.corpGr(),resolve(item,user,false,false));
    }

    @PostMapping
    @Transactional(rollbackFor=Exception.class)
    public List<Entry> change(@ModelAttribute Item item, @AuthenticationPrincipal UserPrincipal user,
                              @RequestParam(required=false) Long remove,
                              @RequestParam(required=false) List<MultipartFile> files) throws IOException {
        String key=resolve(item,user,true,remove!=null);
        var storage=new PopupFiles(jdbc);
        key=storage.change(item.corpGr(),key,remove,files);
        var result=storage.entries(item.corpGr(),key);
        if (jdbc.update("UPDATE comp_check SET file_key=?,file_count=? WHERE corp_gr=? AND comp_ck=? AND title=? AND seq=?",
                key,result.size(),item.corpGr(),item.compCk(),item.title(),item.seq())!=1) throw new ResponseStatusException(HttpStatus.CONFLICT);
        return result;
    }

    @GetMapping("/download")
    public ResponseEntity<byte[]> download(@ModelAttribute Item item, @RequestParam long fileSeq,
                                           @AuthenticationPrincipal UserPrincipal user) {
        String key=resolve(item,user,false,false);
        return new PopupFiles(jdbc).download(item.corpGr(),key,fileSeq);
    }
}
