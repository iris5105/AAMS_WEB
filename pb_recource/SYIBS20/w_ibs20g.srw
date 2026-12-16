forward
global type w_ibs20g from wt_list
end type
end forward

global type w_ibs20g from wt_list
boolean eb_direct_retrieve = true
integer ii_dddw_width = 450
string is_init_value = "1"
end type
global w_ibs20g w_ibs20g

type variables
Double   ll_gi, dang_gi

DateTime ldt_gicho_ymd, ldt_gimal_ymd, ldt_jun_gicho_ymd, ldt_jun_gimal_ymd
DateTime idt_gijun

LONG  il_seq

STR_Parameter  sp

end variables

on w_ibs20g.create
int iCurrent
call super::create
end on

on w_ibs20g.destroy
call super::destroy
end on

event wue_lastopen;call super::wue_lastopen;dw_c.object.fr_ym [1] = '201601'
dw_c.object.to_ym [1] = string (idt_workdate, 'yyyymm')
dw_c.object.dddw [1] = gnv_vari.is_user_id

IF PosA ('221,admin',gnv_vari.is_user_id)=0 THEN   f_setprotect (dw_c, NOT false, {'dddw'})
end event

event wue_retrieve;call super::wue_retrieve;STRING ls_f, ls_t, ls_sb, ls_msg, ls_sr_err_msg, la_args[]

ls_f = dw_c.object.fr_ym [1]
ls_t = dw_c.object.to_ym [1]
ls_sb = dw_c.object.dddw [1]

la_args[1] = gaa.corp_gr
la_args[2] = ls_f
la_args[3] = ls_t
la_args[4] = ls_sb
la_args[5] = 'ref'
SQLCA.SP_CALL( THIS, 'SR_IBS20G ( ?, ?, ?, ?, ? )', la_args[], ls_sr_err_msg )
IF SQLCA.sqlcode()<>0 Then
   f_messageBox ('SP00', 'execute sr_ibs20g')
Else
	ls_msg = f_nvl (SQLCA.getitemplsql (1), 'N')
   IF ls_msg<>'Y' Then
      f_messageBox ('SP00', ls_msg)
   End IF
End IF

dw_List.retrieve (gaa.corp_gr, dw_c.object.fr_ym [1], dw_c.object.dddw [1])
end event

type lb_dirlist from wt_list`lb_dirlist within w_ibs20g
end type

type ln_templeft from wt_list`ln_templeft within w_ibs20g
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs20g
end type

type ln_temptop from wt_list`ln_temptop within w_ibs20g
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs20g
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs20g
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs20g
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs20g
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs20g
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs20g
end type

type ln_tempright from wt_list`ln_tempright within w_ibs20g
end type

type uo_navi from wt_list`uo_navi within w_ibs20g
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs20g
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs20g
end type

type p_close from wt_list`p_close within w_ibs20g
end type

type p_excel from wt_list`p_excel within w_ibs20g
end type

type p_print from wt_list`p_print within w_ibs20g
end type

type p_delete from wt_list`p_delete within w_ibs20g
end type

type p_update from wt_list`p_update within w_ibs20g
end type

type p_input from wt_list`p_input within w_ibs20g
end type

type p_retrieve from wt_list`p_retrieve within w_ibs20g
end type

type p_clear from wt_list`p_clear within w_ibs20g
end type

type p_copy from wt_list`p_copy within w_ibs20g
end type

type dw_c from wt_list`dw_c within w_ibs20g
string tag = "※연간납입한도 및 근로소득초과 여부 (신입직원은 연봉계약서기준, 기타 전년도 근로소득 비교, 보유분은 합산제외)"
string title = "조회구간@등록사원"
string dataobject = "dc_ftmm_dddw2"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw', gaa.corp_gr, '%,전체,', 3, "(out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )
end event

type btn_update from wt_list`btn_update within w_ibs20g
end type

type st_count from wt_list`st_count within w_ibs20g
end type

type dw_list from wt_list`dw_list within w_ibs20g
string tag = "No Delete"
integer height = 2356
string dataobject = "d_ibs20g"
boolean eb_range_delcopy = false
boolean eb_copy_false = true
boolean eb_delete_false = true
end type

