forward
global type w_ibs20b from wt_vertshare
end type
end forward

global type w_ibs20b from wt_vertshare
integer ii_dddw_width = 760
integer ii_dddw_width2 = 450
string is_init_value = "1"
end type
global w_ibs20b w_ibs20b

type variables
LONG  il_seq

STRING   is_title
end variables

on w_ibs20b.create
int iCurrent
call super::create
end on

on w_ibs20b.destroy
call super::destroy
end on

event wue_retrieve;call super::wue_retrieve;STRING   ls_bs_cd

DateTime ldt_fr, ldt_to

ldt_fr = dw_c.object.fymd [1]
ldt_to = dw_c.object.tymd [1]

SELECT  NVL(max(seq),0)
  INTO  :il_seq
FROM    comp2ma t1
WHERE   t1.corp_gr = :gaa.corp_gr
and t1.ymd = ( select MAX(ymd)
                  from comp2ma ta
                 where ta.corp_gr = :gaa.corp_gr
					  and ta.ymd Between  :ldt_fr And :ldt_to );

il_seq = SQLCA.getitemnumber (1)

// 마케팅본부확인(부서코드:MK100)
SELECT  bs_cd
  INTO  :ls_bs_cd
FROM    prm0sa t1
WHERE   corp_gr = :gaa.corp_gr
  AND   sb_cd   = :gnv_vari.is_user_id;

ls_bs_cd = SQLCA.getitemstring (1)

// dw_List, dw_Master 조건에 따라서 DW 열기
// dddw[1] '1,별지 제1호 (30만원초과),,2,별지 제2호 (30만원이하)'
ia_value [1] = dw_c.object.dddw [1]
IF ls_bs_cd='MK100' THEN
	dw_list.uf_dataobject ('d_ibs20b_mk'+dw_c.object.dddw[1], FALSE, dw_master, 'd_ibs20b_d'+dw_c.object.dddw[1])
   dw_List.retrieve (gaa.corp_gr, ldt_fr, ldt_to, dw_c.object.dddw [1], 'MK100')
Else
	dw_list.uf_dataobject ('d_ibs20b_'+dw_c.object.dddw[1], FALSE, dw_master, 'd_ibs20b_d'+dw_c.object.dddw[1])
   dw_List.retrieve (gaa.corp_gr, ldt_fr, ldt_to, dw_c.object.dddw [1], dw_c.object.dddw2 [1])
End IF
end event

event wue_lastopen;call super::wue_lastopen;dw_c.object.fymd [1] = f_sysdate ('yyyy')
dw_c.object.tymd [1] = idt_workdate
dw_c.object.dddw [1] = ia_value [1]             //서식구분 (S제공, R수령)
dw_c.object.dddw2 [1] = gnv_vari.is_user_id

IF PosA ('221,256,admin',gnv_vari.is_user_id)=0 THEN
   f_setprotect (dw_c, NOT false, {'dddw2'})
END IF

end event

type lb_dirlist from wt_vertshare`lb_dirlist within w_ibs20b
end type

type ln_templeft from wt_vertshare`ln_templeft within w_ibs20b
end type

type ln_tempbuttom from wt_vertshare`ln_tempbuttom within w_ibs20b
end type

type ln_temptop from wt_vertshare`ln_temptop within w_ibs20b
end type

type ln_tempbutton from wt_vertshare`ln_tempbutton within w_ibs20b
end type

type ln_tempstart from wt_vertshare`ln_tempstart within w_ibs20b
end type

type ln_cond1_yline from wt_vertshare`ln_cond1_yline within w_ibs20b
end type

type ln_dw1_yline from wt_vertshare`ln_dw1_yline within w_ibs20b
end type

type ln_cond2_yline from wt_vertshare`ln_cond2_yline within w_ibs20b
end type

type ln_dw2_yline from wt_vertshare`ln_dw2_yline within w_ibs20b
end type

type ln_tempright from wt_vertshare`ln_tempright within w_ibs20b
integer endy = 2984
end type

type uo_navi from wt_vertshare`uo_navi within w_ibs20b
end type

type ln_temptop_shadow from wt_vertshare`ln_temptop_shadow within w_ibs20b
end type

type st_windelaytime from wt_vertshare`st_windelaytime within w_ibs20b
end type

type p_close from wt_vertshare`p_close within w_ibs20b
end type

type p_excel from wt_vertshare`p_excel within w_ibs20b
end type

type p_print from wt_vertshare`p_print within w_ibs20b
end type

type p_delete from wt_vertshare`p_delete within w_ibs20b
end type

type p_update from wt_vertshare`p_update within w_ibs20b
end type

type p_input from wt_vertshare`p_input within w_ibs20b
end type

type p_retrieve from wt_vertshare`p_retrieve within w_ibs20b
end type

type p_clear from wt_vertshare`p_clear within w_ibs20b
end type

type p_copy from wt_vertshare`p_copy within w_ibs20b
end type

type dw_c from wt_vertshare`dw_c within w_ibs20b
string title = "신청구간@서식구분@신청사원"
string dataobject = "dc_ftymd_dddw2"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (THIS, 'dddw | dual', gaa.corp_gr, '1,별지 제1호 (30만원초과),,2,별지 제2호 (30만원이하),', 1, '')
F_DDDWCTL  (THIS, 'dddw2 | sb_cd', gaa.corp_gr, '%,전체,', 9, "out_ymd is null")
end event

type btn_update from wt_vertshare`btn_update within w_ibs20b
end type

type st_count from wt_vertshare`st_count within w_ibs20b
end type

type dw_list from wt_vertshare`dw_list within w_ibs20b
integer height = 2356
string dataobject = "d_ibs20b_1"
boolean eb_range_delcopy = false
boolean eb_always_1_insert = true
boolean eb_copy_false = true
string is_resize_column = "bigo"
end type

event dw_list::ue_insertstart;call super::ue_insertstart;LONG  lRow

lRow = GetRow ()

il_seq ++ ; uf_SetColumn ('seq', string (il_seq))

uf_SetColumn ('tr_form', dw_c.object.dddw [1])
uf_setColumn ('tr_gu', 'S')
uf_setColumn ('ymd', string(idt_workdate))
uf_setColumn ('sb_cd', dw_c.object.dddw2 [1])

dw_master.POST SetColumn ('saupja')

RETURN 0
end event

event dw_list::ue_protect;call super::ue_protect;IF ib_manageData And (gaa.manager OR f_null (Object.conf_ymd [row]))  Then
   uf_protect (row, ia_protect [1], TRUE, FALSE, TRUE)
Else
   uf_protect (row, ia_protect [2], TRUE, FALSE, FALSE)
End IF
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;uf_dddwctl  (this, 'sb_cd', dw_master, 'sb_cd', gaa.corp_gr, '', 1, '')
uf_dddwctl  (this, 'conf_sb_cd', dw_master, 'conf_sb_cd', gaa.corp_gr, '', 1, '')
end event

event dw_list::itemchanged_next;call super::itemchanged_next;CHOOSE CASE name
   CASE 'ymd'
      IF NOT gaa.manager And Object.ymd [row]<dw_c.object.ymd [1]  Then
         uf_itemerr (row, 'ymd', '신청일 이전은 입력할 수 없습니다.')
      End IF
END CHOOSE
end event

type dw_master from wt_vertshare`dw_master within w_ibs20b
integer height = 2356
string title = "재산상 이익 제공(수령) 승인 신청서"
string dataobject = "d_ibs20b_d1"
end type

event dw_master::ue_setcodesearch;call super::ue_setcodesearch;CHOOSE CASE GetColumnName ()
   CASE 'sb_cd'
      rs_where = "out_ymd is null"
END CHOOSE
RETURN 1
end event

event dw_master::itemchanged_next;call super::itemchanged_next;CHOOSE CASE name
   CASE 'ymd'
      IF NOT gaa.manager And Object.ymd [row]<dw_c.object.ymd [1]  Then
         uf_itemerr (row, 'ymd', '신청일 이전은 입력할 수 없습니다.')
      End IF
END CHOOSE
end event

type st_move from wt_vertshare`st_move within w_ibs20b
integer height = 2356
end type

