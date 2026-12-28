package com.kfp.aams.domain.internalcontrol.controller;

import com.kfp.aams.common.service.ButtonAuthService;
import com.kfp.aams.domain.internalcontrol.service.ControlWindowService;
import com.kfp.aams.security.UserPrincipal;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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
@RequiredArgsConstructor
@RequestMapping("/api/internalcontrol/attachment/{id:w_ibs22[gi](?:_approval)?}")
public class ControlFileController {
    private final ControlWindowService windows;
    private final ButtonAuthService buttons;
    private final JdbcTemplate jdbc;

    private record Attachment(String corp,String date,String dept,String no,String column,String name,String suffix,boolean pdf) {
        String key(String filename) { return pdf ? filename+suffix : suffix; }
    }

    // Resolve the file from the same permission-filtered rows as the grid. Never accept a BLOB key from the browser.
    private Attachment resolve(String id,Map<String,String> p,UserPrincipal user,String action) {
        var c=windows.context(id,p.get("corpGr"),user);
        boolean pdf=id.startsWith("w_ibs22i");
        String slot=p.getOrDefault("slot","");
        if (!slot.matches(pdf?"[123]":"[12345]")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (action!=null) {
            if (id.endsWith("_approval") || c.menu()==null) throw new AccessDeniedException("조회 전용입니다.");
            var auth=buttons.getButtonAuth(c.user(),c.corp(),user.getAdminYn(),user.getUserNm(),c.menu().getPgmNo());
            if (auth==null || !auth.isCommBtnAuthYn() || !auth.isUpdateAuthYn() ||
                    ("remove".equals(action) && !auth.isDeleteAuthYn())) throw new AccessDeniedException("첨부 권한이 없습니다.");
        }
        String day=pdf?p.getOrDefault("ym","")+"01":p.getOrDefault("ymd","");
        if (!day.matches("[0-9]{8}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        String col="check_file"+slot;
        for (Object item:(List<?>)windows.retrieve(c,p).get("rows")) {
            Map<?,?> row=(Map<?,?>)item;
            if (id.equals("w_ibs22g_approval") &&
                    !Objects.toString(row.get("check_ymd"),"").replaceAll("[^0-9]","").startsWith(day)) continue;
            String no=Objects.toString(row.get("check_no"),"");
            String dept=Objects.toString(row.get("check_buseo"),"");
            if (!no.equals(p.get("no")) || !dept.equals(p.get("deptKey"))) continue;
            String name=Objects.toString(row.get(col),"");
            String index=Objects.toString(row.get("file_no"),"");
            if (pdf && index.isEmpty()) index=switch(Objects.toString(row.get("inner_gr"),"")){
                case "9901" -> "1"; case "9902" -> "2"; case "9903" -> "3";
                default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            };
            String suffix=pdf?"||"+day.substring(0,6)+index+slot:day+no+slot;
            if (!pdf && !name.isEmpty() && !name.equals(suffix)) throw new ResponseStatusException(HttpStatus.CONFLICT);
            return new Attachment(c.corp(),day,dept,no,col,name,suffix,pdf);
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    @GetMapping
    public ResponseEntity<byte[]> read(@PathVariable String id,@RequestParam Map<String,String> params,
                                       @AuthenticationPrincipal UserPrincipal user) {
        var a=resolve(id,params,user,null);
        if (a.name.isBlank()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return jdbc.query("SELECT data,check_ext FROM inner_file WHERE corp_gr=? AND check_file=?",rs->{
            if (!rs.next()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            byte[] bytes=rs.getBytes(1);
            String extension=Objects.toString(rs.getString(2),"");
            if (bytes==null || rs.next()) throw new ResponseStatusException(HttpStatus.CONFLICT);
            boolean pdf=bytes.length>=5 && bytes[0]=='%' && bytes[1]=='P' && bytes[2]=='D' && bytes[3]=='F' && bytes[4]=='-';
            return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                    .contentType(pdf?MediaType.APPLICATION_PDF:MediaType.APPLICATION_OCTET_STREAM)
                    .header("X-Content-Type-Options","nosniff")
                    .header("X-File-Extension",extension.matches("[.][a-zA-Z0-9]{1,10}")?extension:"")
                    .header("Content-Disposition",pdf?"inline":"attachment").body(bytes);
        },a.corp,a.key(a.name));
    }

    @PostMapping
    @Transactional
    public void change(@PathVariable String id,@RequestParam Map<String,String> params,
                       @RequestParam(required=false) MultipartFile file,@AuthenticationPrincipal UserPrincipal user) throws IOException {
        boolean remove="remove".equals(params.get("action"));
        boolean rename="rename".equals(params.get("action"));
        if (rename && !"w_ibs22i".equals(id)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var a=resolve(id,params,user,remove?"remove":"add");
        if (!remove && !rename && (file==null || file.isEmpty())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        String filename=rename?params.getOrDefault("filename","").trim():remove?a.name:Objects.toString(file.getOriginalFilename(),"");
        if (a.pdf && !remove && (!filename.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")
                || filename.chars().anyMatch(Character::isISOControl) || (rename && filename.length()>50)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (filename.isBlank() || filename.contains("/") || filename.contains((char)92+"") || filename.contains("|"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        String key=a.key(filename);
        String where=" WHERE corp_gr=? AND check_ymd=TO_DATE(?,'YYYYMMDD') AND check_buseo=? AND check_no=? AND conf_sb_cd IS NULL";
        String stamp=a.pdf?",check_dt=SYSDATE":"";
        if (rename) {
            if (a.name.isBlank() || !a.name.equals(params.get("expected")) ||
                    jdbc.update("UPDATE inner_check SET "+a.column+"=?,check_dt=SYSDATE"+where+" AND "+a.column+"=?",
                            filename,a.corp,a.date,a.dept,a.no,a.name)!=1)
                throw new ResponseStatusException(HttpStatus.CONFLICT);
            if (jdbc.update("UPDATE inner_file SET check_file=? WHERE corp_gr=? AND check_file=? "+
                    "AND NOT EXISTS (SELECT 1 FROM inner_file WHERE corp_gr=? AND check_file=?)",
                    key,a.corp,a.key(a.name),a.corp,key)!=1) throw new ResponseStatusException(HttpStatus.CONFLICT);
        } else if (remove) {
            if (!a.name.equals(params.get("expected")) || jdbc.update("UPDATE inner_check SET "+a.column+"=NULL"+stamp+where+
                    " AND "+a.column+"=?",a.corp,a.date,a.dept,a.no,a.name)!=1)
                throw new ResponseStatusException(HttpStatus.CONFLICT);
            if (jdbc.update("DELETE FROM inner_file WHERE corp_gr=? AND check_file=?",a.corp,key)!=1)
                throw new ResponseStatusException(HttpStatus.CONFLICT);
        } else {
            byte[] bytes=file.getBytes();
            String ext=filename.substring(Math.max(0,filename.lastIndexOf('.')));
            if (!ext.matches("[.][a-zA-Z0-9]{1,10}") || a.pdf && (!ext.equalsIgnoreCase(".pdf") ||
                    bytes.length<5 || !new String(bytes,0,5,java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-")))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            if (jdbc.update("UPDATE inner_check SET "+a.column+"=?,check_sb_cd=?"+stamp+where+" AND "+a.column+" IS NULL",
                    a.pdf?filename:key,user.getUserId(),a.corp,a.date,a.dept,a.no)!=1)
                throw new ResponseStatusException(HttpStatus.CONFLICT);
            if (jdbc.update("INSERT INTO inner_file(corp_gr,check_file,check_ext,data) SELECT ?,?,?,? FROM dual "+
                    "WHERE NOT EXISTS (SELECT 1 FROM inner_file WHERE corp_gr=? AND check_file=?)",
                    a.corp,key,ext,bytes,a.corp,key)!=1) throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
    }
}
