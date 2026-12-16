forward
global type w_ibs20e from wt_listole
end type
end forward

global type w_ibs20e from wt_listole
boolean eb_direct_retrieve = true
integer ii_dddw_width = 500
end type
global w_ibs20e w_ibs20e

type variables

end variables

event wue_lastopen;call super::wue_lastopen;dw_c.object.fymd [1] = f_sysdate ('yyyy')
dw_c.object.tymd [1] = idt_workdate
dw_c.object.dddw [1]   = '%'
end event

on w_ibs20e.create
int iCurrent
call super::create
end on

on w_ibs20e.destroy
call super::destroy
end on

type lb_dirlist from wt_listole`lb_dirlist within w_ibs20e
end type

type ln_templeft from wt_listole`ln_templeft within w_ibs20e
end type

type ln_tempbuttom from wt_listole`ln_tempbuttom within w_ibs20e
end type

type ln_temptop from wt_listole`ln_temptop within w_ibs20e
end type

type ln_tempbutton from wt_listole`ln_tempbutton within w_ibs20e
end type

type ln_tempstart from wt_listole`ln_tempstart within w_ibs20e
end type

type ln_cond1_yline from wt_listole`ln_cond1_yline within w_ibs20e
end type

type ln_dw1_yline from wt_listole`ln_dw1_yline within w_ibs20e
end type

type ln_cond2_yline from wt_listole`ln_cond2_yline within w_ibs20e
end type

type ln_dw2_yline from wt_listole`ln_dw2_yline within w_ibs20e
end type

type ln_tempright from wt_listole`ln_tempright within w_ibs20e
end type

type uo_navi from wt_listole`uo_navi within w_ibs20e
end type

type ln_temptop_shadow from wt_listole`ln_temptop_shadow within w_ibs20e
end type

type st_windelaytime from wt_listole`st_windelaytime within w_ibs20e
end type

type p_close from wt_listole`p_close within w_ibs20e
end type

type p_excel from wt_listole`p_excel within w_ibs20e
end type

type p_print from wt_listole`p_print within w_ibs20e
end type

type p_delete from wt_listole`p_delete within w_ibs20e
end type

type p_update from wt_listole`p_update within w_ibs20e
end type

type p_input from wt_listole`p_input within w_ibs20e
end type

type p_retrieve from wt_listole`p_retrieve within w_ibs20e
end type

type p_clear from wt_listole`p_clear within w_ibs20e
end type

type p_copy from wt_listole`p_copy within w_ibs20e
end type

type dw_c from wt_listole`dw_c within w_ibs20e
string tag = "※ 수익자 정보제공 요청 리포트 (기간구분 선택 가능)"
string title = "조회구간@조회기준일자"
string dataobject = "dc_ftymd_dddw"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (THIS, 'dddw | gubun', gaa.corp_gr, '%,전체,', 2, '')
end event

type btn_update from wt_listole`btn_update within w_ibs20e
end type

type st_count from wt_listole`st_count within w_ibs20e
end type

type dw_list from wt_listole`dw_list within w_ibs20e
end type

type st_move from wt_listole`st_move within w_ibs20e
boolean visible = false
boolean enabled = false
end type

type ole_rd from wt_listole`ole_rd within w_ibs20e
integer y = 348
integer height = 2356
boolean eb_onepage = true
end type

event ole_rd::ue_retrieve;call super::ue_retrieve;uf_fileopen ('rd_ibs20e.mrd', &
                     'fymd[' + string (dw_c.object.fymd [1], 'yyyy.mm.dd') + '] ' + &
                     'tymd[' + string (dw_c.object.tymd [1], 'yyyy.mm.dd') + '] ' + &
                     'gub[' + dw_c.object.dddw [1] + ']')

end event

type rb_onepage from wt_listole`rb_onepage within w_ibs20e
end type

