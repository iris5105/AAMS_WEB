forward
global type w_ibs21g from wt_list
end type
end forward

global type w_ibs21g from wt_list
boolean eb_direct_retrieve = true
integer ii_dddw_width = 450
end type
global w_ibs21g w_ibs21g

type variables
Double   ll_gi, dang_gi

DateTime ldt_gicho_ymd, ldt_gimal_ymd, ldt_jun_gicho_ymd, ldt_jun_gimal_ymd
DateTime idt_gijun

LONG  il_seq

STR_Parameter  sp

end variables

on w_ibs21g.create
int iCurrent
call super::create
end on

on w_ibs21g.destroy
call super::destroy
end on

event wue_lastopen;call super::wue_lastopen;dw_c.object.ym [1] = string (idt_workdate, 'yyyymm')
dw_c.object.dddw [1] = gnv_vari.is_user_id
IF PosA ('221,256,admin',gnv_vari.is_user_id)=0 THEN f_setprotect (dw_c, NOT false, {'dddw'})
end event

event wue_retrieve;call super::wue_retrieve;STRING ls_ym, ls_sb, ls_msg, ls_sr_err_msg, la_args[]

ls_ym = dw_c.object.ym [1]
ls_sb = dw_c.object.dddw [1]

la_args[1] = gaa.corp_gr
la_args[2] = ls_ym
la_args[3] = ls_sb
la_args[4] = 'ref'
SQLCA.SP_CALL( THIS, 'SR_IBS21G ( ?, ?, ?, ? )', la_args[], ls_sr_err_msg )
IF SQLCA.sqlcode()<>0 Then
   f_messageBox ('SP00', 'execute sr_ibs21g')
Else
   ls_msg = f_nvl (SQLCA.getitemplsql (1), 'N')
   IF ls_msg<>'Y' Then
      f_messageBox ('SP00', ls_msg)
   End IF
End IF

dw_List.retrieve (gaa.corp_gr, dw_c.object.ym [1], dw_c.object.dddw [1])
end event

type lb_dirlist from wt_list`lb_dirlist within w_ibs21g
end type

type ln_templeft from wt_list`ln_templeft within w_ibs21g
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs21g
end type

type ln_temptop from wt_list`ln_temptop within w_ibs21g
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs21g
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs21g
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs21g
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs21g
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs21g
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs21g
end type

type ln_tempright from wt_list`ln_tempright within w_ibs21g
end type

type uo_navi from wt_list`uo_navi within w_ibs21g
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs21g
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs21g
end type

type p_close from wt_list`p_close within w_ibs21g
end type

type p_excel from wt_list`p_excel within w_ibs21g
end type

type p_print from wt_list`p_print within w_ibs21g
end type

type p_delete from wt_list`p_delete within w_ibs21g
end type

type p_update from wt_list`p_update within w_ibs21g
end type

type p_input from wt_list`p_input within w_ibs21g
end type

type p_retrieve from wt_list`p_retrieve within w_ibs21g
end type

type p_clear from wt_list`p_clear within w_ibs21g
end type

type p_copy from wt_list`p_copy within w_ibs21g
end type

type dw_c from wt_list`dw_c within w_ibs21g
string tag = "※ 임직원 매매회전율(분기보고자) = 구간별 매수매도 합산 / 기준일 평가금액 * 0.5"
string title = "조회월@등록사원"
string dataobject = "dc_dddw_ym"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw', gaa.corp_gr, '%,전체,', 3, "(out_ymd is null OR last_day (add_months (out_ymd,1)) >= last_day (to_date ('" + Object.ym [1] + "01','yyyymmdd')))")
end event

type btn_update from wt_list`btn_update within w_ibs21g
end type

type st_count from wt_list`st_count within w_ibs21g
end type

type dw_list from wt_list`dw_list within w_ibs21g
string tag = "No Delete"
integer height = 2356
string dataobject = "d_ibs21g"
boolean eb_range_delcopy = false
end type

