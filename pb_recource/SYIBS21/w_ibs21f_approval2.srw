forward
global type w_ibs21f_approval2 from wt_vertdetail
end type
end forward

global type w_ibs21f_approval2 from wt_vertdetail
boolean eb_direct_retrieve = true
end type
global w_ibs21f_approval2 w_ibs21f_approval2

type variables

end variables

on w_ibs21f_approval2.create
int iCurrent
call super::create
end on

on w_ibs21f_approval2.destroy
call super::destroy
end on

event wue_lastopen;call super::wue_lastopen;dw_c.object.fr_ym [1] = string (f_sysdate ('yyyy'), 'yyyymm')
dw_c.object.to_ym [1] = string (idt_workdate, 'yyyymm')
end event

event wue_retrieve;call super::wue_retrieve;dw_list.retrieve (gaa.corp_gr, dw_c.object.fr_ym [1], dw_c.object.to_ym [1])
end event

type lb_dirlist from wt_vertdetail`lb_dirlist within w_ibs21f_approval2
end type

type ln_templeft from wt_vertdetail`ln_templeft within w_ibs21f_approval2
end type

type ln_tempbuttom from wt_vertdetail`ln_tempbuttom within w_ibs21f_approval2
end type

type ln_temptop from wt_vertdetail`ln_temptop within w_ibs21f_approval2
end type

type ln_tempbutton from wt_vertdetail`ln_tempbutton within w_ibs21f_approval2
end type

type ln_tempstart from wt_vertdetail`ln_tempstart within w_ibs21f_approval2
end type

type ln_cond1_yline from wt_vertdetail`ln_cond1_yline within w_ibs21f_approval2
end type

type ln_dw1_yline from wt_vertdetail`ln_dw1_yline within w_ibs21f_approval2
end type

type ln_cond2_yline from wt_vertdetail`ln_cond2_yline within w_ibs21f_approval2
end type

type ln_dw2_yline from wt_vertdetail`ln_dw2_yline within w_ibs21f_approval2
end type

type ln_tempright from wt_vertdetail`ln_tempright within w_ibs21f_approval2
integer endy = 2984
end type

type uo_navi from wt_vertdetail`uo_navi within w_ibs21f_approval2
end type

type ln_temptop_shadow from wt_vertdetail`ln_temptop_shadow within w_ibs21f_approval2
end type

type st_windelaytime from wt_vertdetail`st_windelaytime within w_ibs21f_approval2
end type

type p_close from wt_vertdetail`p_close within w_ibs21f_approval2
end type

type p_excel from wt_vertdetail`p_excel within w_ibs21f_approval2
end type

type p_print from wt_vertdetail`p_print within w_ibs21f_approval2
end type

type p_delete from wt_vertdetail`p_delete within w_ibs21f_approval2
end type

type p_update from wt_vertdetail`p_update within w_ibs21f_approval2
end type

type p_input from wt_vertdetail`p_input within w_ibs21f_approval2
end type

type p_retrieve from wt_vertdetail`p_retrieve within w_ibs21f_approval2
end type

type p_clear from wt_vertdetail`p_clear within w_ibs21f_approval2
end type

type p_copy from wt_vertdetail`p_copy within w_ibs21f_approval2
end type

type dw_c from wt_vertdetail`dw_c within w_ibs21f_approval2
string title = "대상구간"
string dataobject = "dc_ftmm"
end type

type btn_update from wt_vertdetail`btn_update within w_ibs21f_approval2
end type

type st_count from wt_vertdetail`st_count within w_ibs21f_approval2
end type

type dw_list from wt_vertdetail`dw_list within w_ibs21f_approval2
integer height = 2356
string dataobject = "d_ibs21f_approval21"
end type

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'meme_gb', gaa.corp_gr, '', 1, '')
F_DDDWCTL (THIS, 'y1_gb', gaa.corp_gr, '', 1, '')
F_DDDWCTL (THIS, 'geajwa_gb', gaa.corp_gr, '', 1, '')
F_DDDWCTL (THIS, 'sangp_gb', gaa.corp_gr, '', 1, '')
F_DDDWCTL (THIS, 'tr_co_cd', gaa.corp_gr, '', 1, '')
F_DDDWCTL (THIS, 'conf_gb', gaa.corp_gr, '', 1, '')
end event

type dw_detail from wt_vertdetail`dw_detail within w_ibs21f_approval2
integer height = 2356
string title = "매매내역"
string dataobject = "d_ibs21f_approval22"
boolean ibsetlist4subbtn = false
string is_resize_column = "bigo"
end type

event dw_detail::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (THIS, 'meme_gb', gaa.corp_gr, '', 1, '')
F_DDDWCTL (THIS, 'sangp_gb', gaa.corp_gr, '', 1, '')
F_DDDWCTL (THIS, 'relation', gaa.corp_gr, '', 1, '')
F_DDDWCTL (THIS, 'tr_co_cd', gaa.corp_gr, '', 1, '')
end event

event dw_detail::ue_retrieve;call super::ue_retrieve;dw_detail.retrieve (gaa.corp_gr, dw_c.object.fr_ym [1], dw_c.object.to_ym [1], dw_list.object.sb_cd [iRow])
end event

type st_move from wt_vertdetail`st_move within w_ibs21f_approval2
integer height = 2356
end type

