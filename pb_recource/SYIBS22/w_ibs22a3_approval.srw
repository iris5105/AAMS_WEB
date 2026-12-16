forward
global type w_ibs22a3_approval from wt_vertole
end type
type cb_approval from pf_u_commandbutton within w_ibs22a3_approval
end type
end forward

global type w_ibs22a3_approval from wt_vertole
integer ii_dddw_width = 500
cb_approval cb_approval
end type
global w_ibs22a3_approval w_ibs22a3_approval

event wue_retrieve;call super::wue_retrieve;cb_approval.of_setenabled (true)
dw_list.retrieve (gaa.corp_gr, dw_c.object.ymd [1], '3', dw_c.object.dddw [1])
end event

event wue_lastopen;call super::wue_lastopen;dw_c.object.ymd [1] = f_sysdate ('year')
dw_c.object.dddw [1] = '2'
end event

on w_ibs22a3_approval.create
int iCurrent
call super::create
this.cb_approval=create cb_approval
iCurrent=UpperBound(this.Control)
this.Control[iCurrent+1]=this.cb_approval
end on

on w_ibs22a3_approval.destroy
call super::destroy
destroy(this.cb_approval)
end on

event wue_clear;call super::wue_clear;cb_approval.of_setenabled (false)
end event

type lb_dirlist from wt_vertole`lb_dirlist within w_ibs22a3_approval
end type

type ln_templeft from wt_vertole`ln_templeft within w_ibs22a3_approval
end type

type ln_tempbuttom from wt_vertole`ln_tempbuttom within w_ibs22a3_approval
end type

type ln_temptop from wt_vertole`ln_temptop within w_ibs22a3_approval
end type

type ln_tempbutton from wt_vertole`ln_tempbutton within w_ibs22a3_approval
end type

type ln_tempstart from wt_vertole`ln_tempstart within w_ibs22a3_approval
end type

type ln_cond1_yline from wt_vertole`ln_cond1_yline within w_ibs22a3_approval
end type

type ln_dw1_yline from wt_vertole`ln_dw1_yline within w_ibs22a3_approval
end type

type ln_cond2_yline from wt_vertole`ln_cond2_yline within w_ibs22a3_approval
end type

type ln_dw2_yline from wt_vertole`ln_dw2_yline within w_ibs22a3_approval
end type

type ln_tempright from wt_vertole`ln_tempright within w_ibs22a3_approval
integer endy = 2984
end type

type uo_navi from wt_vertole`uo_navi within w_ibs22a3_approval
end type

type ln_temptop_shadow from wt_vertole`ln_temptop_shadow within w_ibs22a3_approval
end type

type st_windelaytime from wt_vertole`st_windelaytime within w_ibs22a3_approval
end type

type p_close from wt_vertole`p_close within w_ibs22a3_approval
end type

type p_excel from wt_vertole`p_excel within w_ibs22a3_approval
end type

type p_print from wt_vertole`p_print within w_ibs22a3_approval
end type

type p_delete from wt_vertole`p_delete within w_ibs22a3_approval
end type

type p_update from wt_vertole`p_update within w_ibs22a3_approval
end type

type p_input from wt_vertole`p_input within w_ibs22a3_approval
end type

type p_retrieve from wt_vertole`p_retrieve within w_ibs22a3_approval
end type

type p_clear from wt_vertole`p_clear within w_ibs22a3_approval
end type

type p_copy from wt_vertole`p_copy within w_ibs22a3_approval
end type

type dw_c from wt_vertole`dw_c within w_ibs22a3_approval
string title = "확인일자@확인구분"
string dataobject = "dc_ymd_dddw"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw | dual', gaa.corp_gr, "1,확인자료,,2,미확인자료,", 1, "")
end event

type btn_update from wt_vertole`btn_update within w_ibs22a3_approval
end type

type st_count from wt_vertole`st_count within w_ibs22a3_approval
end type

type dw_list from wt_vertole`dw_list within w_ibs22a3_approval
boolean visible = true
integer height = 2356
string dataobject = "d_ibs22a_approval"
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
   Else
      Object.conf_sb_cd [row] = null_s
      Object.conf_ymd [row] = null_dt
   End IF
End IF
end event

event dw_list::rowfocuschanging_return;RETURN 0
end event

event dw_list::rowfocuschanged_if;ole_rd.EVENT ue_retrieve (currentrow)
RETURN 0
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'xx_sb_cd', gaa.corp_gr, '', 1, '')
end event

type st_move from wt_vertole`st_move within w_ibs22a3_approval
integer height = 2356
end type

type ole_rd from wt_vertole`ole_rd within w_ibs22a3_approval
integer x = 2642
integer width = 2789
integer height = 2356
boolean eb_onepage = true
integer ii_zoomratio = 130
end type

event ole_rd::ue_retrieve;call super::ue_retrieve;STRING ls_rep_ym1, ls_rep_ym2
STRING   is_image, is_sb_cd
INT      fh

Blob     lb_sign

ls_rep_ym1 = MID (dw_list.object.check_ym [row],1,4) + ' 년' + string (dec (MID (dw_list.object.check_ym [row],5,2)) - 1 ) + '월'
CHOOSE CASE MID (dw_list.object.check_ym [row],5,2)
   CASE '01','02','03'
      IF MID (dw_list.object.check_ym [row],5,2)='01' THEN ls_rep_ym1 = string (dec (MID (dw_list.object.check_ym [row],1,4)) - 1) + '년 12 월'
      ls_rep_ym2 = TRIM (string (dec (MID (dw_list.object.check_ym [row],1,4)) - 1)) + ' 년 10 월 ~~ 12 월'
   CASE '04','05','06'
      ls_rep_ym2 = MID (dw_list.object.check_ym [row],1,4) + ' 년 1 월 ~~ 3 월'
   CASE '07','08','09'
      ls_rep_ym2 = MID (dw_list.object.check_ym [row],1,4) + ' 년 4 월 ~~ 6 월'
   CASE '10','11','12'
      ls_rep_ym2 = MID (dw_list.object.check_ym [row],1,4) + ' 년 7 월 ~~ 9 월'
END CHOOSE

//ole_rd.uf_fileopen ('rd_ibs22a3.mrd', &
//                         'sb_cd[' + dw_List.object.xx_sb_cd [row] + '] ' + &
//                         'rep_ym1[' + ls_rep_ym1 + '] ' + &
//                         'rep_ym2[' + ls_rep_ym2 + '] ' + &
//                         'check_ym[' + dw_list.object.check_ym [row] + ']' )

is_sb_cd = dw_List.object.xx_sb_cd [row]

SELECTBLOB sign_img
   INTO  :lb_sign
FROM  wfrm02m_sign
WHERE sb_cd = :is_sb_cd;

is_image = gnv_vari.basepath + "\photo"

BOOLEAN	lb_return

IF	SQLCA.sqlcode ()=0	then
	lb_return = mo_.Hex2File (is_image, SQLCA.is_HexFile)
	IF	NOT lb_return	Then
		f_messageBox ('ERR', '파일생성오류')
	End IF
End IF

ole_rd.uf_fileopen ('rd_ibs22a3.mrd', &
									'sb_cd[' + dw_List.object.xx_sb_cd [row] + '] ' + &
									'check_ym[' + dw_list.object.check_ym [row] + ']' + &
									'image[' + is_image + ']' )
end event

type rb_onepage from wt_vertole`rb_onepage within w_ibs22a3_approval
end type

type cb_approval from pf_u_commandbutton within w_ibs22a3_approval
integer x = 3131
integer y = 192
integer width = 357
integer taborder = 40
boolean bringtotop = true
integer weight = 400
fontcharset fontcharset = hangeul!
string text = "범위확인"
end type

event clicked;//<수정필요>
//IF  NOT dw_list.ib_range Then
//   f_messageBox ('INFO', 'SHIFT 또는 CTRL키를 이용 범위지정 후 작업 하십시오.')
//   RETURN
//End IF

LONG ll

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

