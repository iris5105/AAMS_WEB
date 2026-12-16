forward
global type w_batch_run_approval from wt_list
end type
type cb_2 from pf_u_commandbutton within w_batch_run_approval
end type
end forward

global type w_batch_run_approval from wt_list
boolean eb_direct_retrieve = true
cb_2 cb_2
end type
global w_batch_run_approval w_batch_run_approval

event wue_lastopen;call super::wue_lastopen;DateTime ldt

SELECT  기준일자
  INTO  :ldt
FROM    기타_시스템체크 t1;

ldt = SQLCA.getitemdatetime (1)

dw_c.object.fymd [1] = idt_workdate
dw_c.object.tymd [1] = ldt
end event

on w_batch_run_approval.create
int iCurrent
call super::create
this.cb_2=create cb_2
iCurrent=UpperBound(this.Control)
this.Control[iCurrent+1]=this.cb_2
end on

on w_batch_run_approval.destroy
call super::destroy
destroy(this.cb_2)
end on

event wue_retrieve;call super::wue_retrieve;dw_list.retrieve ()
end event

type lb_dirlist from wt_list`lb_dirlist within w_batch_run_approval
end type

type ln_templeft from wt_list`ln_templeft within w_batch_run_approval
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_batch_run_approval
end type

type ln_temptop from wt_list`ln_temptop within w_batch_run_approval
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_batch_run_approval
end type

type ln_tempstart from wt_list`ln_tempstart within w_batch_run_approval
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_batch_run_approval
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_batch_run_approval
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_batch_run_approval
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_batch_run_approval
end type

type ln_tempright from wt_list`ln_tempright within w_batch_run_approval
end type

type uo_navi from wt_list`uo_navi within w_batch_run_approval
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_batch_run_approval
end type

type st_windelaytime from wt_list`st_windelaytime within w_batch_run_approval
end type

type st_top_rect from wt_list`st_top_rect within w_batch_run_approval
end type

type p_close from wt_list`p_close within w_batch_run_approval
end type

type p_excel from wt_list`p_excel within w_batch_run_approval
end type

type p_print from wt_list`p_print within w_batch_run_approval
end type

type p_delete from wt_list`p_delete within w_batch_run_approval
end type

type p_update from wt_list`p_update within w_batch_run_approval
end type

type p_input from wt_list`p_input within w_batch_run_approval
end type

type p_retrieve from wt_list`p_retrieve within w_batch_run_approval
end type

type p_clear from wt_list`p_clear within w_batch_run_approval
end type

type p_copy from wt_list`p_copy within w_batch_run_approval
end type

type dw_c from wt_list`dw_c within w_batch_run_approval
string title = "일괄구간일자"
string dataobject = "dc_ftymd"
end type

type btn_update from wt_list`btn_update within w_batch_run_approval
end type

type st_count from wt_list`st_count within w_batch_run_approval
end type

type dw_list from wt_list`dw_list within w_batch_run_approval
boolean enabled = true
string dataobject = "d_batch_run_approval"
end type

type cb_2 from pf_u_commandbutton within w_batch_run_approval
integer x = 1541
integer y = 192
integer width = 393
integer taborder = 30
boolean bringtotop = true
integer weight = 400
fontcharset fontcharset = hangeul!
string text = "실 행"
end type

event clicked;STRING sMsg, ls_sr_err_msg, la_args[]

LONG  ll

f_MicroHelp ('자료를 처리중입니다...')

f_loadingrd (true)

FOR  ll = 1  TO  dw_List.rowcount ()
   dw_List.SetRow (ll)
   dw_List.ScrollToRow (ll)
   dw_List.SelectRow (ll, TRUE)

   sMsg = Space (200)
	la_args[1] = dw_c.object.fymd[1]
	la_args[2] = dw_c.object.tymd[1]
	la_args[3] = dw_list.object.procid[ll]
	la_args[4] = ''
	la_args[5] = ''
	la_args[6] = ''
	la_args[7] = 'ref'
	SQLCA.SP_CALL( THIS, 'SR_EXEC ( ?, ?, ?, ?, ?, ?, ? )', la_args[], ls_sr_err_msg )
	sMsg       = f_nvl (SQLCA.getitemplsql (1), 'N')
   Beep (10)
   IF SQLCA.SQLCode()=-1  Then
      f_messagebox ("ORA0", "") //서버의 물리적 오류 입니다.
      rollbackJ()
      EXIT
   End IF
   IF sMsg='Y' Then
      dw_List.object.check_yn [ll] = 'Y'
      dw_List.SelectRow (ll, FALSE)
   Else
      dw_List.object.mesg [ll] = sMsg
      rollbackJ()
      f_messageBox ('SP00', sMsg)
      EXIT
   End IF
NEXT

f_loadingrd (false)

f_MicroHelp ('처리가 완료되었습니다....')
end event

