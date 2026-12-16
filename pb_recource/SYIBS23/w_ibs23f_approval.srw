forward
global type w_ibs23f_approval from wt_list
end type
end forward

global type w_ibs23f_approval from wt_list
boolean eb_direct_retrieve = true
end type
global w_ibs23f_approval w_ibs23f_approval

on w_ibs23f_approval.create
int iCurrent
call super::create
end on

on w_ibs23f_approval.destroy
call super::destroy
end on

event wue_retrieve;call super::wue_retrieve;dw_list.retrieve (gaa.corp_gr, dw_c.object.fymd [1], dw_c.object.tymd [1])
end event

event wue_lastopen;call super::wue_lastopen;dw_c.object.fymd [1] = f_sysdate ('yyyy')
dw_c.object.tymd [1] = idt_workdate
end event

type lb_dirlist from wt_list`lb_dirlist within w_ibs23f_approval
end type

type ln_templeft from wt_list`ln_templeft within w_ibs23f_approval
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs23f_approval
end type

type ln_temptop from wt_list`ln_temptop within w_ibs23f_approval
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs23f_approval
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs23f_approval
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs23f_approval
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs23f_approval
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs23f_approval
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs23f_approval
end type

type ln_tempright from wt_list`ln_tempright within w_ibs23f_approval
end type

type uo_navi from wt_list`uo_navi within w_ibs23f_approval
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs23f_approval
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs23f_approval
end type

type p_close from wt_list`p_close within w_ibs23f_approval
end type

type p_excel from wt_list`p_excel within w_ibs23f_approval
end type

type p_print from wt_list`p_print within w_ibs23f_approval
end type

type p_delete from wt_list`p_delete within w_ibs23f_approval
end type

type p_update from wt_list`p_update within w_ibs23f_approval
end type

type p_input from wt_list`p_input within w_ibs23f_approval
end type

type p_retrieve from wt_list`p_retrieve within w_ibs23f_approval
end type

type p_clear from wt_list`p_clear within w_ibs23f_approval
end type

type p_copy from wt_list`p_copy within w_ibs23f_approval
end type

type dw_c from wt_list`dw_c within w_ibs23f_approval
string title = "등록구간"
string dataobject = "dc_ftymd"
end type

type btn_update from wt_list`btn_update within w_ibs23f_approval
end type

type st_count from wt_list`st_count within w_ibs23f_approval
end type

type dw_list from wt_list`dw_list within w_ibs23f_approval
integer height = 2356
string dataobject = "d_ibs23f_approval"
end type

