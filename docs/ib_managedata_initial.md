# 조회조건에 일자 입력란이 없는 화면의 ib_managedata 초기값

2026-12-21 확인. 웹 조회 조건에 일 단위 날짜나 기간 입력란이 없는 화면을 대상으로 PowerBuilder 창 선언과 부모 창을 대조했다. 연도·월 선택과 상세 입력란의 날짜는 제외했다.

- TRUE 54개, FALSE 16개, 선언 없음 11개
- 초기값은 버튼 권한을 부여하지 않는다. 사용자 권한과 화면별 조회 조건에 따른 제한을 함께 적용한다.
- 선언이 없으면 기존 웹 권한 처리를 유지한다.
- PB의 dc_ymd_dddw를 사용해도 웹에서 회사나 코드만 선택하면 날짜 비교 대상에 포함하지 않는다.

| 화면 | 초기값 | 선언 창 | PB dw_c DataObject |
|---|---|---|---|
| fw_w_btn_assign | 선언 없음 | — | — |
| fw_w_btn_role_assign | 선언 없음 | — | — |
| fw_w_notice_config | 선언 없음 | — | — |
| fw_w_pgm_mst | 선언 없음 | — | — |
| fw_w_role_assign | 선언 없음 | — | — |
| fw_w_role_info_ret | 선언 없음 | — | — |
| fw_w_role_setting | 선언 없음 | — | — |
| w_admin_index | FALSE | w_admin_index | d_admin_index_c |
| w_admin_table | FALSE | w_admin_table | d_admin_table_c |
| w_cron_q | TRUE | w_winpage | — |
| w_fostkcode | FALSE | w_fostkcode | dc_dddw_ym |
| w_fw_obj_no_assign | 선언 없음 | — | — |
| w_fw_user_mst | TRUE | w_winpage | — |
| w_ja010a | TRUE | w_winpage | — |
| w_ja010b | TRUE | w_winpage | dc_ymd_dddw |
| w_ja010n | TRUE | w_winpage | — |
| w_ja020m | FALSE | wt_listole | dc_dddw_ym |
| w_ja021b | TRUE | w_winpage | dc_dddw_ym |
| w_ja021c | TRUE | w_winpage | — |
| w_ja021f | TRUE | w_winpage | — |
| w_ja021g | TRUE | w_winpage | — |
| w_ja021h | TRUE | w_winpage | — |
| w_ja030m | TRUE | w_winpage | dc_ymd_dddw |
| w_ja031b | TRUE | w_winpage | — |
| w_ja031j | FALSE | wt_listole | dc_dddw_ym |
| w_ja032f | TRUE | w_winpage | — |
| w_ja032h | TRUE | w_winpage | — |
| w_ja032j | TRUE | w_winpage | — |
| w_ja033a | FALSE | w_ja033a | — |
| w_ja033b | FALSE | w_ja033b | — |
| w_ja033c | FALSE | w_ja033c | dc_ymd_dddw |
| w_ja035 | TRUE | w_winpage | — |
| w_ja035a | TRUE | w_winpage | — |
| w_ja035r | TRUE | w_winpage | — |
| w_ja036 | TRUE | w_winpage | — |
| w_ja040a | TRUE | w_winpage | dc_ymd_dddw |
| w_ja050f | TRUE | w_winpage | — |
| w_ja051a | TRUE | w_winpage | — |
| w_ja051b | TRUE | w_winpage | — |
| w_ja051d | TRUE | w_winpage | — |
| w_ja060b | FALSE | w_ja060b | dc_dddw_ym |
| w_ja060c | TRUE | w_ja060c | dc_yyyy |
| w_ja990a | TRUE | w_winpage | — |
| w_ja990b | TRUE | w_winpage | dc_ymd_dddw |
| w_ja990c | TRUE | w_winpage | — |
| w_ja990d | TRUE | w_winpage | — |
| w_ja990e | TRUE | w_winpage | — |
| w_ja990f | TRUE | w_winpage | — |
| w_ja990g | TRUE | w_winpage | — |
| w_ja990h | TRUE | w_winpage | dc_ymd_dddw |
| w_ja990j | TRUE | w_winpage | dc_ymd_dddw |
| w_ja990k | TRUE | w_winpage | — |
| w_ja990m | TRUE | w_winpage | — |
| w_ja990z | TRUE | w_winpage | — |
| w_ja991a | FALSE | w_ja991a | — |
| w_ksdcode | TRUE | w_winpage | — |
| w_manual | TRUE | w_winpage | d_manual_c |
| w_manual_report | FALSE | wt_vertole | d_manual_c |
| w_memo | 선언 없음 | — | — |
| w_mon2task | FALSE | w_mon2task | dc_dddw_ym |
| w_mon2taskliist | 선언 없음 | — | — |
| w_notice_file | TRUE | w_winpage | d_notice_file |
| w_pgm_mst | 선언 없음 | — | — |
| w_pgm_mst_all | TRUE | w_winpage | — |
| w_plan4calendar | TRUE | w_winpage | dc_yyyy |
| w_plan4u | FALSE | w_plan4u | dc_dddw_ym |
| w_planuser | FALSE | w_planuser | dc_dddw_ym |
| w_proposal | TRUE | w_winpage | dc_ymd_dddw |
| w_sjm0sc | TRUE | w_winpage | dc_ymd_dddw |
| w_sqlrun | TRUE | w_winpage | — |
| w_syx2mm | TRUE | w_winpage | dc_ymd_dddw |
| w_szx0se | TRUE | w_winpage | dc_ymd_dddw |
| w_szx0wa | TRUE | w_winpage | — |
| w_szx0ym | TRUE | w_winpage | — |
| w_szze170 | TRUE | w_winpage | — |
| w_wdcs01m_manage | TRUE | w_winpage | — |
| w_wdddwctl_manage | TRUE | w_winpage | — |
| w_weekly_report | FALSE | wt_listole | d_weekly_report |
| w_whlp00m_help_list | FALSE | w_whlp00m_help_list | d_whlp00m_help_list_c |
| w_wlog01m_log_table | TRUE | w_winpage | — |
| w_wmsg01m_manage | TRUE | w_winpage | — |
