package com.kfp.aams.domain.internalcontrol.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.menu.dto.MenuDto;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.CompanyGroupAuthorizationService;
import com.kfp.aams.security.UserPrincipal;
import java.io.IOException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;
import java.util.*;
import org.apache.ibatis.session.SqlSession;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ControlWindowService {
    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager em;
    private static final String NS = "com.kfp.aams.domain.internalcontrol.mapper.ControlWindow.";
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final Map<String, Window> windows;
    private final Map<String, Edit> edits;
    private final SqlSession sql;
    private final MenuService menus;
    private final CompanyGroupAuthorizationService companies;
    private final WorkDateService dates;

    public record Window(String title, String filter, List<String> labels, List<Map<String,Object>> options,
                         String list, String detail, boolean share, String report, List<String> variants,
                         List<String> staffAccess) {}
    public record Edit(String id, String mode, List<String> keys, List<String> allowed,
                       List<String> dates, List<String> numbers) {}
    public Edit edit(String id) { return edits.get(id); }
    public record Context(String id, Window window, MenuDto menu, String corp, String user, String dept,
                          String workDate, boolean ownOnly, boolean manager, boolean admin) {}

    public ControlWindowService(ObjectMapper mapper, SqlSession sql, MenuService menus,
                                CompanyGroupAuthorizationService companies, WorkDateService dates) throws IOException {
        this.sql = sql;
        this.menus = menus;
        this.companies = companies;
        this.dates = dates;
        try (var w = new ClassPathResource("internalcontrol/windows.json").getInputStream();
             var e = new ClassPathResource("internalcontrol/edit.json").getInputStream()) {
            edits = mapper.readValue(e, new TypeReference<>() {});
            windows = mapper.readValue(w, new TypeReference<>() {});
        }
    }

    public Context context(String id, String corp, UserPrincipal user) {
        Window window = windows.get(id);
        if (window == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (user == null || user.getUserId() == null) throw new AccessDeniedException("로그인이 필요합니다.");
        if (corp == null || corp.isBlank()) corp = user.getCorpGr();
        if (corp == null || corp.isBlank()) throw new AccessDeniedException("회사를 선택하세요.");
        companies.assertAuthorized(user, List.of(corp));
        String parent = switch (id) {
            case "w_ibs23a_role" -> "w_ibs23a";
            case "w_ibs20f_popup" -> "w_ibs20f";
            default -> id;
        };
        String program = parent.toUpperCase(Locale.ROOT);
        // 동일 Window를 두 메뉴에서 호출할 때 탭별 경로와 저장 권한을 일치시킨다.
        String pgmNo = id.equals("w_ibs23b") && RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs
                ? attrs.getRequest().getParameter("pgmNo") : null;
        boolean selected = pgmNo != null && !pgmNo.isBlank();
        MenuDto menu = selected ? sql.selectOne(NS+"inspectionMenu",pgmNo) : menus.getMenuByPgmId(program);
        if (selected && menu == null) throw new AccessDeniedException("등록된 메뉴가 아닙니다.");
        boolean admin = "Y".equalsIgnoreCase(user.getAdminYn());
        if (!admin) {
            var permitted = menus.getPermittedPgmSet(user.getUserId(), user.getUserNm());
            if (selected && !permitted.contains(menu.getPgmNo())) throw new AccessDeniedException("메뉴 권한이 없습니다.");
            if (!permitted.contains(program) && !permitted.contains(program.substring(2))
                    && (menu == null || !permitted.contains(menu.getPgmNo()))
                    && !(id.equals("w_ibs20f_popup") && (permitted.contains("W_IBS21F") || permitted.contains("W_IBS21F2"))))
                throw new AccessDeniedException("메뉴 권한이 없습니다.");
        }
        boolean own = window.staffAccess() != null
                && (id.equals("w_ibs20d") || id.equals("w_ibs20c") || id.equals("w_ibs20f") || id.equals("w_ibs20g") || id.equals("w_ibs21a") || id.equals("w_ibs21b") || id.equals("w_ibs21d") || id.equals("w_ibs21f") || id.equals("w_ibs21f2") || id.equals("w_ibs21g") || id.equals("w_ibs21h") || id.equals("w_ibs21k") || id.equals("w_ibs22i") || id.equals("w_ibs23b") || !admin || window.staffAccess().isEmpty())
                && !window.staffAccess().contains(user.getUserId());
        if (menu != null && parent.equals(id) && menu.getPgmNm()!=null && !menu.getPgmNm().isBlank()) {
            window = new Window(menu.getPgmNm(),window.filter(),window.labels(),window.options(),window.list(),
                    window.detail(),window.share(),window.report(),window.variants(),window.staffAccess());
        }
        return new Context(id, window, menu, corp, user.getUserId(), user.getDeptCd(),
                dates.getWorkDateOrDefault(corp).replaceAll("[^0-9]", ""), own, "Y".equals(user.getManagerYn()),admin);
    }

    public byte[] consentSignature(Context c, String staff, String month) {
        if (!c.id().matches("w_ibs22a[123]_approval|w_ibs22[cd]") || !staff.matches("[A-Za-z0-9_-]{1,12}")
                || !month.matches("[0-9]{4}(0[1-9]|1[0-2])"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"사원과 점검월을 확인하세요.");
        if (c.id().equals("w_ibs22d")) {
            if (!staff.equals(c.user())) throw new AccessDeniedException("사원번호를 확인하세요.");
            return sql.selectOne(NS+"signedPledge",Map.of("corp_gr",c.corp(),"sb_cd",staff,"check_ym",month));
        }
        if (c.id().equals("w_ibs22c")) {
            if (c.ownOnly() && !staff.equals(c.user())) throw new AccessDeniedException("사원번호를 확인하세요.");
            return sql.selectOne(NS+"signedConsent",Map.of("corp_gr",c.corp(),"sb_cd",staff,"check_ym",month));
        }
        String statement=c.id().equals("w_ibs22a2_approval") ? "pledgeSignature" : "consentSignature";
        return sql.selectOne(NS+statement,Map.of("corp_gr",c.corp(),"sb_cd",staff,"check_ym",month,"ho",c.id().substring(8,9)));
    }

    public boolean canEdit(Context c) {
        return edits.containsKey(c.id()) && switch (c.id()) {
            case "w_ibs21b_approval", "w_ibs21f_approval" ->
                Set.of("221","256","311","334","admin").contains(c.user());
            case "w_ibs23b" -> !isDeptViewer(c);
            default -> true;
        };
    }

    LocalDate receiptCutoff(Context c) {
        if (c.admin()) return LocalDate.MIN;
        return Objects.requireNonNullElse(dates.getInputDate(c.corp()),LocalDate.MAX);
    }

    public Map<String,Object> configuration(Context c) {
        var w = c.window();
        String ym = c.workDate().substring(0, 6);
        String prev = LocalDate.parse(c.workDate(), DateTimeFormatter.BASIC_ISO_DATE)
                .minusMonths(1).format(DateTimeFormatter.ofPattern("yyyyMM"));
        var params = new HashMap<String,String>();
        params.put("corp_gr", c.corp());
        if (c.id().matches("w_ibs22[ab][123]|w_ibs22[cde]|w_ibs22a1_approval2")) {
            String ho = switch (c.id()) {
                case "w_ibs22c","w_ibs22a1_approval2" -> "1";
                case "w_ibs22d" -> "2";
                case "w_ibs22e" -> "3";
                default -> c.id().substring(8,9);
            };
            params.put("ho", ho);
            if (c.id().matches("w_ibs22[cde]")) params.put("sb_cd", c.user());
            String latest = sql.selectOne(NS + (c.id().matches("w_ibs22a[123]") ? "bookMonth" : "lastMonth"), params);
            if (latest != null) ym = latest;
            else if (c.id().startsWith("w_ibs22b")) ym = prev;
        } else if (c.id().matches("w_ibs21d_approval|w_ibs21e|w_ibs22h|w_ibs22i(_approval)?")) {
            ym = prev;
        } else if (c.id().matches("w_ibs23[bce]")) {
            ym = Objects.requireNonNullElse(sql.<String>selectOne(NS+"icMonth",params),c.id().equals("w_ibs23e")?"":prev);
        }
        var result = new HashMap<String,Object>(Map.of("id", c.id(), "window", w, "corp", c.corp(),
                "workDate", c.workDate(), "ym", ym, "user", c.user(), "dept", Objects.toString(c.dept(),""),
                "ownOnly", c.ownOnly()));
        if (c.id().equals("w_ibs22g_approval")) result.put("pendingDay", sql.selectOne(NS+"inspectionDay",params));
        if (c.id().equals("w_ibs22g")) {
            String dept = sql.selectOne(NS+"userDepartment",Map.of("corp_gr",c.corp(),"user",c.user()));
            result.put("pendingDay",sql.selectOne(NS+"inspectionDay",Map.of("corp_gr",c.corp())));
            result.put("inspectionDept",Objects.requireNonNullElse(dept,"A410"));
        }
        if (c.id().equals("w_ibs23b")) {
            var units=inspectionScope(c,c.user(),ym).departments();
            result.put("departments",units);
            result.put("departmentNames",departmentNames(c.corp(),units));
        }
        result.put("edit", canEdit(c) ? edits.get(c.id()) : null);
        result.put("admin",c.admin());
        if ("w_ibs20d".equals(c.id())) {
            var cutoff=receiptCutoff(c);
            result.put("receiptFrom",c.admin() ? "admin" : cutoff.equals(LocalDate.MAX) ? "unavailable" : cutoff.toString());
        }
        result.put("manager",c.manager());
        if (c.id().equals("w_ibs21f")) {
            result.put("systemMonth",java.time.YearMonth.now(java.time.ZoneId.of("Asia/Seoul")).format(DateTimeFormatter.ofPattern("yyyyMM")));
            result.put("tradeFrom",sql.selectOne(NS+"tradeFrom",Map.of("corp_gr",c.corp(),"user",c.user())));
        }
        return result;
    }

    private boolean isDeptViewer(Context c) {
        String dept = Objects.toString(c.dept(),"");
        String members = sql.selectOne(NS+"representatives",Map.of("corp_gr",c.corp(),"dept",dept));
        return members != null && Arrays.asList(members.split("\\s*,\\s*")).contains(c.user());
    }

    record InspectionScope(String staff, List<String> departments, boolean viewer, Map<String,Object> profile) {}

    InspectionScope inspectionScope(Context c,String staff,String ym) {
        if (!"w_ibs23b".equals(c.id())) throw new AccessDeniedException("점검 화면을 확인하세요.");
        if (c.ownOnly() || staff==null || staff.isBlank() || staff.equals("%")) staff=c.user();
        if (!ym.matches("[0-9]{4}(0[1-9]|1[0-2])"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"영업년월을 확인하세요.");
        var profiles=rows("inspectionStaff",Map.of("corp_gr",c.corp(),"sb_cd",staff));
        if (profiles.isEmpty() && !staff.equals(c.user())) throw new AccessDeniedException("점검자를 확인하세요.");
        Map<String,Object> profile=profiles.isEmpty()?Map.of("sb_cd",staff):profiles.getFirst();
        String dept=Objects.toString(profile.get("bs_cd"),Objects.toString(c.dept(),""));
        var args=Map.of("corp_gr",c.corp(),"dept",dept,"ym",ym);
        String members=sql.selectOne(NS+"representatives",args);
        boolean viewer=members!=null && Arrays.asList(members.trim().split("\\s*,\\s*")).contains(staff);
        List<String> units;
        if (viewer) units=switch(dept) {
            case "EQ100" -> List.of("EQ110","EQ120");
            case "MA100" -> List.of("MA110");
            default -> List.of(dept);
        };
        else units=List.of(Objects.requireNonNullElse(sql.<String>selectOne(NS+"inspectionUnit",args),dept));
        return new InspectionScope(staff,units,viewer,profile);
    }

    private Map<String,String> departmentNames(String corp,List<String> units) {
        var names=new LinkedHashMap<String,String>();
        for (String code : units) {
            String name=sql.selectOne(NS+"inspectionDepartmentName",Map.of("corp_gr",corp,"dept",code));
            names.put(code,name==null || name.isBlank() ? code : name);
        }
        return names;
    }

    List<String> inspectionLeaders(String corp,String dept) {
        String ids=sql.selectOne(NS+"inspectionLeaders",Map.of("corp_gr",corp,"bs_cd",dept));
        return ids==null || ids.isBlank()?List.of():Arrays.asList(ids.trim().split("\\s*,\\s*"));
    }

    private static String required(Map<String,String> params, String key) {
        String value = params.get(key);
        if (value == null || value.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, key);
        return value;
    }

    // 요청에서 매퍼 이름을 받지 않고 해당 Window에 지정된 DataObject만 실행한다.
    @Transactional
    public Map<String,Object> retrieve(Context c, Map<String,String> input) {
        Window w = c.window();
        String id = c.id();
        if (w.list() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (id.equals("w_icms00c")) {
            String scale=input.get("scale");
            if (!"S".equals(scale) && !"L".equals(scale))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"책무규모를 확인하세요.");
            return Map.of("rows",em.createQuery("select r from Rchk r where r.scale=:scale order by r.resp,r.rdtlCd",
                    com.kfp.aams.domain.internalcontrol.entity.Rchk.class)
                .setParameter("scale",scale).getResultList().stream()
                .map(com.kfp.aams.domain.internalcontrol.dto.Icms00cDto::new).toList());
        }
        if (id.equals("w_icms00a") || id.equals("w_icms00b")) {
            String parent = input.get("parent");
            if (parent == null) return Map.of("rows",rows(w.list(),Map.of("corp_gr",c.corp())));
            if (parent.isBlank()) return Map.of("rows",List.of());
            return Map.of("rows",rows(w.detail(),Map.of("corp_gr",c.corp(),"parent",parent)));
        }
        var p = new HashMap<String,String>();
        for (String k : List.of("fymd","tymd","ymd","ym","fr_ym","to_ym","yyyy","dddw","dddw2","sangp_gb","geajwa_no","check_role"))
            if (input.containsKey(k)) p.put(k, input.get(k));
        p.put("corp_gr", c.corp());
        p.put("user", c.user());
        p.put("workDate", c.workDate());
        p.put("dept", c.dept());
        if (id.equals("w_ibs23a_role")) p.put("sys_id",sql.selectOne(NS+"roleSystem"));
        if (id.equals("w_ibs23e")) {
            String dept=divisionDepartment(c,p);
            if (dept==null || dept.isBlank()) return Map.of("list",w.list(),"rows",List.of());
            p.put("dept",dept);
        } else if (id.equals("w_ibs20b")) {
            String dept = sql.selectOne(NS+"userDepartment",Map.of("corp_gr",c.corp(),"user",c.user()));
            p.put("dept",dept);
        }
        p.put("bs_cd", p.get("dept"));
        p.put("leader", c.manager() ? "Y" : "N");
        p.put("buseo", p.getOrDefault("dddw2", "%"));
        if (id.matches("w_ibs22[ab][123].*")) p.put("ho", id.substring(8,9));
        String staff = switch (id) {
            case "w_ibs20b", "w_ibs20b_approval", "w_ibs21b_approval", "w_ibs22i", "w_ibs22i_approval" -> p.get("dddw2");
            case "w_ibs20b_comp", "w_ibs20g_approval", "w_ibs21a_approval", "w_ibs21g_approval" -> "%";
            case "w_ibs23f", "w_ibs22d", "w_ibs20f_popup" -> c.user();
            case "w_ibs20c" -> c.manager() ? "%" : p.get("dddw");
            default -> p.get("dddw");
        };
        if (c.ownOnly() && !(id.equals("w_ibs20c") && c.manager())) staff = c.user();
        p.put("sb_cd", staff);
        if (id.equals("w_ibs23f") || id.equals("w_ibs23f_approval")) {
            String from=required(p,"fymd"), to=required(p,"tymd");
            try {
                if (!from.matches("[0-9]{8}") || !to.matches("[0-9]{8}") ||
                        LocalDate.parse(from,DateTimeFormatter.BASIC_ISO_DATE)
                                .isAfter(LocalDate.parse(to,DateTimeFormatter.BASIC_ISO_DATE)))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"등록구간을 확인하세요.");
            } catch (java.time.format.DateTimeParseException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"등록구간을 확인하세요.");
            }
        }
        if (id.equals("w_ibs21f2") && input.containsKey("tradeLookup")) {
            if ("product".equals(input.get("tradeLookup"))) return Map.of("rows",rows("cashProducts",p));
            if (!"account".equals(input.get("tradeLookup")) || !required(p,"ymd").matches("[0-9]{8}"))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            return Map.of("rows",rows("cashAccounts",p));
        }
        if (id.equals("w_ibs21f") && input.containsKey("tradeLookup")) {
            if (!required(p,"ymd").matches("[0-9]{8}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            String lookup = switch (input.get("tradeLookup")) {
                case "date" -> "tradeDate";
                case "account" -> "tradeAccounts";
                case "approval" -> "tradeApprovals";
                default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            };
            return Map.of("rows",rows(lookup,p));
        }
        if (id.equals("w_ibs21f_approval2") && input.containsKey("sb_cd")) {
            p.put("sb_cd", c.ownOnly() ? c.user() : required(input,"sb_cd"));
            return Map.of("rows",rows(w.detail(),p));
        }
        if (id.equals("w_ibs21k_approval") || id.equals("w_ibs22a1_approval2")) {
            String from=required(p,"fr_ym"), to=required(p,"to_ym");
            String pattern="[0-9]{4}(0[1-9]|1[0-2])";
            if (!from.matches(pattern) || !to.matches(pattern) || from.compareTo(to)>0)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"보고구간을 확인하세요.");
            String category=required(p,"dddw");
            if (id.equals("w_ibs21k_approval")) required(p,"dddw2");
            else if (!Set.of("1","2","%").contains(category))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"재직구분을 확인하세요.");
        }
        if (id.equals("w_ibs23d")) validateInspectionApproval(p);
        if (id.equals("w_ibs22i_approval") && (!required(p,"ym").matches("[0-9]{4}(0[1-9]|1[0-2])")
                || !required(p,"dddw").matches("%|[A-Za-z0-9_-]{1,12}")
                || !required(p,"sb_cd").matches("%|[A-Za-z0-9_-]{1,12}")))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"점검년월, 보고주기와 보고자를 확인하세요.");
        if (id.equals("w_ibs22i") && (!required(p,"ym").matches("[0-9]{4}(0[1-9]|1[0-2])")
                || !required(p,"sb_cd").matches("[A-Za-z0-9_-]{1,12}")))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"점검년월과 보고자를 확인하세요.");
        if (id.equals("w_ibs23c") && !required(p,"ym").matches("[0-9]{4}(0[1-9]|1[0-2])"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"점검대상월을 확인하세요.");
        if (id.matches("w_ibs22[ab][123]|w_ibs22[ceh]") && !required(p,"ym").matches("[0-9]{4}(0[1-9]|1[0-2])"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,id.equals("w_ibs22h")?"점검대상월을 확인하세요.":"진단내용기준월을 확인하세요.");
        if (id.equals("w_ibs21j")) {
            if (!required(p,"yyyy").matches("[0-9]{4}"))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"대상년도를 확인하세요.");
            if (input.containsKey("annualLookup")) {
                String lookup = switch (input.get("annualLookup")) {
                    case "staff" -> "annualStaff";
                    case "account" -> {
                        p.put("sb_cd",required(input,"sb_cd"));
                        yield "annualStaffAccounts";
                    }
                    default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
                };
                return Map.of("rows",rows(lookup,p));
            }
        }
        String list = w.list();
        String detail = w.detail();
        if (id.equals("w_ibs20b") || id.equals("w_ibs20b_comp")) {
            String form = "2".equals(p.get("dddw")) ? "2" : "1";
            if (id.endsWith("_comp")) list = "d_ibs20b_" + form + "_comp";
            else {
                list = "d_ibs20b_" + ("MK100".equals(p.get("dept")) ? "mk" : "") + form;
                detail = "d_ibs20b_d" + form;
            }
        }
        if (id.equals("w_ibs20f_popup")) {
            boolean trade = input.getOrDefault("origin","").startsWith("w_ibs21f");
            if (!trade && "w_ibs20f".equals(input.get("origin")) && windows.get("w_ibs20f").staffAccess().contains(c.user()))
                p.put("sb_cd",input.getOrDefault("sb_cd",c.user()));
            if (trade && "w_ibs21f".equals(input.get("origin")) && windows.get("w_ibs21f").staffAccess().contains(c.user()))
                p.put("sb_cd",input.getOrDefault("sb_cd",c.user()));
            if (input.containsKey("tr_co_cd")) p.put("tr_co_cd",input.get("tr_co_cd"));
            String type = input.getOrDefault("meme_gb","");
            boolean holding = !type.isBlank() && !(trade ? type.startsWith("J") : type.equals("J1"));
            p.put("regexp", trade ? "^[K][R][1236]" : "[K][R][1236]");
            list = holding ? "d_ibs20f_popup6" : switch (required(p,"sangp_gb")) {
                case "1" -> trade ? "d_ibs21f_popup1" : "d_ibs20f_popup1";
                case "B" -> "d_ibs20f_popup2";
                case "6" -> "d_ibs20f_popup3";
                case "9" -> "d_ibs20f_popup4";
                default -> "d_ibs20f_popup5";
            };
        }
        if (id.matches("w_ibs22[ce]") && !required(p,"sb_cd").matches("[A-Za-z0-9_-]{1,12}"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"점검대상자를 선택하세요.");
        if (id.equals("w_ibs22d")) p.put("ym", (String) configuration(c).get("ym"));
        InspectionScope scope=null;
        if (id.equals("w_ibs23b")) {
            if (!p.containsKey("ym")) p.put("ym",Objects.toString(configuration(c).get("ym")));
            scope=inspectionScope(c,staff,p.get("ym"));
            var permitted = scope.departments();
            if ("1".equals(input.get("unitsOnly"))) return Map.of("departments",permitted,"viewer",scope.viewer(),
                    "departmentNames",departmentNames(c.corp(),permitted));
            p.put("bs_cd",permitted.contains(p.getOrDefault("dddw2","")) ? p.get("dddw2") : permitted.getFirst());
        }
        switch (id) {
            case "w_ibs20g", "w_ibs20g_approval", "w_ibs21a", "w_ibs21a_approval" -> {
                boolean monthly = id.equals("w_ibs21a") || id.equals("w_ibs21a_approval");
                String from = required(p,monthly ? "ym" : "fr_ym");
                String to = monthly ? from : required(p,"to_ym");
                String monthPattern = "[0-9]{4}(0[1-9]|1[0-2])";
                if (!from.matches(monthPattern) || !to.matches(monthPattern) || from.compareTo(to)>0)
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"조회월을 확인하세요.");
                required(p,"sb_cd");
                sql.update(NS+(monthly ? "prepareMonthlyDepositHistory" : "prepareDepositHistory"),p);
                if (!"Y".equals(p.get("status")))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,Objects.requireNonNullElse(p.get("status"),"입출금내역 조회 실패"));
            }
            case "w_ibs21g", "w_ibs21g_approval" -> {
                if (!required(p,"ym").matches("[0-9]{4}(0[1-9]|1[0-2])"))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"조회월을 확인하세요.");
                required(p,"sb_cd");
                sql.update(NS+"prepareTurnover",p);
                if (!"Y".equals(p.get("status")))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,Objects.requireNonNullElse(p.get("status"),"매매회전율 조회 실패"));
            }
        }
        var rows = rows(list, p);
        if (id.equals("w_ibs21d")) addBalanceSubtotals(rows);
        var result = new LinkedHashMap<String,Object>();
        if ("w_ibs20b".equals(id)) result.put("lastSeq",sql.selectOne(NS+"benefitLastSeq",p));
        if ("w_ibs20c".equals(id)) result.put("nextSeq",sql.selectOne(NS+"infoSequence"));
        if ("w_ibs21b".equals(id)) result.put("job",sql.selectOne(NS+"accountJob",p));
        if ("w_ibs20f".equals(id)) result.put("accounts",rows("preOrderAccounts",p));
        result.put("list", list);
        if (id.equals("w_ibs21j") && rows.isEmpty() && canEdit(c)) {
            rows = rows("annualAccounts",p);
            result.put("annualDefaults",true);
        }
        if (id.equals("w_ibs22c") && rows.isEmpty() && canEdit(c))
            result.put("defaults",rows("consentDefaults",p));
        if (id.matches("w_ibs22a[123]") && rows.isEmpty())
            result.put("sourceYm",sql.selectOne(NS+"bookMonth",p));
        result.put("rows", rows);
        if (id.equals("w_ibs23a")) result.put("groups",rows("inspectionGroups",p));
        result.put("detail", detail);
        if (scope!=null) {
            boolean writable=!rows.isEmpty() && !scope.viewer() && canEdit(c)
                    && rows.stream().noneMatch(r->r.get("conf_sb_cd")!=null || r.get("conf_ymd")!=null)
                    && !Boolean.TRUE.equals(sql.selectOne(NS+"deptLocked",p));
            result.put("allowUpdate",writable);
            result.put("inspector",scope.profile());
            result.put("answers",List.of());
            if (rows.isEmpty()) return result;
            String unit=Objects.toString(rows.getFirst().get("bs_cd"),p.get("bs_cd"));
            p.put("bs_cd",unit);
            var leaders=inspectionLeaders(c.corp(),unit);
            boolean leader=writable && leaders.contains(scope.staff());
            result.put("canConfirm",leader);
            p.put("leader",leader && rows.stream().allMatch(r->r.get("answer")!=null)?"1":"0");
            var answers=rows(detail,p);
            if (answers.isEmpty()) {
                var sign=new HashMap<String,Object>();
                if (!leaders.isEmpty()) {
                    var profiles=rows("inspectionStaff",Map.of("corp_gr",c.corp(),"sb_cd",leaders.getFirst()));
                    if (!profiles.isEmpty()) sign.putAll(profiles.getFirst());
                }
                sign.putAll(Map.of("corp_gr",c.corp(),"bs_cd",unit,"check_ym",p.get("ym"),
                        "start_ym",p.get("ym"),"gr","99","gr_seq","9999","leader",p.get("leader")));
                answers=List.of(sign);
            }
            result.put("answers",answers);
            return result;
        }
        if (id.equals("w_ibs22e")) {
            result.put("allowUpdate",canEdit(c) && rows.stream().noneMatch(row->row.get("conf_sb_cd")!=null)
                    && !Boolean.TRUE.equals(sql.selectOne(NS+"selfLocked",p)));
            var answers = rows(detail,p);
            result.put("answers",answers);
            return result;
        }
        if (detail == null || w.share() || id.equals("w_ibs21f_approval2")) return result;
        // 체결내역은 사전신고 유무와 관계없이 동일한 조회조건으로 집계한다.
        if (id.equals("w_ibs21k_approval")) {
            sql.update(NS+"SR_COMP4MA_MMTR",p);
            result.put("children",rows(detail,p));
            return result;
        }
        // These lists append an "전체" row even when no individual employee matches.
        if (rows.isEmpty() && !Set.of("w_ibs20g_approval","w_ibs21a_approval","w_ibs21d_approval","w_ibs21g_approval").contains(id)) return result;
        if (list.endsWith("_l")) {
            p.put("sb_cd", "%");
            var children = rows(detail,p);
            if (id.equals("w_ibs21d_approval")) addBalanceSubtotals(children);
            result.put("children", children);
        } else {
            Map<List<String>,List<Map<String,Object>>> cache = new HashMap<>();
            for (var row : rows) {
                List<String> keys = switch (id) {
                    case "w_ibs20f" -> List.of("ymd","sb_cd","geajwa_no","tr_co_cd");
                    case "w_ibs22f" -> List.of("inner_gr");
                    case "w_ibs23b","w_ibs23d","w_ibs23e" -> List.of("bs_cd","check_ym");
                    default -> List.of();
                };
                var values = keys.stream().map(k->Objects.toString(row.get(k),"")).toList();
                if (values.stream().anyMatch(String::isBlank)) continue;
                var args = new HashMap<>(p);
                for (int i=0; i<keys.size(); i++) {
                    String key = switch (keys.get(i)) {
                        case "ymd" -> "parentDate";
                        case "check_ym" -> "ym";
                        default -> keys.get(i);
                    };
                    args.put(key, values.get(i));
                }
                String child = detail;
                row.put("_children", cache.computeIfAbsent(values, ignored -> rows(child,args)));
            }
        }
        return result;
    }

    public Map<String,Object> benefitCompanies(Context c,String term) {
        return Map.of("rows",rows("benefitCompanies",Map.of("corp_gr",c.corp(),"term",term.trim())));
    }

    // d_ibs21d / d_ibs21d_approval trailer.1: sum before display rounding, without changing the detail row count.
    private static void addBalanceSubtotals(List<Map<String,Object>> rows) {
        var fields = List.of("bfil_jusu","up_jusu","dw_jusu","jan_jusu","bfil_aek","up_aek","dw_aek","jan_aek");
        var sums = new HashMap<String,BigDecimal>();
        for (int i=0; i<rows.size(); i++) {
            var row = rows.get(i);
            for (String key : fields) {
                Object value = row.get(key);
                if (value!=null) sums.merge(key,new BigDecimal(value.toString()),BigDecimal::add);
            }
            if (i+1==rows.size() || !Objects.equals(row.get("ymd"),rows.get(i+1).get("ymd"))
                    || !Objects.equals(row.get("sb_cd"),rows.get(i+1).get("sb_cd"))) {
                row.put("_subtotal",sums);
                sums = new HashMap<>();
            }
        }
    }

    private static void validateInspectionApproval(Map<String,String> args) {
        if (!Set.of("1","2").contains(required(args,"dddw")))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"확인구분을 확인하세요.");
        try {
            LocalDate.parse(required(args,"ymd"),DateTimeFormatter.BASIC_ISO_DATE);
        } catch (java.time.format.DateTimeParseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"확인일자를 확인하세요.");
        }
    }

    private String divisionDepartment(Context c,Map<String,String> args) {
        if (!"w_ibs23e".equals(c.id())) throw new AccessDeniedException("부문장 조회 화면을 확인하세요.");
        if (!required(args,"ym").matches("[0-9]{4}(0[1-9]|1[0-2])"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"확인일자의 연월을 확인하세요.");
        return sql.selectOne(NS+"department",Map.of("corp_gr",c.corp(),"user",c.user()));
    }

    public String divisionFileKey(Context c,Map<String,String> args) {
        String dept=divisionDepartment(c,args);
        if (dept==null || dept.isBlank()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var headers=rows("d_ibs23e",Map.of("corp_gr",c.corp(),"bs_cd",dept,"ym",args.get("ym")));
        return inspectionDetailKey(c,args,headers);
    }

    public String approvalFileKey(Context c,Map<String,String> args) {
        if (!"w_ibs23d".equals(c.id())) throw new AccessDeniedException("승인 화면을 확인하세요.");
        validateInspectionApproval(args);
        var headers=rows("d_ibs23d",Map.of("corp_gr",c.corp(),"ymd",args.get("ymd"),"dddw",args.get("dddw")));
        return inspectionDetailKey(c,args,headers);
    }

    // 조회 가능한 부서·점검월의 상세행에서만 첨부 키를 읽는다.
    private String inspectionDetailKey(Context c,Map<String,String> args,List<Map<String,Object>> headers) {
        String dept=required(args,"parentDept"), month=required(args,"ym");
        if (headers.stream().noneMatch(r->dept.equals(r.get("bs_cd")) && month.equals(r.get("check_ym"))))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var detail=rows("d_ibs23b",Map.of("corp_gr",c.corp(),"bs_cd",dept,"ym",month));
        return detail.stream().filter(row->List.of("bs_cd","start_ym","gr","gr_seq").stream()
                .allMatch(k->required(args,k).equals(row.get(k))))
                .map(row->Objects.toString(row.get("file_key"),"")).filter(key->!key.isBlank())
                .findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private List<Map<String,Object>> rows(String query, Map<String,String> params) {
        List<Map<String,Object>> rows = sql.selectList(NS+query, params);
        for (var row : rows) row.replaceAll((key,value) -> {
            if (value instanceof Timestamp t) return TIMESTAMP.format(t.toLocalDateTime());
            if (value instanceof java.sql.Date d) return TIMESTAMP.format(d.toLocalDate().atStartOfDay());
            if (value instanceof java.sql.Clob text) {
                try {
                    return text.getSubString(1, Math.toIntExact(text.length()));
                } catch (java.sql.SQLException e) {
                    throw new IllegalStateException("본문을 읽을 수 없습니다.",e);
                }
            }
            return value;
        });
        return rows;
    }
}
