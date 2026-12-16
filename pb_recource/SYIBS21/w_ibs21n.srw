forward
global type w_ibs21n from wt_listole
end type
end forward

global type w_ibs21n from wt_listole
integer ii_dddw_width = 450
end type
global w_ibs21n w_ibs21n

type variables

end variables

event wue_lastopen;call super::wue_lastopen;dw_c.object.fr_ym [1]  = string (f_sysdate ('yyyy'), 'yyyymm')
dw_c.object.to_ym [1]  = string (f_last_day (idt_workdate), 'yyyymm')
dw_c.object.tag_text.TEXT     = '※ 임직원 금융상품 계좌등록 후 매매 및 사전승인 현황.'
dw_c.object.dddw [1]    = gnv_vari.is_user_id
end event

on w_ibs21n.create
int iCurrent
call super::create
end on

on w_ibs21n.destroy
call super::destroy
end on

type lb_dirlist from wt_listole`lb_dirlist within w_ibs21n
end type

type ln_templeft from wt_listole`ln_templeft within w_ibs21n
end type

type ln_tempbuttom from wt_listole`ln_tempbuttom within w_ibs21n
end type

type ln_temptop from wt_listole`ln_temptop within w_ibs21n
end type

type ln_tempbutton from wt_listole`ln_tempbutton within w_ibs21n
end type

type ln_tempstart from wt_listole`ln_tempstart within w_ibs21n
end type

type ln_cond1_yline from wt_listole`ln_cond1_yline within w_ibs21n
end type

type ln_dw1_yline from wt_listole`ln_dw1_yline within w_ibs21n
end type

type ln_cond2_yline from wt_listole`ln_cond2_yline within w_ibs21n
end type

type ln_dw2_yline from wt_listole`ln_dw2_yline within w_ibs21n
end type

type ln_tempright from wt_listole`ln_tempright within w_ibs21n
end type

type uo_navi from wt_listole`uo_navi within w_ibs21n
end type

type ln_temptop_shadow from wt_listole`ln_temptop_shadow within w_ibs21n
end type

type st_windelaytime from wt_listole`st_windelaytime within w_ibs21n
end type

type p_close from wt_listole`p_close within w_ibs21n
end type

type p_excel from wt_listole`p_excel within w_ibs21n
end type

type p_print from wt_listole`p_print within w_ibs21n
end type

type p_delete from wt_listole`p_delete within w_ibs21n
end type

type p_update from wt_listole`p_update within w_ibs21n
end type

type p_input from wt_listole`p_input within w_ibs21n
end type

type p_retrieve from wt_listole`p_retrieve within w_ibs21n
end type

type p_clear from wt_listole`p_clear within w_ibs21n
end type

type p_copy from wt_listole`p_copy within w_ibs21n
end type

type dw_c from wt_listole`dw_c within w_ibs21n
string title = "보고일자@보고자"
string dataobject = "dc_ftmm_dddw2"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw', gaa.corp_gr, '%,전체,', 3, "(out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )
end event

type btn_update from wt_listole`btn_update within w_ibs21n
end type

type st_count from wt_listole`st_count within w_ibs21n
end type

type dw_list from wt_listole`dw_list within w_ibs21n
end type

type st_move from wt_listole`st_move within w_ibs21n
end type

type ole_rd from wt_listole`ole_rd within w_ibs21n
integer y = 348
integer height = 2356
boolean eb_onepage = true
end type

event ole_rd::ue_retrieve;call super::ue_retrieve;uf_fileopen ('rd_ibs21n.mrd', 'fyyyymm[' + string (dw_c.object.fr_ym [1]) + '] ' + &
                     'tyyyymm[' + string (dw_c.object.to_ym [1]) + '] ' + &
                     'jugi[' + string (dw_c.object.jugi [1]) + '] ' + &
                     'sb_cd[' + dw_c.object.dddw [1] + ']')

end event

type rb_onepage from wt_listole`rb_onepage within w_ibs21n
end type

