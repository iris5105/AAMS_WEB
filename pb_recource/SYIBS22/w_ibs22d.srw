forward
global type w_ibs22d from wt_listole
end type
end forward

global type w_ibs22d from wt_listole
boolean eb_direct_retrieve = true
end type
global w_ibs22d w_ibs22d

type variables
STRING   is_ym
end variables

on w_ibs22d.create
int iCurrent
call super::create
end on

on w_ibs22d.destroy
call super::destroy
end on

event wue_retrieve;call super::wue_retrieve;SELECT  max (check_ym)
  INTO  :is_ym
FROM    self_check b1
WHERE   corp_gr = :gaa.corp_gr
  AND   sb_cd = :gnv_vari.is_user_id
  AND   ho    = '2';

is_ym = SQLCA.getitemstring (1)

dw_list.retrieve (gaa.corp_gr, gnv_vari.is_user_id, is_ym)
end event

type lb_dirlist from wt_listole`lb_dirlist within w_ibs22d
end type

type ln_templeft from wt_listole`ln_templeft within w_ibs22d
end type

type ln_tempbuttom from wt_listole`ln_tempbuttom within w_ibs22d
end type

type ln_temptop from wt_listole`ln_temptop within w_ibs22d
end type

type ln_tempbutton from wt_listole`ln_tempbutton within w_ibs22d
end type

type ln_tempstart from wt_listole`ln_tempstart within w_ibs22d
end type

type ln_cond1_yline from wt_listole`ln_cond1_yline within w_ibs22d
end type

type ln_dw1_yline from wt_listole`ln_dw1_yline within w_ibs22d
end type

type ln_cond2_yline from wt_listole`ln_cond2_yline within w_ibs22d
end type

type ln_dw2_yline from wt_listole`ln_dw2_yline within w_ibs22d
end type

type ln_tempright from wt_listole`ln_tempright within w_ibs22d
end type

type uo_navi from wt_listole`uo_navi within w_ibs22d
end type

type ln_temptop_shadow from wt_listole`ln_temptop_shadow within w_ibs22d
end type

type st_windelaytime from wt_listole`st_windelaytime within w_ibs22d
end type

type p_close from wt_listole`p_close within w_ibs22d
end type

type p_excel from wt_listole`p_excel within w_ibs22d
end type

type p_print from wt_listole`p_print within w_ibs22d
end type

type p_delete from wt_listole`p_delete within w_ibs22d
end type

type p_update from wt_listole`p_update within w_ibs22d
end type

type p_input from wt_listole`p_input within w_ibs22d
end type

type p_retrieve from wt_listole`p_retrieve within w_ibs22d
end type

type p_clear from wt_listole`p_clear within w_ibs22d
end type

type p_copy from wt_listole`p_copy within w_ibs22d
end type

type dw_c from wt_listole`dw_c within w_ibs22d
boolean visible = false
end type

type btn_update from wt_listole`btn_update within w_ibs22d
end type

type st_count from wt_listole`st_count within w_ibs22d
end type

type dw_list from wt_listole`dw_list within w_ibs22d
boolean visible = true
integer y = 160
integer height = 236
string dataobject = "d_ibs22d"
boolean hscrollbar = false
boolean vscrollbar = false
boolean livescroll = false
end type

event dw_list::itemchanged;call super::itemchanged;IF AncestorReturnValue=1 THEN RETURN 1

IF dwo.name='answer' Then
   IF data='Y' THEN Object.answer_dt [row] = f_sysdate ('') ELSE Object.answer_dt [row] = null_dt
End IF
EVENT ue_setenabled (eb_new_false, eb_copy_false, eb_delete_false)
end event

event dw_list::ue_protect;call super::ue_protect;IF   f_null (Object.answer_dt [row]) OR string (Object.answer_dt [row],'yyyymmdd')>=string (idt_workdate,'yyyymmdd')   Then
   uf_protect (row, ia_protect [1])
Else
   uf_protect (row, ia_protect [2])
End IF
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (this, 'sb_cd', gaa.corp_gr, '', 1, '')
end event

type st_move from wt_listole`st_move within w_ibs22d
boolean visible = false
integer y = 400
boolean enabled = false
end type

type ole_rd from wt_listole`ole_rd within w_ibs22d
integer y = 424
integer height = 2152
integer ii_zoomratio = 140
end type

event ole_rd::ue_retrieve;call super::ue_retrieve;STRING	is_image, is_sb_cd

BLOB	lb_sign

BOOLEAN	lb_return

is_sb_cd = dw_list.object.sb_cd [1]

// 서명이 있는 경우
IF dw_list.object.answer [1] = 'Y'  Then
   SELECTBLOB sign_img
      INTO  :lb_sign
   FROM  fw_user_mst_sign
   WHERE sb_cd = :is_sb_cd;
END IF

is_image = gnv_vari.basepath + "\photo"

IF	SQLCA.sqlcode ()=0	then
	lb_return = mo_.Hex2File (is_image, SQLCA.is_HexFile)
	IF	NOT lb_return	Then
		f_messageBox ('ERR', '파일생성오류')
	End IF
End IF

ole_rd.uf_fileopen ('rd_ibs22a2.mrd', &
                        'sb_cd[' + is_sb_cd + '] ' + &
                        'check_ym[' + is_ym + ']' + &
                        'image[' + is_image + ']' )

end event

type rb_onepage from wt_listole`rb_onepage within w_ibs22d
end type

