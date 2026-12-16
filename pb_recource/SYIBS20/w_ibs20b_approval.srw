forward
global type w_ibs20b_approval from wt_vertole
end type
end forward

global type w_ibs20b_approval from wt_vertole
integer ii_dddw_width = 500
integer ii_dddw_width2 = 500
end type
global w_ibs20b_approval w_ibs20b_approval

on w_ibs20b_approval.create
int iCurrent
call super::create
end on

on w_ibs20b_approval.destroy
call super::destroy
end on

event wue_retrieve;call super::wue_retrieve;dw_list.retrieve (gaa.corp_gr, dw_c.object.fymd [1], dw_c.object.tymd [1], dw_c.object.dddw [1], dw_c.object.dddw2 [1])
end event

event wue_lastopen;call super::wue_lastopen;dw_c.object.fymd [1] = f_sysdate ('yyyy')
dw_c.object.tymd [1] = idt_workdate
dw_c.object.dddw [1] = '%'
dw_c.object.dddw2 [1] = '%'
end event

type lb_dirlist from wt_vertole`lb_dirlist within w_ibs20b_approval
end type

type ln_templeft from wt_vertole`ln_templeft within w_ibs20b_approval
end type

type ln_tempbuttom from wt_vertole`ln_tempbuttom within w_ibs20b_approval
end type

type ln_temptop from wt_vertole`ln_temptop within w_ibs20b_approval
end type

type ln_tempbutton from wt_vertole`ln_tempbutton within w_ibs20b_approval
end type

type ln_tempstart from wt_vertole`ln_tempstart within w_ibs20b_approval
end type

type ln_cond1_yline from wt_vertole`ln_cond1_yline within w_ibs20b_approval
end type

type ln_dw1_yline from wt_vertole`ln_dw1_yline within w_ibs20b_approval
end type

type ln_cond2_yline from wt_vertole`ln_cond2_yline within w_ibs20b_approval
end type

type ln_dw2_yline from wt_vertole`ln_dw2_yline within w_ibs20b_approval
end type

type ln_tempright from wt_vertole`ln_tempright within w_ibs20b_approval
integer endy = 2984
end type

type uo_navi from wt_vertole`uo_navi within w_ibs20b_approval
end type

type ln_temptop_shadow from wt_vertole`ln_temptop_shadow within w_ibs20b_approval
end type

type st_windelaytime from wt_vertole`st_windelaytime within w_ibs20b_approval
end type

type p_close from wt_vertole`p_close within w_ibs20b_approval
end type

type p_excel from wt_vertole`p_excel within w_ibs20b_approval
end type

type p_print from wt_vertole`p_print within w_ibs20b_approval
end type

type p_delete from wt_vertole`p_delete within w_ibs20b_approval
end type

type p_update from wt_vertole`p_update within w_ibs20b_approval
end type

type p_input from wt_vertole`p_input within w_ibs20b_approval
end type

type p_retrieve from wt_vertole`p_retrieve within w_ibs20b_approval
end type

type p_clear from wt_vertole`p_clear within w_ibs20b_approval
end type

type p_copy from wt_vertole`p_copy within w_ibs20b_approval
end type

type dw_c from wt_vertole`dw_c within w_ibs20b_approval
string title = "자료작성구간@자료구분@승인사원"
string dataobject = "dc_ftymd_dddw2"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (THIS, 'dddw | dual', gaa.corp_gr, "O,승인자료,,X,미승인자료,,%,전체,", 1, "")
F_DDDWCTL  (THIS, 'dddw2 | sb_cd', gaa.corp_gr, '%,전체,', 9, "out_ymd is null")
end event

type btn_update from wt_vertole`btn_update within w_ibs20b_approval
end type

type st_count from wt_vertole`st_count within w_ibs20b_approval
end type

type dw_list from wt_vertole`dw_list within w_ibs20b_approval
boolean visible = true
integer height = 2356
string dataobject = "d_ibs20b_approval"
string isrowcheck4objdelete = "tr_form=1=a"
string setlist4rowpointcolor = "tr_form=1=a"
boolean eb_null_line = false
end type

event dw_list::itemchanged;call super::itemchanged;IF AncestorReturnVALUE=1 THEN RETURN 1

CHOOSE CASE dwo.name
   CASE 'hsj'
      IF data='1' Then
         Object.conf_ymd [row] = f_sysdate ('')
         Object.conf_sb_cd [row] = gnv_vari.is_user_id
         Object.xx_conf_sb_cd [row] = gnv_vari.is_user_nm
      Else
         Object.conf_ymd [row] = null_dt
         Object.conf_sb_cd [row] = null_s
         Object.xx_conf_sb_cd [row] = null_s
      End IF
      EVENT ue_setenabled (eb_new_false, eb_copy_false, eb_delete_false)
END CHOOSE
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl  (this, 'sb_cd', gaa.corp_gr, '', 1, '')
end event

type st_move from wt_vertole`st_move within w_ibs20b_approval
integer height = 2356
end type

type ole_rd from wt_vertole`ole_rd within w_ibs20b_approval
integer height = 2356
end type

event ole_rd::ue_retrieve;call super::ue_retrieve;IF Parent.EVENT wue_confirmupdate4close ()=0  Then
	ole_rd.uf_fileopen ('rd_ibs20b_' + dw_List.object.tr_form [row] + '.mrd', &
											'p_form[' + dw_List.object.tr_form [row] + '] ' + &
											'p_gu[' + dw_List.object.tr_gu [row] + '] ' + &
											'p_sb_cd[' + dw_List.object.sb_cd [row] + '] ' + &
											'p_ymd[' + string (dw_List.object.tr_ymd [row], 'yyyy.mm.dd') + ']' + &
											'p_seq[' + string (dw_List.object.seq [row]) + ']')
End IF
end event

type rb_onepage from wt_vertole`rb_onepage within w_ibs20b_approval
end type

