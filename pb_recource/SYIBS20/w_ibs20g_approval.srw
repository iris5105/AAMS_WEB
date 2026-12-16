forward
global type w_ibs20g_approval from wt_vertdetail
end type
end forward

global type w_ibs20g_approval from wt_vertdetail
end type
global w_ibs20g_approval w_ibs20g_approval

on w_ibs20g_approval.create
int iCurrent
call super::create
end on

on w_ibs20g_approval.destroy
call super::destroy
end on

event wue_lastopen;call super::wue_lastopen;dw_c.object.fr_ym [1] = '201601'
dw_c.object.to_ym [1] = string (idt_workdate, 'yyyymm')
end event

event wue_retrieve;call super::wue_retrieve;STRING ls_f, ls_t, ls_msg, ls_sr_err_msg, la_args[]

ls_f = dw_c.object.fr_ym [1]
ls_t = dw_c.object.to_ym [1]

la_args[1] = gaa.corp_gr
la_args[2] = ls_f
la_args[3] = ls_t
la_args[4] = '%'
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

dw_List.retrieve (gaa.corp_gr)
dw_detail.retrieve (gaa.corp_gr)
end event

type lb_dirlist from wt_vertdetail`lb_dirlist within w_ibs20g_approval
end type

type ln_templeft from wt_vertdetail`ln_templeft within w_ibs20g_approval
end type

type ln_tempbuttom from wt_vertdetail`ln_tempbuttom within w_ibs20g_approval
end type

type ln_temptop from wt_vertdetail`ln_temptop within w_ibs20g_approval
end type

type ln_tempbutton from wt_vertdetail`ln_tempbutton within w_ibs20g_approval
end type

type ln_tempstart from wt_vertdetail`ln_tempstart within w_ibs20g_approval
end type

type ln_cond1_yline from wt_vertdetail`ln_cond1_yline within w_ibs20g_approval
end type

type ln_dw1_yline from wt_vertdetail`ln_dw1_yline within w_ibs20g_approval
end type

type ln_cond2_yline from wt_vertdetail`ln_cond2_yline within w_ibs20g_approval
end type

type ln_dw2_yline from wt_vertdetail`ln_dw2_yline within w_ibs20g_approval
end type

type ln_tempright from wt_vertdetail`ln_tempright within w_ibs20g_approval
integer endy = 2984
end type

type uo_navi from wt_vertdetail`uo_navi within w_ibs20g_approval
end type

type ln_temptop_shadow from wt_vertdetail`ln_temptop_shadow within w_ibs20g_approval
end type

type st_windelaytime from wt_vertdetail`st_windelaytime within w_ibs20g_approval
end type

type p_close from wt_vertdetail`p_close within w_ibs20g_approval
end type

type p_excel from wt_vertdetail`p_excel within w_ibs20g_approval
end type

type p_print from wt_vertdetail`p_print within w_ibs20g_approval
end type

type p_delete from wt_vertdetail`p_delete within w_ibs20g_approval
end type

type p_update from wt_vertdetail`p_update within w_ibs20g_approval
end type

type p_input from wt_vertdetail`p_input within w_ibs20g_approval
end type

type p_retrieve from wt_vertdetail`p_retrieve within w_ibs20g_approval
end type

type p_clear from wt_vertdetail`p_clear within w_ibs20g_approval
end type

type p_copy from wt_vertdetail`p_copy within w_ibs20g_approval
end type

type dw_c from wt_vertdetail`dw_c within w_ibs20g_approval
string tag = "※연간납입한도 및 근로소득초과 여부 (신입직원은 연봉계약서기준, 기타 전년도 근로소득 비교, 보유분은 합산제외)"
string title = "조회구간"
string dataobject = "dc_ftmm"
end type

type btn_update from wt_vertdetail`btn_update within w_ibs20g_approval
end type

type st_count from wt_vertdetail`st_count within w_ibs20g_approval
end type

type dw_list from wt_vertdetail`dw_list within w_ibs20g_approval
integer height = 2356
string dataobject = "d_ibs20g_l"
boolean eb_null_line = false
end type

event dw_list::retrieveend;call super::retrieveend;LONG  ll_row

insertrow (0)
ll_row   = dw_List.rowcount ()

Object.c_01 [ll_row] = '%'
Object.c_02 [ll_row] = '전체'
uf_setrow (1,true)
end event

event dw_list::rowfocuschanged_if;IF   Object.c_01 [currentrow]='%'  Then
   dw_detail.setfilter ('')
Else
   dw_detail.setfilter ("c_01='" + f_nvl(Object.c_01 [currentrow],'') + "'")
End IF
dw_detail.filter ()
POST setfocus ()
RETURN 0
end event

event dw_list::rowfocuschanging_return;RETURN 0
end event

type dw_detail from wt_vertdetail`dw_detail within w_ibs20g_approval
integer height = 2356
string dataobject = "d_ibs20g"
boolean ibsetlist4subbtn = false
end type

type st_move from wt_vertdetail`st_move within w_ibs20g_approval
integer height = 2356
end type

