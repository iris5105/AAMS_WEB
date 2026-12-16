forward
global type w_ibs20b_comp from wt_list
end type
end forward

global type w_ibs20b_comp from wt_list
boolean eb_direct_retrieve = true
integer ii_dddw_width = 900
integer ii_dddw_width2 = 500
string is_init_value = "1"
end type
global w_ibs20b_comp w_ibs20b_comp

type variables
Double   ll_gi, dang_gi

DateTime ldt_gicho_ymd, ldt_gimal_ymd, ldt_jun_gicho_ymd, ldt_jun_gimal_ymd
DateTime idt_gijun

LONG  il_seq

STR_Parameter  sp

end variables

on w_ibs20b_comp.create
int iCurrent
call super::create
end on

on w_ibs20b_comp.destroy
call super::destroy
end on

event wue_lastopen;call super::wue_lastopen;dw_c.object.fymd [1] = f_sysdate ('yyyy')
dw_c.object.tymd [1] = idt_workdate
dw_c.object.dddw [1] = ia_value [1]
dw_c.object.dddw2 [1] = '%'                  // 컴플라이언스 점검용

end event

event wue_retrieve;call super::wue_retrieve;STRING   ls_bs_cd

DateTime ldt_fr, ldt_to

ldt_fr = dw_c.object.fymd [1]
ldt_to = dw_c.object.tymd [1]

// dw_List, dw_Master 조건에 따라서 DW 열기
ia_value [1] = dw_c.object.dddw [1]
dw_list.uf_DataObject ('d_ibs20b_'+dw_c.object.dddw[1]+'_comp', FALSE)
dw_List.retrieve (gaa.corp_gr, ldt_fr, ldt_to, dw_c.object.dddw [1], '%')

end event

type lb_dirlist from wt_list`lb_dirlist within w_ibs20b_comp
end type

type ln_templeft from wt_list`ln_templeft within w_ibs20b_comp
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs20b_comp
end type

type ln_temptop from wt_list`ln_temptop within w_ibs20b_comp
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs20b_comp
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs20b_comp
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs20b_comp
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs20b_comp
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs20b_comp
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs20b_comp
end type

type ln_tempright from wt_list`ln_tempright within w_ibs20b_comp
end type

type uo_navi from wt_list`uo_navi within w_ibs20b_comp
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs20b_comp
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs20b_comp
end type

type p_close from wt_list`p_close within w_ibs20b_comp
end type

type p_excel from wt_list`p_excel within w_ibs20b_comp
end type

type p_print from wt_list`p_print within w_ibs20b_comp
end type

type p_delete from wt_list`p_delete within w_ibs20b_comp
end type

type p_update from wt_list`p_update within w_ibs20b_comp
end type

type p_input from wt_list`p_input within w_ibs20b_comp
end type

type p_retrieve from wt_list`p_retrieve within w_ibs20b_comp
end type

type p_clear from wt_list`p_clear within w_ibs20b_comp
end type

type p_copy from wt_list`p_copy within w_ibs20b_comp
end type

type dw_c from wt_list`dw_c within w_ibs20b_comp
string tag = "※ 컴플라이언스 조회 점검용"
string title = "신청구간@서식구분@신청사원"
string dataobject = "dc_ftymd_dddw2"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (THIS, 'dddw | dual', gaa.corp_gr, '1,별지 제1호 (30만원초과),,2,별지 제2호 (30만원이하),', 1, '')
F_DDDWCTL  (THIS, 'dddw2 | sb_cd', gaa.corp_gr, '%,전체,', 9, "out_ymd is null")
end event

type btn_update from wt_list`btn_update within w_ibs20b_comp
end type

type st_count from wt_list`st_count within w_ibs20b_comp
end type

type dw_list from wt_list`dw_list within w_ibs20b_comp
string tag = "No Delete"
integer height = 2356
string dataobject = "d_ibs20b_1_comp"
boolean setedittoken = false
boolean eb_range_delcopy = false
boolean eb_always_1_insert = true
end type

event dw_list::ue_protect;call super::ue_protect;IF f_null (Object.conf_ymd [row]) THEN uf_protect (row, dw_List.ia_protect [1], TRUE, TRUE, TRUE) &
Else                                   uf_protect (row, dw_List.ia_protect [2], TRUE, FALSE, FALSE)
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (THIS, 'sb_cd', gaa.corp_gr, '', 1, "")
F_DDDWCTL  (THIS, 'conf_sb_cd', gaa.corp_gr, '', 1, "")

//uf_dddwctl  (this, 'sb_cd', dw_master, 'sb_cd', gaa.corp_gr, '', 1, '')
//uf_dddwctl  (this, 'conf_sb_cd', dw_master, 'conf_sb_cd', gaa.corp_gr, '', 1, '')
end event

event dw_list::ue_setcodesearch;call super::ue_setcodesearch;CHOOSE CASE GetColumnName ()
   CASE 'sb_cd'
      rs_where = "out_ymd is null"
END CHOOSE
RETURN 1
end event

