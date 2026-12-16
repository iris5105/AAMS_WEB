forward
global type w_ibs21k_approval from wt_listdetail
end type
end forward

global type w_ibs21k_approval from wt_listdetail
integer ii_dddw_width = 450
integer ii_dddw_width2 = 400
end type
global w_ibs21k_approval w_ibs21k_approval

type variables

end variables

event wue_lastopen;call super::wue_lastopen;dw_c.object.fr_ym [1] = string (f_sysdate ('yyyy'), 'yyyymm')
dw_c.object.to_ym [1] = string (idt_workdate, 'yyyymm')
dw_c.object.dddw [1] = '%'
dw_c.object.dddw2 [1] = '%'
end event

on w_ibs21k_approval.create
int iCurrent
call super::create
end on

on w_ibs21k_approval.destroy
call super::destroy
end on

event wue_retrieve;call super::wue_retrieve;STRING ls_sr_err_msg, la_args[]

dw_list.retrieve (gaa.corp_gr, dw_c.object.fr_ym [1], dw_c.object.to_ym [1], dw_c.object.dddw [1], dw_c.object.dddw2 [1])
la_args[1] = gaa.corp_gr
la_args[2] = dw_c.object.fr_ym [1]
la_args[3] = dw_c.object.to_ym [1]
la_args[4] = dw_c.object.dddw [1]
la_args[5] = dw_c.object.dddw2 [1]
SQLCA.SP_CALL( THIS, 'SR_COMP4MA_MMTR ( ?, ?, ?, ?, ? )', la_args[], ls_sr_err_msg )
dw_detail.retrieve (gaa.corp_gr)
end event

type lb_dirlist from wt_listdetail`lb_dirlist within w_ibs21k_approval
end type

type ln_templeft from wt_listdetail`ln_templeft within w_ibs21k_approval
end type

type ln_tempbuttom from wt_listdetail`ln_tempbuttom within w_ibs21k_approval
end type

type ln_temptop from wt_listdetail`ln_temptop within w_ibs21k_approval
end type

type ln_tempbutton from wt_listdetail`ln_tempbutton within w_ibs21k_approval
end type

type ln_tempstart from wt_listdetail`ln_tempstart within w_ibs21k_approval
end type

type ln_cond1_yline from wt_listdetail`ln_cond1_yline within w_ibs21k_approval
end type

type ln_dw1_yline from wt_listdetail`ln_dw1_yline within w_ibs21k_approval
end type

type ln_cond2_yline from wt_listdetail`ln_cond2_yline within w_ibs21k_approval
end type

type ln_dw2_yline from wt_listdetail`ln_dw2_yline within w_ibs21k_approval
end type

type ln_tempright from wt_listdetail`ln_tempright within w_ibs21k_approval
end type

type uo_navi from wt_listdetail`uo_navi within w_ibs21k_approval
end type

type ln_temptop_shadow from wt_listdetail`ln_temptop_shadow within w_ibs21k_approval
end type

type st_windelaytime from wt_listdetail`st_windelaytime within w_ibs21k_approval
end type

type p_close from wt_listdetail`p_close within w_ibs21k_approval
end type

type p_excel from wt_listdetail`p_excel within w_ibs21k_approval
end type

type p_print from wt_listdetail`p_print within w_ibs21k_approval
end type

type p_delete from wt_listdetail`p_delete within w_ibs21k_approval
end type

type p_update from wt_listdetail`p_update within w_ibs21k_approval
end type

type p_input from wt_listdetail`p_input within w_ibs21k_approval
end type

type p_retrieve from wt_listdetail`p_retrieve within w_ibs21k_approval
end type

type p_clear from wt_listdetail`p_clear within w_ibs21k_approval
end type

type p_copy from wt_listdetail`p_copy within w_ibs21k_approval
end type

type dw_c from wt_listdetail`dw_c within w_ibs21k_approval
string tag = "※ 임직원 금융상품 계좌등록 후 매매 및 사전승인 현황"
string title = "보고구간@대상구분@등록사원"
string dataobject = "dc_ftmm_dddw2"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw | jugi', gaa.corp_gr, '%,전체,', 1, '')
F_DDDWCTL (THIS, 'dddw2 | dddw', gaa.corp_gr, '%,전체,', 3, " (out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )

end event

event dw_c::ue_valid;call super::ue_valid;ib_managedata = (PosA ('221,256,admin',gnv_vari.is_user_id)>0)
RETURN TRUE
end event

event dw_c::itemchanged;call super::itemchanged;IF AncestorReturnVALUE=1 THEN RETURN 1

CHOOSE CASE dwo.name
   CASE 'dddw'
      F_DDDWCTL (THIS, 'dddw2 | dddw', gaa.corp_gr, '%,전체,', 3, "self_check_jugi like '" + data + "' and (out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )
END CHOOSE
end event

type btn_update from wt_listdetail`btn_update within w_ibs21k_approval
end type

type st_count from wt_listdetail`st_count within w_ibs21k_approval
end type

type dw_list from wt_listdetail`dw_list within w_ibs21k_approval
string title = "사전신고내역"
string dataobject = "d_ibs21k_approval1"
end type

event dw_list::rowfocuschanged_if;iRow = currentrow
RETURN 0
end event

event dw_list::rowfocuschanging_return;RETURN 0
end event

type dw_detail from wt_listdetail`dw_detail within w_ibs21k_approval
integer height = 1228
string title = "거래체결내역"
string dataobject = "d_ibs21k_approval2"
boolean ibsetlist4subbtn = false
end type

event dw_detail::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'meme_gb', gaa.corp_gr, '', 1, "sebu_cd in ('J1','J2','K1','K2')")
F_DDDWCTL (THIS, 'sangp_gb', gaa.corp_gr, '', 1, '')
F_DDDWCTL (THIS, 'tr_co_cd', gaa.corp_gr, '', 1, '')
end event

type st_move from wt_listdetail`st_move within w_ibs21k_approval
end type

