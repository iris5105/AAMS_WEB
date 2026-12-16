forward
global type w_ibs20d from wt_list
end type
end forward

global type w_ibs20d from wt_list
boolean eb_direct_retrieve = true
integer ii_dddw_width = 450
end type
global w_ibs20d w_ibs20d

type variables
Double   ll_gi, dang_gi

DateTime ldt_gicho_ymd, ldt_gimal_ymd, ldt_jun_gicho_ymd, ldt_jun_gimal_ymd
DateTime idt_gijun

LONG  il_seq

STR_Parameter  sp

end variables

on w_ibs20d.create
int iCurrent
call super::create
end on

on w_ibs20d.destroy
call super::destroy
end on

event wue_lastopen;call super::wue_lastopen;dw_c.object.fymd [1] = f_sysdate ('yyyy')
dw_c.object.tymd [1] = idt_workdate
dw_c.object.dddw [1] = gnv_vari.is_user_id

IF PosA ('221,admin',gnv_vari.is_user_id)=0 THEN   f_setprotect (dw_c, NOT FALSE, {'dddw'})
end event

event wue_retrieve;call super::wue_retrieve;dw_List.retrieve (gaa.corp_gr, dw_c.object.fymd [1], dw_c.object.tymd [1], dw_c.object.dddw [1])
end event

type lb_dirlist from wt_list`lb_dirlist within w_ibs20d
end type

type ln_templeft from wt_list`ln_templeft within w_ibs20d
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs20d
end type

type ln_temptop from wt_list`ln_temptop within w_ibs20d
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs20d
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs20d
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs20d
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs20d
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs20d
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs20d
end type

type ln_tempright from wt_list`ln_tempright within w_ibs20d
end type

type uo_navi from wt_list`uo_navi within w_ibs20d
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs20d
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs20d
end type

type p_close from wt_list`p_close within w_ibs20d
end type

type p_excel from wt_list`p_excel within w_ibs20d
end type

type p_print from wt_list`p_print within w_ibs20d
end type

type p_delete from wt_list`p_delete within w_ibs20d
end type

type p_update from wt_list`p_update within w_ibs20d
end type

type p_input from wt_list`p_input within w_ibs20d
end type

type p_retrieve from wt_list`p_retrieve within w_ibs20d
end type

type p_clear from wt_list`p_clear within w_ibs20d
end type

type p_copy from wt_list`p_copy within w_ibs20d
end type

type dw_c from wt_list`dw_c within w_ibs20d
string tag = "※ 수익자 정보제공 요청시 준법감시인 사전승인 [1개월 이내 경우 수익자명란 필수 기재]"
string title = "등록구간@등록사원"
string dataobject = "dc_ftymd_dddw"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw | sb_cd', gaa.corp_gr, '', 9, "(out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )
end event

type btn_update from wt_list`btn_update within w_ibs20d
end type

type st_count from wt_list`st_count within w_ibs20d
end type

type dw_list from wt_list`dw_list within w_ibs20d
string tag = "No Delete"
integer height = 2356
string dataobject = "d_ibs20d"
boolean eb_range_delcopy = false
boolean eb_always_1_insert = true
end type

event dw_list::ue_insertstart;call super::ue_insertstart;uf_SetColumn ('ymd', string (idt_workdate))
uf_setColumn ('sb_cd', dw_c.object.dddw [1])
uf_setColumn ('xx_sb_cd', dw_c.describe ("Evaluate('LookupDisplay(dddw)',1)"))

POST SetColumn ('tr_ymd')

RETURN 0
end event

event dw_list::ue_protect;call super::ue_protect;IF f_null (Object.conf_ymd [row]) THEN uf_protect (row, dw_List.ia_protect [1], TRUE, TRUE, TRUE) &
Else                                   uf_protect (row, dw_List.ia_protect [2], TRUE, FALSE, FALSE)
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (THIS, 'ad_cd', gaa.corp_gr, '', 1, "")
F_DDDWCTL  (THIS, 'ad_gb', gaa.corp_gr, '', 1, "")
F_DDDWCTL  (THIS, 'ad_ja', gaa.corp_gr, '', 1, "")
F_DDDWCTL  (THIS, 'ad_media', gaa.corp_gr, '', 1, "")
F_DDDWCTL  (THIS, 'format', gaa.corp_gr, '', 1, "")
F_DDDWCTL  (THIS, 'gubun', gaa.corp_gr, '', 2, "")      // 기간구분
end event

event dw_list::ue_setcodesearch;call super::ue_setcodesearch;CHOOSE CASE GetColumnName ()
   CASE 'sb_cd'
      rs_where = "out_ymd is null order by 3, 2"
END CHOOSE
RETURN 1
end event

event dw_list::itemchanged_next;call super::itemchanged_next;CHOOSE CASE name
   CASE 'tr_ymd'
      IF Object.tr_ymd [row]>Object.ymd [row] Then
         uf_itemerr (row, 'tr_ymd', '기준일자가 접수일자 이후는 입력할 수 없습니다.')
      End IF
   CASE 'send_ymd'
      IF Object.send_ymd [row]<Object.ymd [row] Then
         uf_itemerr (row, 'send_ymd', '발송일자가 접수일자 이전은 입력할 수 없습니다.')
      End IF
END CHOOSE
end event

