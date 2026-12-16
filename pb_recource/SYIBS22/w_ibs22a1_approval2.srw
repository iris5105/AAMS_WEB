forward
global type w_ibs22a1_approval2 from wt_list
end type
end forward

global type w_ibs22a1_approval2 from wt_list
integer ii_dddw_width = 400
end type
global w_ibs22a1_approval2 w_ibs22a1_approval2

type variables

end variables

on w_ibs22a1_approval2.create
int iCurrent
call super::create
end on

on w_ibs22a1_approval2.destroy
call super::destroy
end on

event wue_lastopen;call super::wue_lastopen;STRING   ls_fr_ym, ls_to_ym

SELECT  max(substr(check_ym,1,4)) || '01'
      , max(substr(check_ym,1,6))
  INTO  :ls_fr_ym
      , :ls_to_ym
FROM    self_checK t1
WHERE   corp_gr = :gaa.corp_gr
  AND   ho = '1';

ls_fr_ym = SQLCA.getitemstring (1)
ls_to_ym = SQLCA.getitemstring (2)

dw_c.object.fr_ym [1] = ls_fr_ym
dw_c.object.to_ym [1] = ls_to_ym
dw_c.object.dddw [1] = '1'          // 1.재직자, 2퇴직자, %전체
end event

event wue_retrieve;call super::wue_retrieve;dw_List.retrieve (gaa.corp_gr, dw_c.object.fr_ym [1], dw_c.object.to_ym [1], dw_c.object.dddw [1])
end event

type lb_dirlist from wt_list`lb_dirlist within w_ibs22a1_approval2
end type

type ln_templeft from wt_list`ln_templeft within w_ibs22a1_approval2
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs22a1_approval2
end type

type ln_temptop from wt_list`ln_temptop within w_ibs22a1_approval2
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs22a1_approval2
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs22a1_approval2
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs22a1_approval2
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs22a1_approval2
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs22a1_approval2
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs22a1_approval2
end type

type ln_tempright from wt_list`ln_tempright within w_ibs22a1_approval2
end type

type uo_navi from wt_list`uo_navi within w_ibs22a1_approval2
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs22a1_approval2
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs22a1_approval2
end type

type p_close from wt_list`p_close within w_ibs22a1_approval2
end type

type p_excel from wt_list`p_excel within w_ibs22a1_approval2
end type

type p_print from wt_list`p_print within w_ibs22a1_approval2
end type

type p_delete from wt_list`p_delete within w_ibs22a1_approval2
end type

type p_update from wt_list`p_update within w_ibs22a1_approval2
end type

type p_input from wt_list`p_input within w_ibs22a1_approval2
end type

type p_retrieve from wt_list`p_retrieve within w_ibs22a1_approval2
end type

type p_clear from wt_list`p_clear within w_ibs22a1_approval2
end type

type p_copy from wt_list`p_copy within w_ibs22a1_approval2
end type

type dw_c from wt_list`dw_c within w_ibs22a1_approval2
string tag = "※ 대상년월로 조회 (개인정보취급주의)"
string title = "대상구간@재직구분"
string dataobject = "dc_ftmm_dddw2"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw | dual', gaa.corp_gr, '1,재직자,,2,퇴직자,,%,전체,', 1, '')
end event

type btn_update from wt_list`btn_update within w_ibs22a1_approval2
end type

type st_count from wt_list`st_count within w_ibs22a1_approval2
end type

type dw_list from wt_list`dw_list within w_ibs22a1_approval2
string tag = "No Delete"
integer height = 2356
string dataobject = "d_ibs22a_approval2"
boolean eb_range_delcopy = false
end type

