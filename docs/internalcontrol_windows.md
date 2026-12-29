# 내부통제 Window 연결 현황

메뉴의 PGM_ID를 소문자로 변환한 /views/{id} 경로로 연다. W_IBS20A는 전용 컨트롤러를 사용한다. 나머지 69개 화면은 ControlWindowController에서 views/internalcontrol/{id}.html로 연결한다.

각 HTML에서 조회 조건, DataWindow 열과 양식, Tabulator 생성, 조회·초기화, 편집 및 보고서 이벤트를 관리한다. 팝업을 호출하는 화면은 해당 팝업 HTML의 popupColumns 조각을 사용한다. 공통 편집기, 표시 형식, 통신 처리는 control_grid.js에 있고 공통 스타일은 internalcontrol.css에 있다. 서버의 조회 대상과 권한은 windows.json, 저장 가능 범위는 edit.json에서 관리한다.

메뉴 번호와 화면명은 2026-12-28 FW_PGM_MST 등록 기준이다. 활성 메뉴 65건이 Window 64개에 연결된다. W_IBS23B는 두 경로에 등록되어 있다. W_ICMS00C는 12월 28일 기준 미등록이며 12월 29일 ICMS00.pbl의 RCHK 화면으로 구현했다. 번호가 없는 항목의 실제 등록 여부는 [메뉴 점검 SQL](internalcontrol_menu_check.sql)로 확인할 수 있다. 팝업은 상위 메뉴 권한으로 호출한다. 신규 메뉴나 권한은 DB에 자동 등록하지 않는다.

| 라이브러리 | 메뉴 번호 | Window | 화면명 | 조회 조건 | 목록 / 상세 / 보고서 | 구현 범위 |
|---|---|---|---|---|---|---|
| SYIBS20 | 00257 | `W_IBS20A` | 광고심사 등록 | dc_yyyy_dddw2 | d_ibs20a_1~4 | 기존 전용 화면 |
| SYIBS20 | 00235 | `W_IBS20B` | 재산상 이익 제공/수령 승인신청 | dc_ftymd_dddw2 | d_ibs20b_1 / d_ibs20b_d1 | 입력·수정·삭제 |
| SYIBS20 | 00254 | `W_IBS20B_APPROVAL` | 재산상 이익 제공/수령 승인 | dc_ftymd_dddw2 | d_ibs20b_approval / rd_ibs20b_ | 승인·확인 저장 |
| SYIBS20 | 00258 | `W_IBS20B_COMP` | 재산상 이익 제공/수령 조회 | dc_ftymd_dddw2 | d_ibs20b_1_comp | 입력·수정·삭제 |
| SYIBS20 | 00233 | `W_IBS20C` | 금융거래정보 요구/제공 등록 | dc_ymd_dddw | d_ibs20c1 / d_ibs20c2 | 입력·수정·삭제 |
| SYIBS20 | 00236 | `W_IBS20D` | 정보제공 요청 등록 | dc_ftymd_dddw | d_ibs20d | 입력·수정·삭제 |
| SYIBS20 | 00255 | `W_IBS20D_APPROVAL` | 정보제공 요청서 승인 | dc_ftymd | d_ibs20d_approval | 승인·확인 저장 |
| SYIBS20 | 00244 | `W_IBS20E` | 정보제공 현황 | dc_ftymd_dddw | rd_ibs20e | 보고서 |
| SYIBS20 | 00234 | `W_IBS20F` | 사전승인요청 | dc_ftymd_dddw | d_ibs20f_1 / d_ibs20f_2 | 당일 신청 등록·삭제 및 저장된 신청의 종목 입력·수정·삭제 |
| SYIBS20 | — | `W_IBS20F_POPUP` | 종목 검색 | stock | d_ibs20f_popup1 | 팝업 |
| SYIBS20 | 00259 | `W_IBS20G` | 누적투자한도 조회(연간,누적) | dc_ftmm_dddw2 | d_ibs20g | 조회 |
| SYIBS20 | 00256 | `W_IBS20G_APPROVAL` | 누적투자한도 조회 | dc_ftmm | d_ibs20g_l / d_ibs20g | 조회 |
| SYIBS21 | 00230 | `W_IBS21A` | 연간납임한도 조회 | dc_dddw_ym | d_ibs21a | 조회 |
| SYIBS21 | 00247 | `W_IBS21A_APPROVAL` | 연간납입한도 조회 | dc_dddw_ym | d_ibs21a_l / d_ibs21a | 조회 |
| SYIBS21 | 00222 | `W_IBS21B` | 계좌신고 | dc_ftmm_dddw2 | d_ibs21b_1 / d_ibs21b_2 | 입력·수정·삭제 |
| SYIBS21 | 00246 | `W_IBS21B_APPROVAL` | 계좌신고 승인 | dc_ftymd_dddw2 | d_ibs21b_approval / rd_ibs21b | 승인·확인 저장 |
| SYIBS21 | 00253 | `W_IBS21C_APPROVAL` | 계좌보유현황 출력 | dc_ymd | rd_ibs21c | 보고서 |
| SYIBS21 | 00227 | `W_IBS21D` | 일별 잔고 조회 | dc_ymd_dddw | d_ibs21d | 조회 |
| SYIBS21 | 00250 | `W_IBS21D_APPROVAL` | 월말기준 잔고(결제일기준) | dc_dddw_ym | d_ibs21d_l / d_ibs21d_approval | 자료 생성 |
| SYIBS21 | 00229 | `W_IBS21E` | 월말기준 잔고출력 | dc_ym_dddw3 | rd_ibs21e | 보고서 |
| SYIBS21 | 00224 | `W_IBS21F` | 매매내역 등록 | dc_ftmm_dddw2 | d_ibs21f1 | 입력·수정·삭제 |
| SYIBS21 | 00225 | `W_IBS21F2` | 입/출금 등록 | dc_ftmm_dddw2 | d_ibs21f2 | 입력·수정·삭제 |
| SYIBS21 | 00251 | `W_IBS21F_APPROVAL` | 사전승인 | dc_ftmm_dddw2 | d_ibs21f_approval / rd_ibs21f | 승인·확인 저장 |
| SYIBS21 | 00245 | `W_IBS21F_APPROVAL2` | 매매내역 조회 | dc_ftmm | d_ibs21f_approval21 / d_ibs21f_approval22 | 조회 |
| SYIBS21 | 00232 | `W_IBS21G` | 임직원 매매회전율 (분기보고자) | dc_dddw_ym | d_ibs21g | 조회 |
| SYIBS21 | 00248 | `W_IBS21G_APPROVAL` | 임직원 매매회전율 (분기보고자) 준법감시인 | dc_dddw_ym | d_ibs21g_l / d_ibs21g | 조회 |
| SYIBS21 | 00231 | `W_IBS21H` | 사전승인 및 체결내역출력 | dc_ftmm_dddw2 | rd_ibs21h | 보고서 |
| SYIBS21 | 00252 | `W_IBS21H_APPROVAL` | 사전승인 및 체결내역 출력 | dc_ftmm_dddw2 | rd_ibs21h | 보고서 |
| SYIBS21 | 00260 | `W_IBS21J` | 임직원 매매회전율 평가기준금액 등록 | dc_yyyy | d_ibs21j | 연간 계좌 자동 구성 및 입력·수정·삭제 |
| SYIBS21 | 00228 | `W_IBS21K` | 사전승인 내역출력 | dc_ftmm_dddw2 | rd_ibs21k | 보고서 |
| SYIBS21 | 00249 | `W_IBS21K_APPROVAL` | 사전승인 및 체결내역 조회 | dc_ftmm_dddw2 | d_ibs21k_approval1 / d_ibs21k_approval2 | 조회 |
| SYIBS21 | 00226 | `W_IBS21M` | 임직원 매매용 종목관리 |  | d_ibs21m | 조회 |
| SYIBS21 | 00223 | `W_IBS21N` | 금융투자상품 매매 및 사전승인 내역 (임직원개인매매사전신고) 리포트출력 | dc_ftmm_dddw2 | rd_ibs21n | 보고서 |
| SYIBS22 | 00203 | `W_IBS22A1` | 동의서 내용등록 | dc_dddw_ym | d_ibs22a | 입력·수정·삭제, 최근 점검내용 복사 |
| SYIBS22 | 00208 | `W_IBS22A1_APPROVAL` | 동의서 승인 | dc_ymd_dddw | d_ibs22a_approval / rd_ibs22a1 | 승인·확인 저장, 범위확인 |
| SYIBS22 | 00206 | `W_IBS22A1_APPROVAL2` | 동의서 조회 | dc_ftmm_dddw2 | d_ibs22a_approval2 | 조회 |
| SYIBS22 | 00204 | `W_IBS22A2` | 준법서약서 내용등록 | dc_dddw_ym | d_ibs22a | 입력·수정·삭제, 최근 점검내용 복사 |
| SYIBS22 | 00210 | `W_IBS22A2_APPROVAL` | 준법서약서 승인 | dc_ymd_dddw | d_ibs22a_approval / rd_ibs22a2 | 승인·확인 저장, 범위확인 |
| SYIBS22 | 00205 | `W_IBS22A3` | 내부통제 내용등록 | dc_dddw_ym | d_ibs22a | 입력·수정·삭제, 최근 점검내용 복사 |
| SYIBS22 | 00212 | `W_IBS22A3_APPROVAL` | 자가진단보고서 승인 | dc_ymd_dddw | d_ibs22a_approval / rd_ibs22a3 | 승인·확인 저장, 범위확인 |
| SYIBS22 | 00207 | `W_IBS22B1` | 동의서 일정생성 | dc_dddw_ym | d_ibs22b | 자료 생성 |
| SYIBS22 | 00209 | `W_IBS22B2` | 준법서약서 일정생성 | dc_dddw_ym | d_ibs22b | 자료 생성 |
| SYIBS22 | 00211 | `W_IBS22B3` | 자가진단보고서 일정생성 | dc_dddw_ym | d_ibs22b | 자료 생성 및 미승인 보고서 삭제 |
| SYIBS22 | 00219 | `W_IBS22C` | 동의서 서명 | dc_dddw_ym | d_ibs22c / rd_ibs22a1 | 승인·확인 저장 |
| SYIBS22 | 00214 | `W_IBS22D` | 준법서약서 서명 |  | d_ibs22d / rd_ibs22a2 | 승인·확인 저장 |
| SYIBS22 | 00218 | `W_IBS22E` | 자가진단보고서 등록 | dc_dddw_ym | d_ibs22e1 / d_ibs22e2 | 점검 답변·확인 저장 |
| SYIBS22 | 00220 | `W_IBS22F` | 내부통제 점검리스트 |  | d_ibs22f_1 / d_ibs22f_2 | 입력·수정·삭제 |
| SYIBS22 | 00217 | `W_IBS22G` | 내부통제 점검 | dc_ymd_dddw | d_ibs22g | 주기별 점검 입력 |
| SYIBS22 | 00216 | `W_IBS22G_APPROVAL` | 내부통제 승인 | dc_ymd_dddw2 | d_ibs22g_approval | 승인·확인 저장 |
| SYIBS22 | 00213 | `W_IBS22H` | 증명서 제출일정 생성 | dc_dddw_ym | d_ibs22h | 자료 생성 |
| SYIBS22 | 00215 | `W_IBS22I` | 잔고(거래내역) 증명서 등록 | dc_ym_dddw3 | d_ibs22i | 조회 |
| SYIBS22 | 00221 | `W_IBS22I_APPROVAL` | 잔고(거래내역) 증명서 등록 | dc_ym_dddw3 | d_ibs22i_approval | 조회 |
| SYIBS23 | 00242 | `W_IBS23A` | 내부통제 체크리스트 항목등록 |  | d_ibs23a | 입력·수정·삭제 |
| SYIBS23 | — | `W_IBS23A_ROLE` | 점검 대상 부서 |  | d_ibs23a_role | 팝업 |
| SYIBS23 | 00239, 00265 | `W_IBS23B` | 내부통제 체크리스트 | dc_ym_dddw3 | d_ibs23b / d_ibs23b_2 | 점검 답변·확인 저장 |
| SYIBS23 | 00241 | `W_IBS23C` | 내부통제 체크리스트 항목생성 | dc_dddw_ym | d_ibs23c | 조회·자료 생성 |
| SYIBS23 | 00243 | `W_IBS23D` | 내부통제 체크리스트 승인 및 관리 | dc_ymd_dddw | d_ibs23d / d_ibs23b | 승인·확인 저장, 범위확인 |
| SYIBS23 | 00240 | `W_IBS23E` | 내부통제 조회 (부문장) | dc_ym_dddw3 | d_ibs23e / d_ibs23b | 조회 |
| SYIBS23 | 00237 | `W_IBS23F` | 신청내역 화면별 건수 | dc_ftymd | d_ibs23f | 조회 |
| SYIBS23 | 00238 | `W_IBS23F_APPROVAL` | 신청내역 화면별 건수 | dc_ftymd | d_ibs23f_approval | 조회 |
| ICMS00 | — | `W_BATCH` | 일괄작업 등록 |  | d_batch | 입력·수정·삭제 |
| ICMS00 | — | `W_BATCH_RUN` | 일괄작업 실행 | dc_ftymd | d_batch_run | 조회 |
| ICMS00 | — | `W_BATCH_RUN_APPROVAL` | 일괄작업 승인 | dc_ftymd | d_batch_run_approval | 조회 |
| ICMS00 | 00267 | `W_COMP_CHECK_INP` | 근거규정 체크리스트 등록 | department | d_comp_check_1 / d_comp_check_2 | 입력·수정·삭제 |
| ICMS00 | 00268 | `W_COMP_CHECK_LIST` | 근거규정 체크리스트 조회/수정 | department | d_comp_check | 입력·수정·삭제 |
| ICMS00 | 00266 | `W_IBS10K` | 회의(통신)록 등록 | dc_ftymd_dddw | d_ibs10k1 / d_ibs10k2 | 입력·수정·삭제 |
| ICMS00 | 00269 | `W_IBS10K_APPROVAL` | 회의(통신)록 승인 | dc_ftymd_dddw | d_ibs10k_approval / d_ibs10k2 | 승인·확인 저장 |
| ICMS00 | 00272 | `W_ICMS00A` | 직책별 책무관리 |  | d_icms00a_1 / d_icms00a_2 | 연결 설정·해제 |
| ICMS00 | 00273 | `W_ICMS00B` | 책무별 법규관리 |  | d_icms00b_1 / d_icms00b_2 | 연결 설정·해제 |
| ICMS00 | — | `W_ICMS00C` | 책무 세부항목 관리 | 책무규모 | d_icms00c_1 | 입력·복사·수정·삭제 |

## 적용 및 검증 범위

- 조회 조건은 공통 filter 조각, AamsCalendar, f_dddwctl, filter.js를 사용한다. 조회와 초기화는 ButtonRole 및 button.js의 화면별 정책을 적용한다. 신규 저장 화면은 AamsCudManager를 사용한다. 표의 입력·수정·삭제는 기본 목록의 처리를 의미한다. 기존 키 변경, 개별 화면의 자동 생성, 모든 세부 이벤트까지 포함하지 않는다.
- 상세 양식은 HTML의 data-form 템플릿에 원본 라벨과 필드 위치를 지정한다. 보고서 창은 AamsReport에 연결했으며 MRD 파일과 실제 출력 결과, 전자서명 및 문서 이미지는 확인하지 않았다.
- W_BATCH_RUN 계열 일괄 실행은 구현 범위에서 제외되어 있다.
- W_IBS22G와 W_IBS22I는 저장된 점검 행의 첨부파일을 처리하며 승인 화면에서는 조회만 제공한다. W_IBS22I의 PDF는 브라우저에서 미리 본다. Oracle BLOB 연동과 기존 파일 호환성은 검증하지 않았다.
- W_IBS21F 잔고 재생성과 W_IBS21D_APPROVAL 잔고 생성은 Oracle 프로시저의 인자와 반환값을 운영 적용 전에 확인해야 한다.
- 조회 전에 원본 프로시저를 호출하는 W_IBS20G, W_IBS21A, W_IBS21G 및 승인 화면과 W_IBS21K_APPROVAL은 Oracle에서 프로시저 인자와 임시 결과의 세션 격리를 검증해야 한다. 실제 DB에 저장·승인·실행 테스트를 수행하지 않았다.
- ControlWindowTests는 PB 목록과 실제 Spring 경로, Thymeleaf 렌더링, 매퍼 등록, 모의 조회 및 승인 권한을 검사한다. -DexportWindows=true 옵션은 target/control-window-test에 테스트용 HTML을 저장한다.
