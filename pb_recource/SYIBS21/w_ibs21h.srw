forward
global type w_ibs21h from wt_listole
end type
end forward

global type w_ibs21h from wt_listole
boolean eb_direct_retrieve = true
integer ii_dddw_width = 450
end type
global w_ibs21h w_ibs21h

type variables

end variables

event wue_lastopen;call super::wue_lastopen;dw_c.object.fr_ym [1] = string (f_sysdate ('yyyy'), 'yyyymm')
dw_c.object.to_ym [1] = string (idt_workdate, 'yyyymm')
dw_c.object.dddw [1] = gnv_vari.is_user_id
IF PosA ('221,256,admin',gnv_vari.is_user_id)=0 THEN f_setprotect (dw_c, NOT FALSE, {'dddw'})
end event

on w_ibs21h.create
int iCurrent
call super::create
end on

on w_ibs21h.destroy
call super::destroy
end on

type lb_dirlist from wt_listole`lb_dirlist within w_ibs21h
end type

type ln_templeft from wt_listole`ln_templeft within w_ibs21h
end type

type ln_tempbuttom from wt_listole`ln_tempbuttom within w_ibs21h
end type

type ln_temptop from wt_listole`ln_temptop within w_ibs21h
end type

type ln_tempbutton from wt_listole`ln_tempbutton within w_ibs21h
end type

type ln_tempstart from wt_listole`ln_tempstart within w_ibs21h
end type

type ln_cond1_yline from wt_listole`ln_cond1_yline within w_ibs21h
end type

type ln_dw1_yline from wt_listole`ln_dw1_yline within w_ibs21h
end type

type ln_cond2_yline from wt_listole`ln_cond2_yline within w_ibs21h
end type

type ln_dw2_yline from wt_listole`ln_dw2_yline within w_ibs21h
end type

type ln_tempright from wt_listole`ln_tempright within w_ibs21h
end type

type uo_navi from wt_listole`uo_navi within w_ibs21h
end type

type ln_temptop_shadow from wt_listole`ln_temptop_shadow within w_ibs21h
end type

type st_windelaytime from wt_listole`st_windelaytime within w_ibs21h
end type

type p_close from wt_listole`p_close within w_ibs21h
end type

type p_excel from wt_listole`p_excel within w_ibs21h
end type

type p_print from wt_listole`p_print within w_ibs21h
end type

type p_delete from wt_listole`p_delete within w_ibs21h
end type

type p_update from wt_listole`p_update within w_ibs21h
end type

type p_input from wt_listole`p_input within w_ibs21h
end type

type p_retrieve from wt_listole`p_retrieve within w_ibs21h
end type

type p_clear from wt_listole`p_clear within w_ibs21h
end type

type p_copy from wt_listole`p_copy within w_ibs21h
end type

type dw_c from wt_listole`dw_c within w_ibs21h
string tag = "※ 사전등록 이후 매매체결 집계표 내역 (신고일 기준)"
string title = "신고구간@등록사원"
string dataobject = "dc_ftmm_dddw2"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw', gaa.corp_gr, '%,전체,', 3, "(out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )
end event

type btn_update from wt_listole`btn_update within w_ibs21h
end type

type st_count from wt_listole`st_count within w_ibs21h
end type

type dw_list from wt_listole`dw_list within w_ibs21h
end type

type st_move from wt_listole`st_move within w_ibs21h
boolean visible = false
boolean enabled = false
end type

type ole_rd from wt_listole`ole_rd within w_ibs21h
integer y = 348
integer height = 2356
boolean eb_onepage = true
end type

event ole_rd::ue_retrieve;call super::ue_retrieve;uf_fileopen ('rd_ibs21h.mrd', &
                     'fyyyymm[' + string (dw_c.object.fr_ym [1]) + '] ' + &
                     'tyyyymm[' + string (dw_c.object.to_ym [1]) + '] ' + &
                     'jugi[%] ' + &
                     'sb_cd[' + dw_c.object.dddw [1] + ']')

end event

type rb_onepage from wt_listole`rb_onepage within w_ibs21h
end type

