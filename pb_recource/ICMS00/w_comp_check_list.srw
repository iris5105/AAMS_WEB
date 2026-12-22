forward
global type w_comp_check_list from wt_list
end type
end forward

global type w_comp_check_list from wt_list
boolean eb_direct_retrieve = true
string is_init_value = "%"
end type
global w_comp_check_list w_comp_check_list

type variables
INT	il_seq
end variables

on w_comp_check_list.create
int iCurrent
call super::create
end on

on w_comp_check_list.destroy
call super::destroy
end on

event wue_retrieve;call super::wue_retrieve;dw_List.retrieve (dw_c.object.dddw [1])
end event

event wue_lastopen;call super::wue_lastopen;dw_c.object.dddw [1] = '%'
end event

type lb_dirlist from wt_list`lb_dirlist within w_comp_check_list
end type

type ln_templeft from wt_list`ln_templeft within w_comp_check_list
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_comp_check_list
end type

type ln_temptop from wt_list`ln_temptop within w_comp_check_list
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_comp_check_list
end type

type ln_tempstart from wt_list`ln_tempstart within w_comp_check_list
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_comp_check_list
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_comp_check_list
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_comp_check_list
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_comp_check_list
end type

type ln_tempright from wt_list`ln_tempright within w_comp_check_list
end type

type uo_navi from wt_list`uo_navi within w_comp_check_list
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_comp_check_list
end type

type st_windelaytime from wt_list`st_windelaytime within w_comp_check_list
end type

type st_top_rect from wt_list`st_top_rect within w_comp_check_list
end type

type p_close from wt_list`p_close within w_comp_check_list
end type

type p_excel from wt_list`p_excel within w_comp_check_list
end type

type p_print from wt_list`p_print within w_comp_check_list
end type

type p_delete from wt_list`p_delete within w_comp_check_list
end type

type p_update from wt_list`p_update within w_comp_check_list
end type

type p_input from wt_list`p_input within w_comp_check_list
end type

type p_retrieve from wt_list`p_retrieve within w_comp_check_list
end type

type p_clear from wt_list`p_clear within w_comp_check_list
end type

type p_copy from wt_list`p_copy within w_comp_check_list
end type

type dw_c from wt_list`dw_c within w_comp_check_list
string dataobject = "d_comp_check_c"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw | bs_cd', gaa.corp_gr, '%,전체,', 2, '')
end event

type btn_update from wt_list`btn_update within w_comp_check_list
end type

type st_count from wt_list`st_count within w_comp_check_list
end type

type dw_list from wt_list`dw_list within w_comp_check_list
string dataobject = "d_comp_check"
string setlist4fontpointcolor = "inp_gb=I=e;use_yn=N=c"
end type

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (dw_List, 'bs_cd'        , gaa.CORP_GR, '', 1, '')
F_DDDWCTL (dw_List, 'comp_ck'      , gaa.CORP_GR, '', 1, '')
F_DDDWCTL (dw_List, 'job_sb_cd'    , gaa.CORP_GR, '', 1, '')
F_DDDWCTL (dw_List, 'conf_sb_cd'   , gaa.CORP_GR, '', 1, '')
F_DDDWCTL (dw_List, 'sb_cd | sb_cd', gaa.CORP_GR, '', 1, '')
end event

event dw_list::rowfocuschanged_if;call super::rowfocuschanged_if;// 순번 
//SELECT	NVL(MAX (SEQ),0)
//  INTO 	:il_seq
//  FROM	COMP_CHECK;
  
RETURN	0
end event

event dw_list::ue_insertstart;call super::ue_insertstart;il_seq ++

uf_setcolumn ('bs_cd', string(dw_list.object.bs_cd [iRow]))
uf_setcolumn ('sb_cd', string(gnv_vari.is_user_id))
uf_setcolumn ('ymd'  , string(idt_workdate))
uf_setcolumn ('seq'  , string (il_seq))

POST  SetColumn ('bs_cd')

RETURN 0
end event

