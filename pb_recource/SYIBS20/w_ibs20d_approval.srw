forward
global type w_ibs20d_approval from wt_list
end type
end forward

global type w_ibs20d_approval from wt_list
boolean eb_direct_retrieve = true
integer ii_dddw_width = 450
end type
global w_ibs20d_approval w_ibs20d_approval

type variables
Double   ll_gi, dang_gi

DateTime ldt_gicho_ymd, ldt_gimal_ymd, ldt_jun_gicho_ymd, ldt_jun_gimal_ymd
DateTime idt_gijun

LONG  il_seq

STR_Parameter  sp

end variables

on w_ibs20d_approval.create
int iCurrent
call super::create
end on

on w_ibs20d_approval.destroy
call super::destroy
end on

event wue_lastopen;call super::wue_lastopen;dw_c.object.fymd [1] = f_sysdate ('yyyy')
dw_c.object.tymd [1] = idt_workdate
end event

event wue_retrieve;call super::wue_retrieve;dw_List.retrieve (gaa.corp_gr, dw_c.object.fymd [1], dw_c.object.tymd [1])
end event

type lb_dirlist from wt_list`lb_dirlist within w_ibs20d_approval
end type

type ln_templeft from wt_list`ln_templeft within w_ibs20d_approval
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs20d_approval
end type

type ln_temptop from wt_list`ln_temptop within w_ibs20d_approval
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs20d_approval
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs20d_approval
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs20d_approval
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs20d_approval
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs20d_approval
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs20d_approval
end type

type ln_tempright from wt_list`ln_tempright within w_ibs20d_approval
end type

type uo_navi from wt_list`uo_navi within w_ibs20d_approval
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs20d_approval
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs20d_approval
end type

type p_close from wt_list`p_close within w_ibs20d_approval
end type

type p_excel from wt_list`p_excel within w_ibs20d_approval
end type

type p_print from wt_list`p_print within w_ibs20d_approval
end type

type p_delete from wt_list`p_delete within w_ibs20d_approval
end type

type p_update from wt_list`p_update within w_ibs20d_approval
end type

type p_input from wt_list`p_input within w_ibs20d_approval
end type

type p_retrieve from wt_list`p_retrieve within w_ibs20d_approval
end type

type p_clear from wt_list`p_clear within w_ibs20d_approval
end type

type p_copy from wt_list`p_copy within w_ibs20d_approval
end type

type dw_c from wt_list`dw_c within w_ibs20d_approval
string tag = "※ 수익자 정보제공 요청시 준법감시인 사전승인 [1개월 이내 경우 수익자명란 필수 기재]"
string title = "승인구간"
string dataobject = "dc_ftymd"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw | sb_cd', gaa.corp_gr, '', 9, "(out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )
end event

type btn_update from wt_list`btn_update within w_ibs20d_approval
end type

type st_count from wt_list`st_count within w_ibs20d_approval
end type

type dw_list from wt_list`dw_list within w_ibs20d_approval
string tag = "No Delete"
integer height = 2356
string dataobject = "d_ibs20d_approval"
boolean eb_range_delcopy = false
boolean eb_always_1_insert = true
boolean eb_new_false = true
boolean eb_copy_false = true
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

event dw_list::ue_protect;call super::ue_protect;//IF f_null (Object.conf_ymd [row]) THEN uf_protect (row, dw_List.ia_protect [1]) &
//Else                                   uf_protect (row, dw_List.ia_protect [2])
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (THIS, 'ad_cd', gaa.corp_gr, '', 1, "")
F_DDDWCTL  (THIS, 'ad_gb', gaa.corp_gr, '', 1, "")
F_DDDWCTL  (THIS, 'ad_ja', gaa.corp_gr, '', 1, "")
F_DDDWCTL  (THIS, 'ad_media', gaa.corp_gr, '', 1, "")
F_DDDWCTL  (THIS, 'format', gaa.corp_gr, '', 1, "")
F_DDDWCTL  (THIS, 'gubun', gaa.corp_gr, '', 2, "")      // 기간구분

end event

