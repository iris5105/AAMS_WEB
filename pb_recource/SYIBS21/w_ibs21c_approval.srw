forward
global type w_ibs21c_approval from wt_listole
end type
end forward

global type w_ibs21c_approval from wt_listole
boolean eb_direct_retrieve = true
end type
global w_ibs21c_approval w_ibs21c_approval

type variables

end variables

on w_ibs21c_approval.create
int iCurrent
call super::create
end on

on w_ibs21c_approval.destroy
call super::destroy
end on

event wue_postopen;call super::wue_postopen;dw_c.object.ymd [1] = idt_workdate
end event

type lb_dirlist from wt_listole`lb_dirlist within w_ibs21c_approval
end type

type ln_templeft from wt_listole`ln_templeft within w_ibs21c_approval
end type

type ln_tempbuttom from wt_listole`ln_tempbuttom within w_ibs21c_approval
end type

type ln_temptop from wt_listole`ln_temptop within w_ibs21c_approval
end type

type ln_tempbutton from wt_listole`ln_tempbutton within w_ibs21c_approval
end type

type ln_tempstart from wt_listole`ln_tempstart within w_ibs21c_approval
end type

type ln_cond1_yline from wt_listole`ln_cond1_yline within w_ibs21c_approval
end type

type ln_dw1_yline from wt_listole`ln_dw1_yline within w_ibs21c_approval
end type

type ln_cond2_yline from wt_listole`ln_cond2_yline within w_ibs21c_approval
end type

type ln_dw2_yline from wt_listole`ln_dw2_yline within w_ibs21c_approval
end type

type ln_tempright from wt_listole`ln_tempright within w_ibs21c_approval
end type

type uo_navi from wt_listole`uo_navi within w_ibs21c_approval
end type

type ln_temptop_shadow from wt_listole`ln_temptop_shadow within w_ibs21c_approval
end type

type st_windelaytime from wt_listole`st_windelaytime within w_ibs21c_approval
end type

type p_close from wt_listole`p_close within w_ibs21c_approval
end type

type p_excel from wt_listole`p_excel within w_ibs21c_approval
end type

type p_print from wt_listole`p_print within w_ibs21c_approval
end type

type p_delete from wt_listole`p_delete within w_ibs21c_approval
end type

type p_update from wt_listole`p_update within w_ibs21c_approval
end type

type p_input from wt_listole`p_input within w_ibs21c_approval
end type

type p_retrieve from wt_listole`p_retrieve within w_ibs21c_approval
end type

type p_clear from wt_listole`p_clear within w_ibs21c_approval
end type

type p_copy from wt_listole`p_copy within w_ibs21c_approval
end type

type dw_c from wt_listole`dw_c within w_ibs21c_approval
string title = "조회기준일자"
string dataobject = "dc_ymd"
end type

type btn_update from wt_listole`btn_update within w_ibs21c_approval
end type

type st_count from wt_listole`st_count within w_ibs21c_approval
end type

type dw_list from wt_listole`dw_list within w_ibs21c_approval
end type

type st_move from wt_listole`st_move within w_ibs21c_approval
boolean visible = false
boolean enabled = false
end type

type ole_rd from wt_listole`ole_rd within w_ibs21c_approval
integer y = 348
integer height = 2356
boolean eb_onepage = true
end type

event ole_rd::ue_retrieve;call super::ue_retrieve;uf_fileopen ('rd_ibs21c.mrd', 'ymd[' + string (dw_c.object.ymd [1], 'yyyymmdd') + ']')

end event

type rb_onepage from wt_listole`rb_onepage within w_ibs21c_approval
end type

