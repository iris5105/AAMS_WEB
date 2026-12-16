forward
global type w_ibs21d_approval from wt_vertdetail
end type
type cb_create from pf_u_commandbutton within w_ibs21d_approval
end type
end forward

global type w_ibs21d_approval from wt_vertdetail
boolean eb_direct_retrieve = true
cb_create cb_create
end type
global w_ibs21d_approval w_ibs21d_approval

on w_ibs21d_approval.create
int iCurrent
call super::create
this.cb_create=create cb_create
iCurrent=UpperBound(this.Control)
this.Control[iCurrent+1]=this.cb_create
end on

on w_ibs21d_approval.destroy
call super::destroy
destroy(this.cb_create)
end on

event wue_lastopen;call super::wue_lastopen;DATETIME  ldt_ymd

// 전월말일자 조회
SELECT  f_dtrunc (:idt_workdate,'mm') - 1
  INTO  :ldt_ymd
FROM    dual;

ldt_ymd = SQLCA.getitemdatetime (1)

dw_c.object.ym [1] = string (ldt_ymd,'yyyymm')
dw_c.object.dddw [1] = '%'

end event

event wue_retrieve;call super::wue_retrieve;dw_List.retrieve (gaa.corp_gr, dw_c.object.ym [1], dw_c.object.dddw [1])
dw_detail.retrieve (gaa.corp_gr, dw_c.object.ym [1], '%')

end event

type lb_dirlist from wt_vertdetail`lb_dirlist within w_ibs21d_approval
end type

type ln_templeft from wt_vertdetail`ln_templeft within w_ibs21d_approval
end type

type ln_tempbuttom from wt_vertdetail`ln_tempbuttom within w_ibs21d_approval
end type

type ln_temptop from wt_vertdetail`ln_temptop within w_ibs21d_approval
end type

type ln_tempbutton from wt_vertdetail`ln_tempbutton within w_ibs21d_approval
end type

type ln_tempstart from wt_vertdetail`ln_tempstart within w_ibs21d_approval
end type

type ln_cond1_yline from wt_vertdetail`ln_cond1_yline within w_ibs21d_approval
end type

type ln_dw1_yline from wt_vertdetail`ln_dw1_yline within w_ibs21d_approval
end type

type ln_cond2_yline from wt_vertdetail`ln_cond2_yline within w_ibs21d_approval
end type

type ln_dw2_yline from wt_vertdetail`ln_dw2_yline within w_ibs21d_approval
end type

type ln_tempright from wt_vertdetail`ln_tempright within w_ibs21d_approval
integer endy = 2984
end type

type uo_navi from wt_vertdetail`uo_navi within w_ibs21d_approval
end type

type ln_temptop_shadow from wt_vertdetail`ln_temptop_shadow within w_ibs21d_approval
end type

type st_windelaytime from wt_vertdetail`st_windelaytime within w_ibs21d_approval
end type

type p_close from wt_vertdetail`p_close within w_ibs21d_approval
end type

type p_excel from wt_vertdetail`p_excel within w_ibs21d_approval
end type

type p_print from wt_vertdetail`p_print within w_ibs21d_approval
end type

type p_delete from wt_vertdetail`p_delete within w_ibs21d_approval
end type

type p_update from wt_vertdetail`p_update within w_ibs21d_approval
end type

type p_input from wt_vertdetail`p_input within w_ibs21d_approval
end type

type p_retrieve from wt_vertdetail`p_retrieve within w_ibs21d_approval
end type

type p_clear from wt_vertdetail`p_clear within w_ibs21d_approval
end type

type p_copy from wt_vertdetail`p_copy within w_ibs21d_approval
end type

type dw_c from wt_vertdetail`dw_c within w_ibs21d_approval
string tag = "월말잔고기준: 결제일기준 잔고 (마스터)"
string title = "조회구간@대상구분"
string dataobject = "dc_dddw_ym"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (THIS, 'dddw | jugi', gaa.corp_gr, '%,전체,', 1, '')
end event

type btn_update from wt_vertdetail`btn_update within w_ibs21d_approval
end type

type st_count from wt_vertdetail`st_count within w_ibs21d_approval
end type

type dw_list from wt_vertdetail`dw_list within w_ibs21d_approval
integer height = 2356
string dataobject = "d_ibs21d_l"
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
   dw_detail.setfilter ("sb_cd='" + f_nvl (Object.c_01 [currentrow],'') + "'")
End IF
dw_detail.filter ()
POST setfocus ()
RETURN 0
end event

event dw_list::rowfocuschanging_return;RETURN 0
end event

type dw_detail from wt_vertdetail`dw_detail within w_ibs21d_approval
integer height = 2356
string dataobject = "d_ibs21d_approval"
boolean ibsetlist4subbtn = false
string is_resize_column = "bigo"
end type

event dw_detail::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (THIS, 'sangp_gb', gaa.corp_gr, '', 1, '')
end event

type st_move from wt_vertdetail`st_move within w_ibs21d_approval
integer height = 2356
end type

type cb_create from pf_u_commandbutton within w_ibs21d_approval
boolean visible = false
integer x = 2523
integer y = 192
integer width = 471
integer height = 92
integer taborder = 40
boolean bringtotop = true
integer weight = 400
fontcharset fontcharset = hangeul!
boolean enabled = false
string text = "월말잔고생성"
end type

event clicked;call super::clicked;STRING  ls_ym, ls_sb, ls_msg, ls_sr_err_msg, la_args[]

ls_ym = dw_c.object.ym [1]

IF f_messageBox ('P001', ls_ym+' 월말잔고(마스터)를 생성합니다.~r~n~r~n해당 월부터 현재까지 생성합니다.')=2 THEN RETURN

la_args[1] = ls_ym
la_args[2] = '%'
la_args[3] = 'ref'
SQLCA.SP_CALL( THIS, 'SR_COMP4MA_MASTER ( ?, ?, ? )', la_args[], ls_sr_err_msg )
IF SQLCA.sqlcode()<>0  Then
   f_messageBox ('SP00', 'execute sr_comp4ma_master')
Else
   ls_msg = f_nvl (SQLCA.getitemplsql (1), 'N')
   IF ls_msg<>'Y' Then
      f_messageBox ('SP00', ls_msg)
   End IF
End IF

commitJ()

p_retrieve.POST EVENT clicked ()
end event

