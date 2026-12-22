package com.kfp.aams.domain.dailyadvisory.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class Ja020nImportService {
    private final JdbcTemplate db;
    public record Sheet(String file, String name, boolean single, List<List<String>> rows) {}
    public record Upload(List<Sheet> sheets, Set<String> replace, Set<String> skip) {}
    public record Result(int count, List<String> existing) {}
    record Fund(String code, String broker, String account) {}
    record Stock(String code, String koscom, String group) {}
    private enum Asset {
        STOCK("SJM0JM_SIGA","jusu"), FUND("SJM5SM_SIGA","jwa"), BOND("SCM0CM_SIGA","aekm"), CASH("SHM0HM_SIGA","aekm");
        final String table, units;
        Asset(String table, String units) { this.table = table; this.units = units; }
    }
    private static final List<String> BALANCES = Arrays.stream(Asset.values()).map(a -> a.table).toList();

    @Transactional
    public Result load(String corp, LocalDate ymd, String mode, Upload upload, String login) {
        if (!"2402".equals(corp) || !Set.of("siga", "tr").contains(mode))
            throw new IllegalArgumentException("지원하지 않는 회사 또는 작업입니다.");
        if (upload.sheets() == null || upload.sheets().isEmpty())
            throw new IllegalArgumentException("선택한 파일이 없습니다.");
        Batch batch = new Batch(corp, Date.valueOf(ymd), mode.equals("tr"), login);
        for (Sheet sheet : upload.sheets()) {
            try {
                batch.parse(sheet);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(sheet.file() + " [" + sheet.name() + "] " + e.getMessage());
            }
        }
        return batch.save(upload);
    }

    // PB dw_xlsx 열 번호는 1부터 시작한다.
    record Row(List<String> headers, List<String> cells) {
        int col(String... names) {
            int result = 0;
            for (int i = 0; i < headers.size(); i++) {
                String title = headers.get(i).replaceAll("\\s", "");
                for (String name : names) if (name.equals(title)) result = i + 1;
            }
            return result;
        }
        String at(int col) {
            return col < 1 || col > cells.size() ? "" : cells.get(col - 1).trim().replaceFirst("^'", "");
        }
        String get(String... names) { return at(col(names)); }
        BigDecimal num(String... names) { return number(col(names)); }
        BigDecimal number(int col) {
            String value = at(col).replace(",", "").replace(" ", "");
            if (value.isEmpty() || value.equals("-")) return BigDecimal.ZERO;
            try {
                return new BigDecimal(value.replaceFirst("^\\((.*)\\)$", "-$1"));
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException(col + "열 숫자 형식을 확인하세요.");
            }
        }
        void require(String... names) {
            if (col(names) == 0) throw new IllegalArgumentException(names[0] + " 열이 없습니다.");
        }
    }

    private static String stockCode(String value) {
        String code = value.toUpperCase(Locale.ROOT).replaceFirst("^(00000A|A)", "");
        return code.matches("[0-9]{1,5}") ? "0".repeat(6 - code.length()) + code : code;
    }

    private class Batch {
        final String corp, login;
        final Date date;
        final boolean trade;
        final Map<Fund, List<Runnable>> operations = new TreeMap<>(Comparator.comparing(fund -> fund.code()));
        final List<Runnable> deposits = new ArrayList<>();
        final Map<String, Fund> accounts = new HashMap<>();

        Batch(String corp, Date date, boolean trade, String login) {
            this.corp = corp;
            this.date = date;
            this.trade = trade;
            this.login = login;
        }

        Fund fund(String key, boolean account) {
            String value = account ? key.replace("-", "") : key;
            if (value.isBlank()) return null;
            String condition = account ? "replace(to_decrypts(enc_acct_no),'-','')=?" : "fund_cd=?";
            return accounts.computeIfAbsent(condition + value, k -> {
                List<Fund> funds = db.query("select fund_cd,mg_cd,enc_acct_no from SZM0IA where corp_gr=? and " + condition,
                        (rs, i) -> new Fund(rs.getString(1).trim(), rs.getString(2), rs.getString(3)), corp, value);
                if (funds.size() > 1) throw new IllegalArgumentException("계좌가 중복됩니다.");
                return funds.isEmpty() ? null : funds.getFirst();
            });
        }

        Stock stock(String value, boolean byName, boolean byId) {
            String condition = byId ? "jm_cd=?" : byName ? "? in (jj_fnm,jj_nm,jj_enm)" : "koscom_cd=?";
            List<Stock> stocks = db.query("select jm_cd,koscom_cd,danc_gb from SJM0JJ where " + condition
                    + (byId ? "" : " and danc_gb in ('A','C','D','G','X')"),
                    (rs, i) -> new Stock(rs.getString(1), rs.getString(2), rs.getString(3)), value);
            if (stocks.size() != 1) throw new IllegalArgumentException("종목 확인 필요 [" + value + "]");
            return stocks.getFirst();
        }

        void parse(Sheet sheet) {
            var rows = sheet.rows();
            String file = sheet.file();
            boolean deposit = !trade && file.contains("#0885");
            boolean pair = trade && (file.contains("#0711") || file.contains("#0292"));
            boolean special = trade && (file.contains("#0712") || file.contains("#1518"));
            if (rows == null || rows.size() < (pair ? 4 : 2)) throw new IllegalArgumentException("자료가 없습니다.");
            String key = sheet.name().trim();
            if (sheet.single() && key.regionMatches(true, 0, "sheet", 0, 5)) {
                String base = file.replaceFirst("\\.[^.]+$", "");
                key = base.substring(base.lastIndexOf('_') + 1).trim();
            }
            Fund master = deposit ? null : fund(key, false);
            if (master == null && trade) master = fund(key, true);
            if (master == null && !deposit && (!trade || pair || rows.getFirst().stream().noneMatch(h -> h.replace(" ", "").equals("계좌번호"))))
                throw new IllegalArgumentException("시트명 또는 파일명(증권사명(#화면번호)_관리번호)을 확인하세요.");
            boolean korea = special && master != null && "00003".equals(master.broker());
            boolean hana = special && master != null && "00016".equals(master.broker());
            int before = count();
            for (int i = pair || korea ? 2 : 1; i < rows.size(); i += pair ? 2 : 1) {
                Row row = new Row(rows.getFirst(), rows.get(i));
                if (row.cells().stream().allMatch(text -> text.isBlank())) continue;
                try {
                    if (deposit) deposit(row);
                    else if (!trade) balance(master, row, file.contains("#0717"));
                    else if (korea) korea(master, row);
                    else if (hana) hana(master, row);
                    else {
                        if (pair && i + 1 >= rows.size()) throw new IllegalArgumentException("체결 두 번째 행이 없습니다.");
                        transaction(master, row, pair ? new Row(rows.get(1), rows.get(i + 1)) : null);
                    }
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException((i + 1) + "행 " + e.getMessage());
                }
            }
            if (before == count()) throw new IllegalArgumentException("처리 가능한 자료가 없습니다.");
        }

        int count() {
            return deposits.size() + operations.values().stream().mapToInt(items -> items.size()).sum();
        }

        void add(Fund fund, Runnable action) {
            operations.computeIfAbsent(fund, f -> new ArrayList<>()).add(action);
        }

        // wf_2402_meme 한투 매입·매도 동시 표기, 수수료는 한 번만 반영
        void korea(Fund fund, Row row) {
            if (row.at(2).isEmpty() || row.at(2).contains("합계")) return;
            BigDecimal buy = row.number(4), sell = row.number(7);
            if (buy.signum() <= 0 && sell.signum() <= 0) return;
            Stock stock = stock(stockCode(row.at(2)), false, false);
            if (buy.signum() > 0) order(fund, stock, "J", buy, row.number(5), row.number(9), BigDecimal.ZERO);
            if (sell.signum() > 0) order(fund, stock, "K", sell, row.number(8),
                    buy.signum() > 0 ? BigDecimal.ZERO : row.number(9), row.number(10));
        }

        void hana(Fund fund, Row row) {
            if (row.at(1).isEmpty() || Set.of("소계", "합계", "총합계").contains(row.at(1))) return;
            String side = side(row.at(2));
            if (side != null) order(fund, stock(row.at(1), true, false), side,
                    row.number(3), row.number(5), row.number(6), row.number(7));
        }

        String side(String text) {
            String s = text.replace(" ", "");
            return s.contains("매도") ? "K" : s.contains("매수") ? "J" : null;
        }

        // wf_2402_meme 일반 양식 및 wf_2402_meme2 하나/DB 두 줄 양식
        void transaction(Fund master, Row r, Row next) {
            int direction = next == null ? r.col("매매","구분","거래종류","매도구분") : r.col("매도수");
            if (direction == 0) direction = r.col("거래구분");
            String text = r.at(direction);
            if (text.length() == 1 && next == null) text = r.at(direction + 1);
            String side = side(text);
            if (side == null) return;
            int day = r.col("주문일자","일자","거래일","매매일","거래일자");
            if (day > 0 && !matchesDay(r.at(day))) throw new IllegalArgumentException("LOAD기준일과 거래일자가 다릅니다.");
            Fund f = master != null ? master : fund(r.get("계좌번호"), true);
            if (f == null) throw new IllegalArgumentException("계좌번호를 확인하세요.");
            String code = r.get("종목코드","종목번호");
            Stock stock = code.isEmpty() ? stock(r.get("종목명"), true, false) : stock(stockCode(code), false, false);
            BigDecimal qty = r.num("체결수량","수량","거래수량","매매수량");
            BigDecimal amount = r.num("체결금액","거래대금","거래금액","금액","약정금액");
            BigDecimal tax = r.num("세금","제세금","거래세","세금합계");
            BigDecimal fee = r.num("수수료");
            if (next != null) {
                if (next.col("수량") > 0) qty = next.num("수량");
                if (amount.signum() == 0) amount = next.num("정산금액","약정금액");
                if (next.col("거래세") > 0) tax = next.num("거래세");
                tax = tax.add(next.num("농특세"));
                fee = next.num("수수료");
            }
            order(f, stock, side, qty, amount, fee, tax);
        }

        boolean matchesDay(String text) {
            LocalDate expected = date.toLocalDate();
            if (text.equals(expected.format(DateTimeFormatter.BASIC_ISO_DATE))) return true;
            String normalized = text.replace('.', '/').replace('-', '/');
            // Excel CSV의 월/일/연도 단축 날짜도 기준일과 직접 대조한다.
            return normalized.equals(expected.format(DateTimeFormatter.ofPattern("yyyy/M/d")))
                    || normalized.equals(expected.format(DateTimeFormatter.ofPattern("yyyy/MM/dd")))
                    || normalized.equals(expected.format(DateTimeFormatter.ofPattern("M/d/yy")))
                    || normalized.equals(expected.format(DateTimeFormatter.ofPattern("MM/dd/yy")));
        }

        void order(Fund f, Stock stock, String side, BigDecimal qty, BigDecimal amount, BigDecimal fee, BigDecimal tax) {
            if (qty.signum() <= 0 || amount.signum() <= 0) throw new IllegalArgumentException("체결수량과 금액을 확인하세요.");
            add(f, () -> db.update("""
                    insert into SJT1JG (corp_gr,tr_ymd,tr_cd,fund_cd,tr_co_cd,jm_cd,offer_no,tr_jusu,tr_aek,
                        enc_acct_no,koscom_cd,danc_gb,susu,tax,sudo_ymd,load_time,load_user,status)
                    select ?,?,?,?,?,?,nvl(max(offer_no),0)+1,?,?,?,?,?,?,?,f_trade_ymd(?,'+2'),sysdate,'JA020N',null
                      from SJT1JG where corp_gr=? and tr_ymd=? and tr_cd=? and fund_cd=? and tr_co_cd=? and jm_cd=?
                    """, corp,date,side,f.code(),f.broker(),stock.code(),qty,amount,f.account(),stock.koscom(),
                    stock.group(),fee,tax,date,corp,date,side,f.code(),f.broker(),stock.code()));
        }

        void deposit(Row r) {
            String acct = r.get("계좌번호");
            if (acct.isBlank() || acct.startsWith("합")) return;
            Fund f = fund(acct, true);
            if (f == null) throw new IllegalArgumentException("계좌번호를 확인하세요.");
            for (String title : List.of("예수금","D2예수금","주식평가금액","채권평가금액","펀드평가금액","투자자산평가총액"))
                r.require(title);
            // PB #0885 ldc_map[9] (펀드평가금액) -> RP_AEK
            BigDecimal t0 = r.num("예수금"), t2 = r.num("D2예수금"), stock = r.num("주식평가금액"),
                    bond = r.num("채권평가금액"), rp = r.num("펀드평가금액"), total = r.num("투자자산평가총액");
            deposits.add(() -> {
                lock(f);
                if (db.update("""
                        update SHT0YE set t0_aek=?,t2_aek=?,stock_aek=?,bond_aek=?,rp_aek=?,tot_aek=?,bigo='w_sht0ye'
                         where corp_gr=? and tr_ymd=? and fund_cd=? and tr_co_cd=? and enc_acct_no=?
                        """, t0,t2,stock,bond,rp,total,corp,date,f.code(),f.broker(),f.account()) == 0)
                    db.update("""
                        insert into SHT0YE (corp_gr,tr_ymd,fund_cd,tr_co_cd,enc_acct_no,t0_aek,t1_aek,t2_aek,
                        stock_aek,bond_aek,rp_aek,cash_aek,tot_aek,bigo,load_dt,fund_aek)
                        values (?,?,?,?,?,?,0,?,?,?,?,0,?,'w_sht0ye',sysdate,0)
                        """,corp,date,f.code(),f.broker(),f.account(),t0,t2,stock,bond,rp,total);
            });
        }

        // wf_2402 종목별 잔고
        void balance(Fund f, Row r, boolean hana) {
            String type = r.get("유가종류","유가구분","종목구분","구분");
            String code = hana ? r.at(9) : r.get("종목번호","종목코드");
            if (!hana && r.col("종목번호","종목코드") == 0) {
                String name = r.get("종목명");
                if (name.startsWith("합") || name.isEmpty()) return;
                if (!name.endsWith(")") || !name.contains("(")) throw new IllegalArgumentException("종목코드가 없습니다.");
                code = name.substring(name.lastIndexOf('(') + 1, name.length() - 1).trim();
            }
            if (code.startsWith("합") || code.startsWith("소계") || code.startsWith("총합계")) return;
            if (code.isBlank()) {
                if (r.num("평가금액","주식평가금액","원화평가금액").signum() != 0 && !r.get("종목명").contains("합계"))
                    throw new IllegalArgumentException("종목코드가 없습니다.");
                return;
            }
            code = code.toUpperCase(Locale.ROOT);
            if (code.matches("[0-9]{1,5}")) code = stockCode(code);
            r.require("보유수량","잔고수량","수량","체결잔고");
            r.require("평가금액","주식평가금액","원화평가금액");
            r.require("매입금액","장부금액","평균매입금액","취득가격");
            BigDecimal qty = r.num("보유수량","잔고수량","수량","체결잔고");
            BigDecimal price = r.num("취득가격");
            int cost = r.col("매입금액","장부금액","평균매입금액");
            BigDecimal amount = cost > 0 ? r.number(cost) : qty.multiply(price).setScale(0, RoundingMode.DOWN);
            BigDecimal value = r.num("평가금액","주식평가금액","원화평가금액");
            if (code.startsWith("KRZ") || Set.of("KR","KRW").contains(code)
                    || Set.of("현금","신탁","발행어음").contains(type) || type.contains("RP")) {
                boolean cash = Set.of("KR","KRW","009902").contains(code);
                List<String> matches = cash
                        ? db.queryForList("select jm_cd from SHM0HJ where corp_gr=? and cash_cd='90' and sanghw_ymd>=? and rownum=1",
                            String.class,corp,date)
                        : db.queryForList("select jm_cd from SHM0HJ where corp_gr=? and ksd_jm_cd=? and nvl(fund_cd,?)=? and sanghw_ymd<?",
                            String.class,corp,code,f.code(),f.code(),date);
                if (cash && matches.isEmpty()) throw new IllegalArgumentException("예금 종목을 확인하세요.");
                if (value.signum() > 0 && amount.signum() == 0) qty = amount = value.subtract(r.num("평가손익"));
                add(f, holding(Asset.CASH, f, matches.isEmpty() ? code : matches.getFirst(), qty, amount, value,
                        type.equals("신탁") ? value : BigDecimal.ZERO));
            } else if (code.startsWith("A") || code.length() == 6 || type.equals("주식")) {
                String koscom = code.startsWith("A") ? code.substring(1) : code;
                Stock stock = stock(koscom, false, koscom.length() == 12);
                Runnable position = holding(Asset.STOCK, f, stock.code(), qty, amount, value, null);
                int closing = r.col("평가가격","현재가","종가","평균단가");
                BigDecimal close = r.number(closing);
                add(f, () -> {
                    position.run();
                    if (closing > 0) savePrice(stock.koscom(), close);
                });
            } else if (code.startsWith("KR5") || type.equals("수익증권")) {
                add(f, holding(Asset.FUND, f, code, qty, amount, value, null));
            } else {
                List<String> matches = db.queryForList("select jm_cd from SCM0CJ where corp_gr=? and jm_cd like '%'||substr(?,2)||'%' and rownum=1",
                        String.class,corp,code);
                if ("00008".equals(f.broker()) || "00002".equals(f.broker())) qty = qty.movePointRight(3);
                if ("00020".equals(f.broker())) {
                    r.require("취득가격");
                    amount = qty.multiply(price).movePointLeft(4);
                }
                add(f, holding(Asset.BOND, f, matches.isEmpty() ? code : matches.getFirst(), qty, amount, value, null));
            }
        }

        void savePrice(String koscom, BigDecimal close) {
            if (db.update("update SJT0TG set close=?,mod_dt=sysdate where corp_gr=? and ymd=? and koscom_cd=?",
                    close,corp,date,koscom) == 0)
                db.update("insert into SJT0TG(corp_gr,ymd,koscom_cd,close,mod_dt) values(?,?,?,?,sysdate)",
                        corp,date,koscom,close);
        }

        Runnable holding(Asset kind, Fund f, String code, BigDecimal qty, BigDecimal amount, BigDecimal value, BigDecimal trust) {
            String table = kind.table, units = kind.units;
            return () -> {
                if ((kind == Asset.FUND || kind == Asset.BOND) && db.update("update " + table + " set " + units + "=nvl(" + units
                        + ",0)+?,chui_aek=nvl(chui_aek,0)+?,siga_aek=nvl(siga_aek,0)+?,ip_dt=sysdate"
                        + " where corp_gr=? and ymd=? and fund_cd=? and jm_cd=?" + (kind == Asset.BOND ? " and buy_date='%'" : ""),
                        qty,amount,value,corp,date,f.code(),code) > 0) return;
                String extra = kind == Asset.BOND ? ",buy_date" : kind == Asset.CASH ? ",trust_aek" : "";
                List<Object> params = new ArrayList<>(List.of(corp,date,f.code(),code,qty,amount,value));
                if (kind == Asset.BOND) params.add("%");
                if (kind == Asset.CASH) params.add(trust);
                db.update("insert into " + table + "(corp_gr,ymd,fund_cd,jm_cd," + units
                        + ",chui_aek,siga_aek,ip_user,ip_dt" + extra + ") values(?,?,?,?,?,?,?,'SIGA',sysdate"
                        + (extra.isEmpty() ? "" : ",?") + ")", params.toArray());
            };
        }

        void lock(Fund f) {
            db.queryForObject("select fund_cd from SZM0IA where corp_gr=? and fund_cd=? for update", String.class,corp,f.code());
        }

        void status(String message) {
            db.update("insert into LOAD_STATUS(corp_gr,load_date,ip_user,load_ok,load_naye,load_ymd) values(?,sysdate,?,'0',?,?)",
                    corp,login,message,date);
        }

        Result save(Upload upload) {
            if (upload.skip() != null) operations.keySet().removeIf(f -> upload.skip().contains(f.code()));
            List<String> existing = new ArrayList<>();
            for (Fund f : operations.keySet()) {
                lock(f);
                if (!trade && (upload.replace() == null || !upload.replace().contains(f.code()))) {
                    for (String table : BALANCES) {
                        if (db.queryForObject("select count(*) from " + table + " where corp_gr=? and ymd=? and fund_cd=?",
                                Integer.class,corp,date,f.code()) > 0) {
                            existing.add(f.code());
                            break;
                        }
                    }
                }
            }
            if (!existing.isEmpty()) return new Result(0, existing);
            operations.forEach((f, actions) -> {
                if (trade) {
                    db.update("delete from SJT1JG where corp_gr=? and tr_ymd=? and fund_cd=? and load_user='JA020N'",
                            corp,date,f.code());
                } else {
                    for (String table : BALANCES)
                        db.update("delete from " + table + " where corp_gr=? and ymd=? and fund_cd=?",corp,date,f.code());
                }
                actions.forEach(action -> action.run());
                status(f.code() + (trade ? " 체결 " : " 잔고 ") + actions.size() + "건 LOAD");
            });
            deposits.forEach(action -> action.run());
            if (!deposits.isEmpty()) status("#0885 계좌잔고 " + deposits.size() + "건 LOAD");
            return new Result(count(), List.of());
        }
    }
}
