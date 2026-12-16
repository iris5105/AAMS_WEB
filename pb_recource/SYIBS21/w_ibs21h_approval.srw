forward
global type w_ibs21h_approval from wt_listole
end type
end forward

global type w_ibs21h_approval from wt_listole
integer ii_dddw_width2 = 450
string is_init_value = "%"
end type
global w_ibs21h_approval w_ibs21h_approval

type variables

end variables

event wue_lastopen;call super::wue_lastopen;dw_c.object.fr_ym [1] = string (f_sysdate ('yyyy'), 'yyyymm')
dw_c.object.to_ym [1] = string (idt_workdate, 'yyyymm')
dw_c.object.dddw [1] = ia_value [1]
dw_c.object.dddw2 [1] = gnv_vari.is_user_id

F_DDDWCTL (dw_c, 'dddw2 | dddw', gaa.corp_gr, '%,전체,', 3, "self_check_jugi like '" + dw_c.object.dddw [1] + "' and (out_ymd is null OR last_day (add_months (out_ymd,1)) >= last_day (to_date ('" + dw_c.object.to_ym [1] + "01','yyyymmdd')))")
end event

on w_ibs21h_approval.create
int iCurrent
call super::create
end on

on w_ibs21h_approval.destroy
call super::destroy
end on

type lb_dirlist from wt_listole`lb_dirlist within w_ibs21h_approval
end type

type ln_templeft from wt_listole`ln_templeft within w_ibs21h_approval
end type

type ln_tempbuttom from wt_listole`ln_tempbuttom within w_ibs21h_approval
end type

type ln_temptop from wt_listole`ln_temptop within w_ibs21h_approval
end type

type ln_tempbutton from wt_listole`ln_tempbutton within w_ibs21h_approval
end type

type ln_tempstart from wt_listole`ln_tempstart within w_ibs21h_approval
end type

type ln_cond1_yline from wt_listole`ln_cond1_yline within w_ibs21h_approval
end type

type ln_dw1_yline from wt_listole`ln_dw1_yline within w_ibs21h_approval
end type

type ln_cond2_yline from wt_listole`ln_cond2_yline within w_ibs21h_approval
end type

type ln_dw2_yline from wt_listole`ln_dw2_yline within w_ibs21h_approval
end type

type ln_tempright from wt_listole`ln_tempright within w_ibs21h_approval
end type

type uo_navi from wt_listole`uo_navi within w_ibs21h_approval
end type

type ln_temptop_shadow from wt_listole`ln_temptop_shadow within w_ibs21h_approval
end type

type st_windelaytime from wt_listole`st_windelaytime within w_ibs21h_approval
end type

type p_close from wt_listole`p_close within w_ibs21h_approval
end type

type p_excel from wt_listole`p_excel within w_ibs21h_approval
end type

type p_print from wt_listole`p_print within w_ibs21h_approval
end type

type p_delete from wt_listole`p_delete within w_ibs21h_approval
end type

type p_update from wt_listole`p_update within w_ibs21h_approval
end type

type p_input from wt_listole`p_input within w_ibs21h_approval
end type

type p_retrieve from wt_listole`p_retrieve within w_ibs21h_approval
end type

type p_clear from wt_listole`p_clear within w_ibs21h_approval
end type

type p_copy from wt_listole`p_copy within w_ibs21h_approval
end type

type dw_c from wt_listole`dw_c within w_ibs21h_approval
string tag = "※ 사전등록 이후 매매체결 집계표 내역 (신고일 기준)"
string title = "보고구간@보고주기@등록사원"
string dataobject = "dc_ftmm_dddw2"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw | jugi', gaa.corp_gr, '%,전체,', 1, "")

end event

event dw_c::itemchanged;call super::itemchanged;IF AncestorReturnVALUE=1 THEN RETURN 1

CHOOSE CASE dwo.name
   CASE 'dddw'
      F_DDDWCTL (THIS, 'dddw2 | dddw', gaa.corp_gr, '%,전체,', 3, "self_check_jugi like '" + data + "' and (out_ymd is null OR last_day (add_months(out_ymd,1)) >= last_day (to_date ('" + Object.to_ym [1] + "01','yyyymmdd')))")
END CHOOSE
end event

event dw_c::itemchanged_next;call super::itemchanged_next;CHOOSE CASE name
   CASE 'to_ym'
      F_DDDWCTL (dw_c, 'dddw2 | dddw', gaa.corp_gr, '%,전체,', 3, "self_check_jugi like '" + dw_c.object.dddw [1] + "' and (out_ymd is null OR last_day (add_months (out_ymd,1)) >= last_day (to_date ('" + dw_c.object.to_ym [1] + "01','yyyymmdd')))")
END CHOOSE
end event

type btn_update from wt_listole`btn_update within w_ibs21h_approval
end type

type st_count from wt_listole`st_count within w_ibs21h_approval
end type

type dw_list from wt_listole`dw_list within w_ibs21h_approval
end type

type st_move from wt_listole`st_move within w_ibs21h_approval
boolean visible = false
boolean enabled = false
end type

type ole_rd from wt_listole`ole_rd within w_ibs21h_approval
integer y = 348
integer height = 2356
boolean eb_onepage = true
end type

event ole_rd::ue_retrieve;call super::ue_retrieve;ia_value [1] = dw_c.object.dddw [1]
uf_fileopen ('rd_ibs21h.mrd', &
                     'fyyyymm[' + string (dw_c.object.fr_ym [1]) + '] ' + &
                     'tyyyymm[' + string (dw_c.object.to_ym [1]) + '] ' + &
                     'jugi[' + string (dw_c.object.dddw [1]) + '] ' + &
                     'sb_cd[' + dw_c.object.dddw2 [1] + ']')

end event

type rb_onepage from wt_listole`rb_onepage within w_ibs21h_approval
end type

