forward
global type w_ibs23a_role from w_response_s
end type
type cb_1 from pf_u_commandbutton within w_ibs23a_role
end type
end forward

global type w_ibs23a_role from w_response_s
integer width = 2139
integer height = 1776
boolean controlmenu = false
long backcolor = 553648127
cb_1 cb_1
end type
global w_ibs23a_role w_ibs23a_role

type variables
str_parameter  sp
end variables

on w_ibs23a_role.create
int iCurrent
call super::create
this.cb_1=create cb_1
iCurrent=UpperBound(this.Control)
this.Control[iCurrent+1]=this.cb_1
end on

on w_ibs23a_role.destroy
call super::destroy
destroy(this.cb_1)
end on

event open;call super::open;dw_view.settransobject (SQLCA)

sp = message.powerobjectparm
end event

type ln_tempbutton from w_response_s`ln_tempbutton within w_ibs23a_role
end type

type ln_tempstart from w_response_s`ln_tempstart within w_ibs23a_role
end type

type ln_templeft from w_response_s`ln_templeft within w_ibs23a_role
end type

type ln_cond_start from w_response_s`ln_cond_start within w_ibs23a_role
end type

type ln_tempright from w_response_s`ln_tempright within w_ibs23a_role
end type

type ln_cond1_yline from w_response_s`ln_cond1_yline within w_ibs23a_role
end type

type ln_dw1_yline from w_response_s`ln_dw1_yline within w_ibs23a_role
end type

type dw_view from w_response_s`dw_view within w_ibs23a_role
integer width = 2034
integer height = 1520
string dataobject = "d_ibs23a_role"
end type

event dw_view::ue_retrieve;call super::ue_retrieve;retrieve (gaa.corp_gr, gnv_vari.is_sys_id, sp.str [1])
end event

event dw_view::itemchanged;call super::itemchanged;//STRING ls_bs_cd, la_queue[]
//
//LONG   ll, ll_queue
//
//IF dwo.name='chk'  Then
// //상위 항목변경 시 하위항목도 같이 변경
// la_queue [1] = Object.dept_cd [row]
// ll_queue = 0
// 
// DO WHILE TRUE
//    IF upperbound (la_queue)=ll_queue THEN EXIT
//    ll_queue ++
//    ls_bs_cd = la_queue [ll_queue]
//    
//    FOR  ll = row + 1  TO  rowcount()
//       IF Object.dept_parent [ll]=ls_bs_cd Then
//          Object.chk [ll] = data
//          la_queue [upperbound (la_queue) + 1] = Object.dept_cd [ll]
//       End IF
//    NEXT
// LOOP
//End IF
end event

event dw_view::clicked;call super::clicked;LONG ll

STRING   ls_chk

IF dw_view.rowcount()=0 THEN RETURN
IF dwo.name='chk_all'   Then
   FOR  ll = 1  TO  dw_view.rowcount()
      IF f_null (ls_chk) THEN ls_chk = IIF (dw_view.object.chk [ll]='Y','N','Y')
      dw_view.object.chk [ll] = ls_chk
   NEXT
End IF
end event

type cb_1 from pf_u_commandbutton within w_ibs23a_role
integer x = 1627
integer y = 1564
integer width = 462
integer taborder = 20
boolean bringtotop = true
integer weight = 400
string text = "닫기"
end type

event clicked;call super::clicked;LONG ll, ll_min, ll_cnt

STRING   ls_list, ls_dept_nm

str_parameter  sp_1

ls_list = ''
ll_cnt = 0
//FOR  ll = 1  TO  dw_view.rowcount()
// IF dw_view.object.chk [ll]='Y'   Then
//    ll_cnt ++
//    IF f_num (ll_min)=0  Then
//       ll_min = long (dw_view.object.lvl_cd [ll])
//       ls_dept_nm = string (dw_view.object.dept_nm [ll])
//    Else
//       IF ll_min > long (dw_view.object.lvl_cd [ll])   Then
//          ll_min = long (dw_view.object.lvl_cd [ll])
//          ls_dept_nm = string (dw_view.object.dept_nm [ll])
//       End IF
//    End IF
// End IF
//NEXT

FOR  ll = 1  TO  dw_view.rowcount()
   IF dw_view.object.chk [ll]='Y'   Then
      ll_cnt ++
      IF f_null (ls_list)  Then
         ls_list += string (dw_view.object.dept_cd [ll])
         ls_dept_nm = string (dw_view.object.dept_knm [ll])
      Else
         ls_list += ';' + string (dw_view.object.dept_cd [ll])
      End IF
   End IF
NEXT

ls_dept_nm += '등 ' + string (ll_cnt) + '개 부서'

IF ll_cnt>0 Then
   sp_1.str [1] = ls_list
   sp_1.str [2] = ls_dept_nm
Else
   sp_1.str [1] = ''
   sp_1.str [2] = ''
End IF
CloseWithReturn (parent, sp_1)
end event

