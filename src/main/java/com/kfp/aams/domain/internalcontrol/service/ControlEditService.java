package com.kfp.aams.domain.internalcontrol.service;

import com.kfp.aams.common.service.ButtonAuthService;
import com.kfp.aams.domain.internalcontrol.service.ControlWindowService.Context;
import com.kfp.aams.domain.internalcontrol.service.ControlWindowService.Edit;
import com.kfp.aams.security.UserPrincipal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import com.kfp.aams.domain.internalcontrol.entity.Rchk;
import lombok.RequiredArgsConstructor;
import org.apache.ibatis.session.SqlSession;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ControlEditService {
    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager em;

    private static Rchk.Key key(String scale, String resp, String code) {
        if (!("S".equals(scale) || "L".equals(scale)) || resp==null || resp.isBlank() || resp.length()>4
                || code==null || code.isBlank() || code.length()>4)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"책무와 세부항목을 확인하세요.");
        return new Rchk.Key(scale,resp,code);
    }

    private void saveRchk(Change change, boolean insert, boolean delete) {
        var v=change.values();
        String op=change.rowStatus();
        if (!("U".equals(op) || insert && "C".equals(op) || delete && "D".equals(op)))
            throw new AccessDeniedException("작업 권한이 없습니다.");
        if (!"D".equals(op)) {
            for (String field : List.of("rdtl","rdut","rchk_item","rchk_mthd")) {
                int limit="rchk_mthd".equals(field) ? Rchk.METHOD_LENGTH : 800;
                String value=v.get(field);
                if (value!=null && value.length()>limit)
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            }
        }
        Rchk row=null;
        if (!"C".equals(op)) {
            var old=key(v.get("scale"),v.get("oldResp"),v.get("oldCode"));
            row=em.find(Rchk.class,old);
            if (row==null) throw new ResponseStatusException(HttpStatus.CONFLICT);
            if ("D".equals(op)) {
                em.remove(row);
                em.flush();
                return;
            }
            if (!old.equals(key(v.get("scale"),v.get("resp"),v.get("rdtl_cd")))) {
                // PB updatekeyinplace=yes. Preserve references and columns outside the DataWindow.
                em.detach(row);
                int count=em.createNativeQuery("update RCHK set RESP=?1, RDTL_CD=?2 where SCALE=?3 and RESP=?4 and RDTL_CD=?5")
                    .setParameter(1,v.get("resp")).setParameter(2,v.get("rdtl_cd"))
                    .setParameter(3,old.getScale()).setParameter(4,old.getResp()).setParameter(5,old.getRdtlCd())
                    .executeUpdate();
                if (count!=1) throw new ResponseStatusException(HttpStatus.CONFLICT);
                row=em.find(Rchk.class,key(v.get("scale"),v.get("resp"),v.get("rdtl_cd")));
            }
        }
        if (row==null) {
            var id=key(v.get("scale"),v.get("resp"),v.get("rdtl_cd"));
            if (em.find(Rchk.class,id)!=null) throw new ResponseStatusException(HttpStatus.CONFLICT);
            row=new Rchk(id);
            em.persist(row);
        }
        row.setRdtl(v.get("rdtl"));
        row.setRdut(v.get("rdut"));
        row.setRchkItem(v.get("rchk_item"));
        row.setRchkMthd(v.get("rchk_mthd"));
    }
    private static final String NS = "com.kfp.aams.domain.internalcontrol.mapper.ControlEdit.";
    private final ControlWindowService windows;
    private final ButtonAuthService buttons;
    private final SqlSession sql;

    public record Change(String rowStatus, Map<String,String> values) {}

    @Transactional
    public int generate(Context c, UserPrincipal user, String ym, String mode) {
        if (c.menu()==null || c.menu().getPgmNo()==null || c.menu().getPgmNo().isBlank())
            throw new AccessDeniedException("생성 대상 메뉴가 아닙니다.");
        var auth = buttons.getButtonAuth(c.user(),c.corp(),user.getAdminYn(),user.getUserNm(),c.menu().getPgmNo());
        if (auth==null || !auth.isCommBtnAuthYn() || !auth.isUpdateAuthYn() || !auth.isInputAuthYn())
            throw new AccessDeniedException("자료 생성 권한이 없습니다.");
        if (!ym.matches("[0-9]{4}(0[1-9]|1[0-2])"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"대상 월을 확인하세요.");
        var p = new HashMap<String,Object>();
        p.put("corp_gr",c.corp());
        p.put("ym",ym);
        return switch (c.id()) {
            case "w_ibs22a1","w_ibs22a2","w_ibs22a3" -> {
                p.put("ho",c.id().substring(8,9));
                if (mode!=null && !mode.isBlank()) {
                    if (!mode.matches("[0-9]{4}(0[1-9]|1[0-2])"))
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"복사 기준월을 확인하세요.");
                    p.put("sourceYm",mode);
                }
                yield sql.insert(NS+"copyBook",p);
            }
            case "w_ibs22b1","w_ibs22b2","w_ibs22b3" -> {
                if ("w_ibs22b2".equals(c.id()) && !Set.of("1","%").contains(mode))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"생성구분을 확인하세요.");
                p.put("ho",c.id().substring(8,9));
                p.put("mode",mode);
                yield sql.insert(NS+"generateSelfCheck",p);
            }
            case "w_ibs22h" -> sql.insert(NS+"generateSchedule",p);
            case "w_ibs23c" -> {
                sql.insert(NS+"ensureReportBook",p);
                yield sql.insert(NS+"generateDepartmentCheck",p);
            }
            case "w_ibs21d_approval" -> {
                sql.update(NS+"generateBalances",p);
                if (!"Y".equals(p.get("message")))
                    throw new ResponseStatusException(HttpStatus.CONFLICT,"월말잔고 생성 결과를 확인하세요.");
                yield -1;
            }
            default -> throw new AccessDeniedException("자료 생성 대상이 아닙니다.");
        };
    }

    @Transactional
    public String save(Context c, UserPrincipal user, List<Change> changes) {
        String insertedSeq = null;
        Edit spec = windows.edit(c.id());
        if (!windows.canEdit(c) || c.menu()==null || c.menu().getPgmNo()==null || c.menu().getPgmNo().isBlank())
            throw new AccessDeniedException("저장 대상 메뉴가 아닙니다.");
        var auth = buttons.getButtonAuth(c.user(),c.corp(),user.getAdminYn(),user.getUserNm(),c.menu().getPgmNo());
        if (auth==null || !auth.isCommBtnAuthYn() || !auth.isUpdateAuthYn())
            throw new AccessDeniedException("저장 권한이 없습니다.");
        if (c.id().equals("w_icms00c")) {
            for (Change change : changes) saveRchk(change,auth.isInputAuthYn(),auth.isDeleteAuthYn());
            return null;
        }
        if (c.id().equals("w_icms00a") || c.id().equals("w_icms00b")) {
            for (Change change : changes) {
                var values = change.values();
                String parent = values.get("parent"), code = values.get("code"), yn = values.get("yn");
                if (!"U".equals(change.rowStatus()) || parent==null || parent.isBlank() || code==null || code.isBlank()
                        || !("Y".equals(yn) || "N".equals(yn)))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"연결 항목을 확인하세요.");
                var keys = Map.of("corp_gr",c.corp(),"parent",parent,"code",code);
                int count = "Y".equals(yn) ? sql.insert(NS+spec.id()+"_C",keys) : sql.delete(NS+spec.id()+"_D",keys);
                if (count!=1) throw new ResponseStatusException(HttpStatus.CONFLICT,"변경된 항목입니다. 다시 조회하세요.");
            }
            return null;
        }
        Map<String,TreeSet<String>> balances = new HashMap<>();
        var inspections=new HashMap<List<String>,ControlWindowService.InspectionScope>();
        var receiptFrom = c.id().equals("w_ibs20d") ? windows.receiptCutoff(c) : null;
        // Check the tree scope before the first update can close the last pending item.
        if (c.id().equals("w_ibs22g_approval")) {
            var checkedDepartments=new java.util.HashSet<List<String>>();
            for (Change change : changes) {
                var values=change.values();
                String date=Objects.toString(values.get("check_ymd"),"").replaceAll("[^0-9]","");
                String dept=Objects.toString(values.get("check_buseo"),"");
                if (date.length()<8 || dept.isBlank())
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"점검일자와 부서를 확인하세요.");
                date=date.substring(0,8);
                if (checkedDepartments.add(List.of(date,dept)) && !Boolean.TRUE.equals(sql.selectOne(NS+"pendingInspectionDepartment",
                        Map.of("corp_gr",c.corp(),"check_buseo",dept,"check_ymd",date))))
                    throw new ResponseStatusException(HttpStatus.CONFLICT,"미확인 부서 목록을 다시 조회하세요.");
            }
        }
        for (Change change : changes) {
            String op = change.rowStatus();
            boolean crud = spec.mode().equals("crud") || (c.id().equals("w_ibs22c") && "C".equals(op));
            boolean removal = spec.mode().equals("removal");
            if (!(removal ? "D".equals(op) && auth.isDeleteAuthYn() : "U".equals(op) || crud && ("C".equals(op) && auth.isInputAuthYn() || "D".equals(op) && auth.isDeleteAuthYn())))
                throw new AccessDeniedException("행 변경 권한이 없습니다.");
            Map<String,String> row = new HashMap<>(change.values());
            if (c.id().equals("w_ibs20d") && "D".equals(op))
                throw new AccessDeniedException("수익자 정보제공 요청서는 삭제할 수 없습니다.");
            if (c.id().equals("w_ibs20d") && "U".equals(op)) {
                for (String key : List.of("ymd","tr_ymd","fund_cd","panme_nm","suikja_nm","sb_cd")) {
                    String original = row.getOrDefault("orig_"+key,row.get(key));
                    if (original==null || original.isBlank())
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"원본 자료를 확인하세요.");
                    row.put("orig_"+key,original);
                }
                if (c.ownOnly() && !c.user().equals(row.get("orig_sb_cd")))
                    throw new AccessDeniedException("발송자를 확인하세요.");
            }
            if (c.id().matches("w_ibs22a[123]_approval") && !Set.of("Y","N").contains(row.getOrDefault("chk1","")))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"확인구분을 확인하세요.");
            if (c.id().matches("w_ibs22a[123]")) {
                if ("D".equals(op)) row.put("ho_seq",row.getOrDefault("orig_ho_seq",row.get("ho_seq")));
                if (!row.getOrDefault("start_ym","").matches("[0-9]{4}(0[1-9]|1[0-2])")
                        || !Objects.toString(row.get("ho_seq"),"").matches("[0-9]{4}")
                        || row.getOrDefault("ho_next","").length()>4)
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"기준월과 점검 순번을 확인하세요.");
                if ("U".equals(op)) row.putIfAbsent("orig_ho_seq",row.get("ho_seq"));
            }
            if ("w_ibs21j".equals(c.id()) && "D".equals(op))
                throw new AccessDeniedException("매매회전율 평가기준금액은 삭제할 수 없습니다.");
            if ("w_ibs21j".equals(c.id()) && (!row.getOrDefault("yyyy","").matches("[0-9]{4}")
                    || Objects.toString(row.get("bigo"),"").length()>100))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"평가년도와 비고를 확인하세요.");
            boolean info="w_ibs20c".equals(c.id());
            if (info && !"C".equals(op)) {
                for (String key : List.of("seq","ymd","sb_cd")) {
                    String original=row.getOrDefault("orig_"+key,row.get(key));
                    if (original==null || original.isBlank())
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"원본 등록 정보를 확인하세요.");
                    row.put("orig_"+key,original);
                    if ("D".equals(op)) row.put(key,original);
                }
                if (c.ownOnly() && !c.manager() && !c.user().equals(row.get("orig_sb_cd")))
                    throw new AccessDeniedException("등록사원을 확인하세요.");
            }
            if (info && "D".equals(op) && !c.admin())
                throw new AccessDeniedException("관리자만 삭제할 수 있습니다.");
            if (c.id().matches("w_ibs20[bcd]|w_ibs20b_comp|w_ibs21b|w_ibs21f2?") && (row.get("sb_cd")==null || row.get("sb_cd").isBlank()
                    || "%".equals(row.get("sb_cd")))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"사원을 선택하세요.");
            row.put("corp_gr",c.corp());
            if (c.id().equals("w_ibs22g_approval") && Objects.toString(row.get("conf_answer"),"").length()>4000)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"점검미비 상세내용은 4000자까지 입력하세요.");
            if (c.id().equals("w_ibs22f") && "department".equals(row.get("recordType"))) {
                for (String key : List.of("inner_gr","check_buseo")) {
                    int limit=key.equals("inner_gr") ? 4 : 5;
                    String value=row.getOrDefault(key,"");
                    String original=row.getOrDefault("orig_"+key,"");
                    if (value.isBlank() || value.length()>limit ||
                            (!"C".equals(op) && (original.isBlank() || original.length()>limit)))
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"점검그룹과 점검부서를 확인하세요.");
                }
                int count=switch (op) {
                    case "C" -> sql.insert(NS+"d_ibs22f_2_C",row);
                    case "D" -> sql.delete(NS+"d_ibs22f_2_D",row);
                    default -> sql.update(NS+"d_ibs22f_2_U",row);
                };
                if (count!=1) throw new ResponseStatusException(HttpStatus.CONFLICT,"점검부서를 다시 조회하세요.");
                continue;
            }
            row.put("user",c.user());
            row.put("workDate",c.workDate());
            row.put("allowProvided",c.manager() || Set.of("admin","221","256").contains(c.user()) ? "Y":"N");
            if (c.id().equals("w_ibs20b_approval") && (!List.of("1","2").contains(row.getOrDefault("tr_form",""))
                    || !List.of("S","R").contains(row.getOrDefault("tr_gu",""))
                    || !row.getOrDefault("seq","").matches("[0-9]+")))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"신청 서식, 제공·수령 구분과 순번을 확인하세요.");
            boolean compliance="w_ibs20b_comp".equals(c.id());
            if (compliance && "D".equals(op))
                throw new AccessDeniedException("컴플라이언스 점검 화면에서는 삭제할 수 없습니다.");
            if (compliance || c.id().equals("w_ibs20b")) {
                row.put("benefitManager",!compliance && c.manager() ? "Y" : "N");
                if (!"C".equals(op)) {
                    for (String key : List.of("tr_gu","tr_ymd","seq")) {
                        String original=row.getOrDefault("orig_"+key,row.get(key));
                        if (original==null || original.isBlank())
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"원본 신청 정보를 확인하세요.");
                        row.put("orig_"+key,original);
                        if ("D".equals(op)) row.put(key,original);
                    }
                }
                if (!List.of("1","2").contains(row.getOrDefault("tr_form",""))
                        || !List.of("S","R").contains(row.getOrDefault("tr_gu",""))
                        || (!(compliance && "C".equals(op) && row.getOrDefault("seq","").isBlank())
                            && !row.getOrDefault("seq","").matches("[0-9]+"))
                        || !row.getOrDefault("tr_value","").matches("(-?[0-9]+)?"))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"서식, 구분, 순번과 경제적가치를 확인하세요.");
            }
            if (c.id().equals("w_ibs21f_approval")) {
                if (!row.containsKey("orig_conf_ymd") || !row.containsKey("orig_conf_gb") || !row.containsKey("orig_bigo")
                        || row.getOrDefault("bigo","").length()>500)
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"원본 승인 내역과 비고를 확인하세요.");
                // The displayed timestamp is provisional. Match the original Oracle timestamp on save.
                String original=row.get("orig_conf_ymd");
                if (original.isBlank()) row.remove("conf_ymd");
                else row.put("conf_ymd",original);
            }
            if (c.id().equals("w_ibs21b_approval")) {
                if (!List.of("0","1").contains(row.getOrDefault("orig_hsj",""))
                        || !row.containsKey("orig_bigo") || row.getOrDefault("bigo","").length()>500)
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"승인 상태와 비고를 확인하세요.");
            }
            if (c.id().equals("w_ibs10k_approval")) {
                row.putIfAbsent("orig_ymd",row.get("ymd"));
                row.putIfAbsent("orig_conf","1".equals(row.get("conf")) ? "0" : "1");
                if (row.get("orig_ymd")==null || row.get("orig_ymd").isBlank()
                        || !Set.of("0","1").contains(row.get("orig_conf")))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"원본 회의일시와 확인 상태를 확인하세요.");
                row.put("canRevise",Set.of("admin","221","256").contains(c.user()) ? "Y" : "N");
            }
            if (c.id().equals("w_ibs10k")) {
                row.put("sb_cd",c.user());
                if (!"C".equals(op)) {
                    String original = row.getOrDefault("orig_ymd",row.get("ymd"));
                    if (original==null || original.isBlank())
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"원본 회의일시를 확인하세요.");
                    row.put("orig_ymd",original);
                    if ("D".equals(op)) row.put("ymd",original);
                }
            }
            if ((c.ownOnly() && !(info && c.manager()) && !Set.of("w_ibs23b","w_ibs22g").contains(c.id())) || c.id().equals("w_ibs22d")) {
                if (!c.user().equals(row.get("sb_cd"))) throw new AccessDeniedException("사원번호를 확인하세요.");
            }
            if (c.id().startsWith("w_ibs22a")) row.put("ho",c.id().substring(8,9));
            if (c.id().equals("w_ibs23a")) {
                if (!"C".equals(op)) {
                    for (String key : List.of("gr","gr_seq","start_ym")) {
                        String original=row.getOrDefault("orig_"+key,row.get(key));
                        if (original==null || original.isBlank())
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"원본 점검항목을 확인하세요.");
                        row.put("orig_"+key,original);
                        if ("D".equals(op)) row.put(key,original);
                    }
                }
                if (Set.of("99","9999").contains(row.getOrDefault("gr",""))
                        || Set.of("99","9999").contains(row.getOrDefault("orig_gr","")))
                    throw new AccessDeniedException("점검 그룹을 확인하세요.");
                if (!"D".equals(op)) {
                    if (!row.getOrDefault("start_ym","").matches("[0-9]{4}(0[1-9]|1[0-2])")
                            || !Set.of("","1","2").contains(row.getOrDefault("jugi","")))
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"적용 시작년월과 점검주기를 확인하세요.");
                    for (var limit:Map.of("gr",3,"gr_seq",4,"ic_naye",2000,"check_role",1000,"check_snm",100).entrySet())
                        if (row.getOrDefault(limit.getKey(),"").length()>limit.getValue())
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"입력 가능한 길이를 초과했습니다.");
                }
            }
            if (c.id().equals("w_ibs22c")) {
                row.put("ho","1");
                row.put("ho_seq","9999");
                if (!row.getOrDefault("check_ym","").matches("[0-9]{4}(0[1-9]|1[0-2])")
                        || !Set.of("","Y","N").contains(row.getOrDefault("answer","")))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"점검대상월과 동의 여부를 확인하세요.");
                for (var limit : Map.of("e_mail",80,"tel_no",80,"sns_id",200,"hts_acct",400).entrySet())
                    if (row.getOrDefault(limit.getKey(),"").length()>limit.getValue())
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"입력 가능한 길이를 초과했습니다.");
            }
            if (spec.mode().equals("questionnaire")) {
                String answer = row.getOrDefault("answer","");
                if (!Set.of("","Y","N","C").contains(answer) || ("C".equals(answer) && c.id().equals("w_ibs22e")))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"답변을 확인하세요.");
                row.put("dept",c.dept());
                if (c.id().equals("w_ibs23b")) {
                    String inspector=row.getOrDefault("inspector",c.user());
                    String month=row.getOrDefault("check_ym","");
                    var scope=inspections.computeIfAbsent(List.of(inspector,month),
                            k->windows.inspectionScope(c,inspector,month));
                    if (scope.viewer() || !scope.staff().equals(inspector))
                        throw new AccessDeniedException("점검자 권한을 확인하세요.");
                    row.put("dept",scope.departments().getFirst());
                    row.put("user",scope.staff());
                    if (row.getOrDefault("answer_detail","").length()>2000)
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"답변 상세내역은 2000자까지 입력하세요.");
                    if ("99".equals(row.get("gr"))) {
                        if (!"9999".equals(row.get("gr_seq")) || !Set.of("","Y").contains(answer)
                                || !windows.inspectionLeaders(c.corp(),row.getOrDefault("bs_cd","")).contains(scope.staff()))
                            throw new AccessDeniedException("부서 확인자 권한이 없습니다.");
                    } else if ("9999".equals(row.get("gr_seq"))) {
                        throw new AccessDeniedException("점검항목을 확인하세요.");
                    }
                }
                row.put("skip","12632256".equals(row.get("hangmok_color")) ? "Y" : "N");
            } else if (spec.mode().equals("inspection")) {
                if (!"1".equals(row.get("check_pass"))) continue;
                if (Objects.toString(row.get("check_answer"),"").length()>4000)
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"점검미비 상세내용은 4000자까지 입력하세요.");
                int checked = 0;
                for (String field : List.of("check_none","check_ok","check_conf")) {
                    if ("1".equals(row.get(field))) checked++;
                    else row.put(field,"0");
                }
                if (checked!=1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"점검 결과를 하나 선택하세요.");
            } else if (!crud && !removal && !c.id().equals("w_ibs22c")) {
                String flag = spec.allowed().getFirst();
                if (!(Set.of("hsj","conf","conf_check").contains(flag) ? List.of("0","1") : List.of("Y","N")).contains(row.getOrDefault(flag,"")))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"확인 값을 선택하세요.");
            }
            if ("C".equals(op)) {
                if (c.id().matches("w_ibs20b|w_ibs20b_comp|w_comp_check_(inp|list)")) row.put("ymd",c.workDate());
                if ("w_ibs21b".equals(c.id())) row.putIfAbsent("ymd",c.workDate());
                if (info) {
                    row.remove("orig_ymd");
                    row.putIfAbsent("ymd",java.time.LocalDate.now(java.time.ZoneId.of("Asia/Seoul")).toString());
                }
                if (c.id().equals("w_ibs20d")) row.putIfAbsent("ymd",c.workDate());
                if (c.id().startsWith("w_comp_check_")) {
                    row.put("sb_cd",c.user());
                    if ("w_comp_check_inp".equals(c.id())) {
                        insertedSeq = sql.selectOne(NS+"nextComp",row);
                        row.put("seq",insertedSeq);
                    }
                }
                if (c.id().startsWith("w_ibs22a")) row.put("jugi",switch(row.get("ho")){
                    case "1" -> "12"; case "2" -> "0"; default -> "1";
                });
            }
            for (String field : spec.dates()) {
                String value = row.get(field);
                if (value==null || value.isBlank()) continue;
                String digits = value.replaceAll("[. /:T-]","");
                if (digits.length()==8) digits+="000000";
                try {
                    LocalDateTime dt = LocalDateTime.parse(digits,DateTimeFormatter.ofPattern("uuuuMMddHHmmss")
                            .withResolverStyle(java.time.format.ResolverStyle.STRICT));
                    row.put(field,dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                } catch (java.time.DateTimeException ex) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"일자를 확인하세요.");
                }
            }
            if (info && !"D".equals(op) && !c.manager() && !java.util.Objects.equals(row.get("ymd"),row.get("orig_ymd"))
                    && row.getOrDefault("ymd","").replace("-","").compareTo(c.workDate())<0)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"등록일 이전은 입력할 수 없습니다.");
            if (receiptFrom != null && (row.getOrDefault("ymd","").isBlank()
                    || java.time.LocalDate.parse(row.get("ymd").substring(0,10)).isBefore(receiptFrom)
                    || ("U".equals(op) && java.time.LocalDate.parse(row.get("orig_ymd").substring(0,10)).isBefore(receiptFrom))))
                throw new AccessDeniedException("접수일자가 입력 가능 기간을 벗어났습니다.");
            if (c.id().equals("w_ibs20d") && !"D".equals(op)) {
                if ("C".equals(op)) row.remove("orig_sb_cd");
                String received = row.getOrDefault("ymd","");
                String base = row.getOrDefault("tr_ymd","");
                String sent = row.getOrDefault("send_ymd","");
                if (received.isBlank() || base.isBlank() || base.compareTo(received)>0
                        || (!sent.isBlank() && sent.compareTo(received)<0))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"기준일자, 접수일자, 발송일자의 순서를 확인하세요.");
                if (sql.<Integer>selectOne(NS+"validIbs20dCodes",row)!=1)
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"펀드번호와 발송자를 확인하세요.");
            }
            if (c.id().matches("w_ibs21f2?") && "D".equals(op)) {
                for (String key : List.of("tr_ymd","tr_co_cd","seq","geajwa_no","meme_gb","sangp_gb","jm_cd"))
                    row.put(key,row.getOrDefault("orig_"+key,row.get(key)));
            }
            if (c.id().matches("w_ibs21f2?")) {
                boolean cash = c.id().equals("w_ibs21f2");
                String date = row.get("tr_ymd");
                if (date==null || date.isBlank() || cash!=row.getOrDefault("sangp_gb","").matches("[C-Z]")
                        || !(cash ? List.of("J3","K3","Z0") : List.of("J1","J2","K1","K2","Z0")).contains(row.getOrDefault("meme_gb",""))
                        && !(cash && !"C".equals(op) && List.of("J1","K1").contains(row.getOrDefault("meme_gb",""))
                            && row.get("meme_gb").equals(row.get("orig_meme_gb"))))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"거래일 및 거래 구분을 확인하세요.");
                if (cash) {
                    for (String key : List.of("tr_ymd","tr_co_cd","seq","geajwa_no","meme_gb","sangp_gb","jm_cd"))
                        row.putIfAbsent("orig_"+key,row.get(key));
                    if (!"D".equals(op)) {
                        if ("C".equals(op) || !date.equals(row.get("orig_tr_ymd"))) {
                            row.put("gyul_ymd",date);
                            row.remove("sajun_ymd");
                        }
                        if ("C".equals(op) || !date.equals(row.get("orig_tr_ymd"))
                                || !Objects.equals(row.get("geajwa_no"),row.get("orig_geajwa_no"))
                                || !Objects.equals(row.get("tr_co_cd"),row.get("orig_tr_co_cd"))) {
                            String broker=sql.selectOne(NS+"accountBroker",row);
                            if (broker==null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"입출일자와 계좌를 확인하세요.");
                            row.put("tr_co_cd",broker);
                        }
                        if (!row.getOrDefault("seq","91").matches("[1-9][0-9]*"))
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"입출금 순번을 확인하세요.");
                        try {
                            var amount=new java.math.BigDecimal(row.getOrDefault("aek","").isBlank()?"0":row.get("aek"));
                            var tax=new java.math.BigDecimal(row.getOrDefault("tax","").isBlank()?"0":row.get("tax"));
                            row.put("gyul_aek",amount.subtract(tax).toPlainString());
                        } catch (NumberFormatException ex) {
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"금액과 제세금을 확인하세요.");
                        }
                    }
                } else {
                    String day = date.substring(0,10).replace("-","");
                    String from = sql.selectOne("com.kfp.aams.domain.internalcontrol.mapper.ControlWindow.tradeFrom",row);
                    for (String key : List.of("tr_ymd","tr_co_cd","seq","geajwa_no","meme_gb","sangp_gb","jm_cd"))
                        row.putIfAbsent("orig_"+key,row.get(key));
                    if (!"C".equals(op) && row.getOrDefault("orig_tr_ymd","").isBlank())
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"원본 매매일자를 확인하세요.");
                    String original="C".equals(op) ? day : row.get("orig_tr_ymd").replace("-","").substring(0,8);
                    if (!"C".equals(op) && (from==null || original.compareTo(from)<0 || day.compareTo(from)<0)
                            && !Set.of("admin","221","256").contains(c.user()))
                        throw new AccessDeniedException("수정 가능 기간이 아닙니다.");
                    var dates = balances.computeIfAbsent(row.get("sb_cd"),key -> new TreeSet<>());
                    dates.add(original);
                    dates.add(day);
                    if (!"D".equals(op)) {
                        if (!row.getOrDefault("sangp_gb","").matches("[1-9AB]"))
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"상품구분을 확인하세요.");
                        if ("C".equals(op) || !date.equals(row.get("orig_tr_ymd"))
                                || !Objects.equals(row.get("tr_co_cd"),row.get("orig_tr_co_cd"))
                                || !Objects.equals(row.get("geajwa_no"),row.get("orig_geajwa_no"))) {
                            String broker=sql.selectOne(NS+"approvedTradeBroker",row);
                            if (broker==null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"승인된 거래계좌를 확인하세요.");
                            row.put("tr_co_cd",broker);
                        }
                        if (row.getOrDefault("jm_cd","").isBlank() && !row.getOrDefault("xx_jm_cd","").isBlank()) {
                            String code=sql.selectOne(NS+"preOrderProduct",row);
                            if (code==null) {
                                sql.insert(NS+"registerPreOrderProduct",row);
                                code=sql.selectOne(NS+"preOrderProduct",row);
                            }
                            if (code!=null) row.put("jm_cd",code);
                        }
                        if (!row.getOrDefault("seq","1").matches("[1-9][0-9]*"))
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"거래 순번을 확인하세요.");
                    }
                    dates.add(c.workDate());
                }
                if ("C".equals(op)) {
                    row.put("minSeq",cash?"91":"1");
                    if (row.getOrDefault("seq","").isBlank()) row.put("seq",sql.selectOne(NS+"nextTrade",row));
                }
            }
            if ("C".equals(op)) {
                switch (c.id()) {
                    case "w_ibs10k" -> row.put("meet_seq",sql.selectOne(NS+"nextMeeting",row));
                    case "w_ibs20b_comp" -> {
                        if (row.getOrDefault("seq","").isBlank()) row.put("seq",sql.selectOne(NS+"nextForm",row));
                    }
                    case "w_ibs20c" -> row.put("seq", sql.selectOne(NS+"nextInfo",row));
                    case "w_ibs22f" -> row.put("check_no", sql.selectOne(NS+"nextCheck",row));
                }
            }
            if (c.id().startsWith("w_comp_check_") && !"C".equals(op)) {
                for (String field : List.of("comp_ck","title","seq")) {
                    String original = row.get("orig_"+field);
                    if (original==null || original.isBlank())
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"원본 점검항목을 확인하세요.");
                    if ("D".equals(op) || (field.equals("seq") && c.id().equals("w_comp_check_inp")))
                        row.put(field,original);
                }
            }
            if (c.id().equals("w_comp_check_list") && !Objects.toString(row.get("seq"),"").matches("-?[0-9]+"))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"순번은 정수로 입력하세요.");
            if (info && !row.getOrDefault("seq","").matches("[0-9]+"))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"순번은 정수로 입력하세요.");
            for (String key : spec.keys()) {
                if (row.get(key)==null || row.get(key).isBlank())
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"필수 항목을 확인하세요. "+key);
            }
            if (c.id().equals("w_ibs23b")) {
                if ("99".equals(row.get("gr"))) sql.insert(NS+"ensureDepartmentSign",row);
                else sql.update(NS+"resetDepartmentSign",row);
            }
            String statement = NS+spec.id()+"_"+op;
            if (compliance || "w_ibs20b".equals(c.id())) statement=NS+"benefit_"+op;
            if ("w_comp_check_inp".equals(c.id()) && "U".equals(op)) statement = NS+"updateCompCheckInput";
            if (c.id().equals("w_ibs20f")) {
                if (!row.get("ymd").equals(LocalDateTime.parse(c.workDate()+"000000",DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))))
                    throw new AccessDeniedException("당일 신청 내역만 변경할 수 있습니다.");
                if ("U".equals(op) && !"detail".equals(row.get("recordType")))
                    throw new AccessDeniedException("신청 계좌는 수정할 수 없습니다.");
                if ("detail".equals(row.get("recordType"))) {
                    statement = NS+"d_ibs20f_2_"+op;
                    row.put("orderSupervisor",Set.of("admin","221","256").contains(c.user())?"Y":"N");
                    if (!"C".equals(op) && !row.getOrDefault("seq","").matches("[0-9]+"))
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"종목 순번을 확인하세요.");
                    String product=row.getOrDefault("sangp_gb","");
                    if (!"D".equals(op)) {
                        if (!product.matches("[1-9BC]"))
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"상품구분을 확인하세요.");
                        if ("J1".equals(row.get("meme_gb"))) {
                            row.put("buy_date","%");
                            if (row.getOrDefault("jm_cd","").isBlank() && !"19B".contains(product)
                                    && !row.getOrDefault("xx_jm_cd","").isBlank()) {
                                String code=sql.selectOne(NS+"preOrderProduct",row);
                                if (code==null) {
                                    sql.insert(NS+"registerPreOrderProduct",row);
                                    code=sql.selectOne(NS+"preOrderProduct",row);
                                }
                                if (code!=null) row.put("jm_cd",code);
                            }
                        }
                    }
                    if (!"D".equals(op)) {
                        try {
                            if (!List.of("J1","K1").contains(row.getOrDefault("meme_gb",""))
                                    || row.getOrDefault("jm_cd","").isBlank() || row.getOrDefault("sangp_gb","").isBlank()
                                    || new java.math.BigDecimal(row.getOrDefault("jusu","")).signum()<=0)
                                throw new NumberFormatException();
                        } catch (NumberFormatException ex) {
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"종목 및 수량을 확인하세요.");
                        }
                    }
                    if (sql.update(NS+"resetPreOrderApproval",row)!=1)
                        throw new ResponseStatusException(HttpStatus.CONFLICT,"신청 계좌를 다시 조회하세요.");
                }
            }
            if ("w_ibs21b".equals(c.id())) {
                row.put("accountManager",c.manager() ? "Y" : "N");
                for (String key : List.of("ymd","relation","reason","tr_co_cd","geajwa_no"))
                    row.putIfAbsent("orig_"+key,row.get(key));
                if (!"D".equals(op)) {
                    if ("2".equals(row.get("reason")) && row.getOrDefault("open_ymd","").isBlank())
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"계좌 개설일자 정보가 없으니 확인바랍니다.");
                    if ("3".equals(row.get("reason"))) {
                        String close = row.getOrDefault("close_ymd","");
                        if (close.isBlank() || row.getOrDefault("geajwa_gb","").isBlank() || row.getOrDefault("sangp_gb","").isBlank())
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"폐쇄일과 계좌·상품 구분을 확인하세요.");
                        if (("C".equals(op) || !close.equals(sql.selectOne(NS+"accountCloseDate",row)))
                                && sql.update(NS+"closePreviousAccount",row)==0)
                            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"이전 해당 계좌정보가 없으니 확인바랍니다.");
                    }
                }
            }
            int count = switch (op) {
                case "C" -> sql.insert(statement,row);
                case "D" -> sql.delete(statement,row);
                default -> sql.update(statement,row);
            };
            if (count==1 && removal) sql.delete(NS+spec.id()+"_answers",row);
            if (count==0 && spec.mode().equals("inspection")) count=sql.insert(NS+"createInspection",row);
            if (count!=1) throw new ResponseStatusException(HttpStatus.CONFLICT,"자료가 변경되었습니다. 다시 조회하세요.");
            if (spec.mode().equals("trade") && ("1".equals(row.get("hsj")) == (row.get("conf_ymd")==null)))
                sql.update(NS+"syncTradeApproval",row);
        }
        for (var entry : balances.entrySet()) {
            Map<String,String> args = new HashMap<>();
            args.put("staff",entry.getKey());
            args.put("first",entry.getValue().first());
            args.put("last",entry.getValue().last());
            sql.update(NS+"rebuildTradeBalance",args);
            if (!"Y".equals(args.get("message"))) throw new ResponseStatusException(HttpStatus.CONFLICT,"잔고 생성에 실패했습니다.");
        }
        return insertedSeq;
    }
}
