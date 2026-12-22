package com.kfp.aams.domain.dailyadvisory.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** w_ja010f.wf_load, wf_2203, wf_2402. Column and row numbers start at 1. */
public record Ja010fImport(String corpGr, LocalDate ymd, String trCoCd, List<List<String>> rows) {
    public record Balance(int line, String account, String fund, BigDecimal t0, BigDecimal t1,
                          BigDecimal t2, BigDecimal stock, BigDecimal bond, BigDecimal rp, BigDecimal total) {}
    public record Result(int loaded, List<Integer> skipped) {}

    private String cell(int line, int column) {
        if (column == 0 || line > rows.size()) return "";
        var row = rows.get(line - 1);
        if (row == null || column > row.size() || row.get(column - 1) == null) return "";
        return row.get(column - 1).strip();
    }

    private BigDecimal amount(int line, int column) {
        String text = cell(line, column);
        if (text.isEmpty() || text.equals("-")) return BigDecimal.ZERO;
        if (!text.matches("[+-]?(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+)(?:[.][0-9]+)?"))
            throw new IllegalArgumentException(line + "행 " + column + "열 금액을 확인하세요.");
        return new BigDecimal(text.replace(",", ""));
    }

    private void requireAmount(int line, int... columns) {
        for (int column : columns) if (!cell(line, column).isEmpty()) return;
        throw new IllegalArgumentException(line + "행에 금액이 없습니다. 파일 양식을 확인하세요.");
    }

    List<Balance> parse() {
        if (corpGr == null || ymd == null || rows == null || rows.size() < 2 || rows.size() > 50001)
            throw new IllegalArgumentException("회사, LOAD일자 및 파일의 데이터 행을 확인하세요. (최대 50,000행)");
        List<Balance> balances = new ArrayList<>();
        var zero = BigDecimal.ZERO;
        switch (corpGr) {
            case "2201", "2202" -> {
                if (trCoCd == null || !Set.of("00010","00020","00050","00056").contains(trCoCd))
                    throw new IllegalArgumentException("지원하는 개별 증권사를 선택하세요.");
                // 계좌, T0, T1, T2, 주식, RP, 합계. 0은 양식에 없는 열.
                int[] c = switch (trCoCd) {
                    case "00010" -> new int[]{1,0,0,4,5,0,6};
                    case "00020" -> new int[]{2,5,6,7,8,12,13};
                    case "00050" -> new int[]{2,4,5,6,7,0,8};
                    default -> new int[]{1,3,4,5,6,0,8};
                };
                for (int i = 2; i <= rows.size() && !cell(i,1).isEmpty(); i++) {
                    requireAmount(i,c[1],c[2],c[3],c[4],c[5],c[6]);
                    balances.add(new Balance(i,cell(i,c[0]),"",amount(i,c[1]),amount(i,c[2]),
                            amount(i,c[3]),amount(i,c[4]),zero,amount(i,c[5]),amount(i,c[6])));
                }
            }
            case "2203" -> {
                if ("관리번호".equals(cell(1,2))) {
                    for (int i = 2; i <= rows.size(); i++) {
                        String account = cell(i,11).replace("-", "");
                        if (account.isEmpty() && cell(i,2).isEmpty()) continue;
                        requireAmount(i,4,7,8,10);
                        balances.add(new Balance(i,account,cell(i,2),amount(i,4),zero,zero,
                                amount(i,7),amount(i,8),zero,amount(i,10)));
                    }
                } else {
                    for (int i = 3; i <= rows.size(); i += 2) {
                        String account = cell(i+1,4).replace("-", "");
                        if (account.isEmpty() && cell(i,5).isEmpty()) continue;
                        requireAmount(i,5,6,8);
                        balances.add(new Balance(i,account,"",amount(i,6),zero,amount(i+1,6),
                                amount(i,8),amount(i+1,8),zero,amount(i,5)));
                    }
                }
            }
            case "2402" -> {
                int fund = 0, t2 = 0;
                for (int col = 1; col <= 10; col++) {
                    String header = cell(1,col).replace(" ", "");
                    if (header.equals("관리번호")) fund = col;
                    else if (header.contains("D+2")) t2 = col;
                }
                if (fund == 0 || t2 == 0) throw new IllegalArgumentException("첫 10열에서 관리번호와 D+2 열을 확인하세요.");
                for (int i = 2; i <= rows.size(); i++) {
                    if (cell(i,fund).isEmpty()) continue;
                    requireAmount(i,t2);
                    balances.add(new Balance(i,"",cell(i,fund),zero,zero,amount(i,t2),zero,zero,zero,zero));
                }
            }
            default -> throw new IllegalArgumentException("예수금 LOAD 양식이 등록되지 않은 회사입니다.");
        }
        if (balances.isEmpty()) throw new IllegalArgumentException("LOAD할 자료가 없습니다. 파일 양식을 확인하세요.");
        return balances;
    }
}
