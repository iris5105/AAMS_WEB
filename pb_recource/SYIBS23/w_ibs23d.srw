forward
global type w_ibs23d from wt_listdetail
end type
type cb_approval from pf_u_commandbutton within w_ibs23d
end type
type mle_1 from u_mle within w_ibs23d
end type
end forward

global type w_ibs23d from wt_listdetail
boolean eb_direct_retrieve = true
integer ii_dddw_width = 500
cb_approval cb_approval
mle_1 mle_1
end type
global w_ibs23d w_ibs23d

event wue_retrieve;call super::wue_retrieve;cb_approval.of_setenabled (true)
mle_1.enabled = TRUE
mle_1.displayonly = TRUE
dw_list.retrieve (gaa.corp_gr, dw_c.object.ymd [1], dw_c.object.dddw [1])
end event

event wue_lastopen;call super::wue_lastopen;dw_c.object.ymd [1] = f_sysdate ('year')
dw_c.object.dddw [1] = '2'
end event

on w_ibs23d.create
int iCurrent
call super::create
this.cb_approval=create cb_approval
this.mle_1=create mle_1
iCurrent=UpperBound(this.Control)
this.Control[iCurrent+1]=this.cb_approval
this.Control[iCurrent+2]=this.mle_1
end on

on w_ibs23d.destroy
call super::destroy
destroy(this.cb_approval)
destroy(this.mle_1)
end on

event wue_clear;call super::wue_clear;cb_approval.of_setenabled (false)
mle_1.enabled = FALSE
mle_1.text = ''
end event

event resize;call super::resize;dw_detail.height = height - dw_detail.y - mle_1.height - 185 - 60
mle_1.x = dw_detail.x
mle_1.y = dw_detail.y + dw_detail.height + 30
mle_1.width = dw_detail.width
end event

type lb_dirlist from wt_listdetail`lb_dirlist within w_ibs23d
end type

type ln_templeft from wt_listdetail`ln_templeft within w_ibs23d
end type

type ln_tempbuttom from wt_listdetail`ln_tempbuttom within w_ibs23d
end type

type ln_temptop from wt_listdetail`ln_temptop within w_ibs23d
end type

type ln_tempbutton from wt_listdetail`ln_tempbutton within w_ibs23d
end type

type ln_tempstart from wt_listdetail`ln_tempstart within w_ibs23d
end type

type ln_cond1_yline from wt_listdetail`ln_cond1_yline within w_ibs23d
end type

type ln_dw1_yline from wt_listdetail`ln_dw1_yline within w_ibs23d
end type

type ln_cond2_yline from wt_listdetail`ln_cond2_yline within w_ibs23d
end type

type ln_dw2_yline from wt_listdetail`ln_dw2_yline within w_ibs23d
end type

type ln_tempright from wt_listdetail`ln_tempright within w_ibs23d
end type

type uo_navi from wt_listdetail`uo_navi within w_ibs23d
end type

type ln_temptop_shadow from wt_listdetail`ln_temptop_shadow within w_ibs23d
end type

type st_windelaytime from wt_listdetail`st_windelaytime within w_ibs23d
end type

type p_close from wt_listdetail`p_close within w_ibs23d
end type

type p_excel from wt_listdetail`p_excel within w_ibs23d
end type

type p_print from wt_listdetail`p_print within w_ibs23d
end type

type p_delete from wt_listdetail`p_delete within w_ibs23d
end type

type p_update from wt_listdetail`p_update within w_ibs23d
end type

type p_input from wt_listdetail`p_input within w_ibs23d
end type

type p_retrieve from wt_listdetail`p_retrieve within w_ibs23d
end type

type p_clear from wt_listdetail`p_clear within w_ibs23d
end type

type p_copy from wt_listdetail`p_copy within w_ibs23d
end type

type dw_c from wt_listdetail`dw_c within w_ibs23d
string title = "확인일자@확인구분"
string dataobject = "dc_ymd_dddw"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw | dual', gaa.corp_gr, "1,확인자료,,2,미확인자료,", 1, "")
end event

type btn_update from wt_listdetail`btn_update within w_ibs23d
end type

type st_count from wt_listdetail`st_count within w_ibs23d
end type

type dw_list from wt_listdetail`dw_list within w_ibs23d
string dataobject = "d_ibs23d"
boolean eb_null_line = false
end type

event dw_list::itemchanged;call super::itemchanged;IF AncestorReturnVALUE=1 THEN RETURN 1

IF dwo.name='chk1'   Then
   IF Object.sb_color [row]=128  Then
      f_messageBox ('ERR','본인확인 되지 않았습니다.')
      RETURN 1
   End IF
   IF data='Y' Then
      Object.conf_sb_cd [row] = gnv_vari.is_user_id
      Object.conf_ymd [row] = f_sysdate ('')
      POST EVENT ue_setenabled (eb_new_false, eb_copy_false, eb_delete_false)
   Else
      Object.conf_sb_cd [row] = null_s
      Object.conf_ymd [row] = null_dt
      POST EVENT ue_setenabled (eb_new_false, eb_copy_false, eb_delete_false)
   End IF
End IF
end event

event dw_list::rowfocuschanging_return;RETURN 0
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'xx_sb_cd', gaa.corp_gr, '', 1, '')
end event

type dw_detail from wt_listdetail`dw_detail within w_ibs23d
integer height = 960
string dataobject = "d_ibs23b"
boolean ibsetlist4subbtn = false
end type

event dw_detail::ue_retrieve;call super::ue_retrieve;retrieve (gaa.corp_gr, dw_list.object.bs_cd [iRow], dw_list.object.check_ym [iRow])
end event

event dw_detail::rowfocuschanged_if;call super::rowfocuschanged_if;mle_1.text = dw_detail.object.answer_detail [dw_detail.getrow()]

RETURN ancestorReturnValue
end event

event dw_detail::buttonup;call super::buttonup;IF row=0  THEN RETURN

IF dwo.name = 'p_file'  Then
   str_parameter  sp

   STRING   ls_key

   IF f_null (dw_detail.object.file_key [row])  Then
      f_messageBox ('ERR', '저장된 파일이 없습니다.')
      RETURN
   End IF

   sp.str [1] = dw_detail.object.file_key [row]
   sp.str [2] = '00111'

   openwithparm (w_file_manage, sp)
End IF
end event

event dw_detail::ue_protect;call super::ue_protect;dw_detail.uf_protect (0, dw_detail.ia_protect [2])
end event

type st_move from wt_listdetail`st_move within w_ibs23d
end type

type cb_approval from pf_u_commandbutton within w_ibs23d
integer x = 3131
integer y = 192
integer width = 357
integer taborder = 40
boolean bringtotop = true
integer weight = 400
fontcharset fontcharset = hangeul!
string text = "범위확인"
end type

event clicked;LONG ll

ll = dw_list.GetSelectedRow (0)
DO WHILE ll>0
   IF dw_list.object.sb_color [ll]<>128   Then
      IF dw_list.object.chk1 [ll]='N' Then
         dw_list.object.chk1 [ll] = 'Y'
         dw_list.object.conf_sb_cd [ll] = gnv_vari.is_user_id
         dw_list.object.conf_ymd [ll] = f_sysdate ('')
      Else
         dw_list.object.chk1 [ll] = 'N'
         dw_list.object.conf_sb_cd [ll] = null_s
         dw_list.object.conf_ymd [ll] = null_dt
      End IF
   End IF
   ll = dw_list.GetSelectedRow (ll)
LOOP
end event

type mle_1 from u_mle within w_ibs23d
integer x = 50
integer y = 2456
integer width = 5381
integer height = 248
integer taborder = 40
boolean bringtotop = true
string text = "답변 상세내역"
boolean displayonly = true
boolean scaletoright = true
end type

