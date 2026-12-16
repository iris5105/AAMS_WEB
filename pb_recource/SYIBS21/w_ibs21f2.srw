forward
global type w_ibs21f2 from wt_list
end type
end forward

global type w_ibs21f2 from wt_list
integer ii_dddw_width = 450
end type
global w_ibs21f2 w_ibs21f2

type variables

end variables

on w_ibs21f2.create
int iCurrent
call super::create
end on

on w_ibs21f2.destroy
call super::destroy
end on

event wue_lastopen;call super::wue_lastopen;dw_c.object.fr_ym [1] = string (f_sysdate ('yyyy'), 'yyyymm')
dw_c.object.to_ym [1] = string (idt_workdate, 'yyyymm')
dw_c.object.dddw [1] = gnv_vari.is_user_id

// 311김범수, 334심주희 (준감대행)
IF PosA ('221,256,311,334,admin',gnv_vari.is_user_id)=0 THEN f_setprotect (dw_c, NOT FALSE, {'dddw'})
end event

event wue_retrieve;call super::wue_retrieve;dw_list.retrieve (gaa.corp_gr, dw_c.object.fr_ym [1], dw_c.object.to_ym [1], dw_c.object.dddw [1], idt_workdate)
end event

type lb_dirlist from wt_list`lb_dirlist within w_ibs21f2
end type

type ln_templeft from wt_list`ln_templeft within w_ibs21f2
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs21f2
end type

type ln_temptop from wt_list`ln_temptop within w_ibs21f2
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs21f2
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs21f2
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs21f2
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs21f2
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs21f2
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs21f2
end type

type ln_tempright from wt_list`ln_tempright within w_ibs21f2
end type

type uo_navi from wt_list`uo_navi within w_ibs21f2
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs21f2
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs21f2
end type

type p_close from wt_list`p_close within w_ibs21f2
end type

type p_excel from wt_list`p_excel within w_ibs21f2
end type

type p_print from wt_list`p_print within w_ibs21f2
end type

type p_delete from wt_list`p_delete within w_ibs21f2
end type

type p_update from wt_list`p_update within w_ibs21f2
end type

type p_input from wt_list`p_input within w_ibs21f2
end type

type p_retrieve from wt_list`p_retrieve within w_ibs21f2
end type

type p_clear from wt_list`p_clear within w_ibs21f2
end type

type p_copy from wt_list`p_copy within w_ibs21f2
end type

type dw_c from wt_list`dw_c within w_ibs21f2
string tag = "* 납입한도 준수여부를 확인하시기 바랍니다."
string title = "대상구간@등록사원"
string dataobject = "dc_ftmm_dddw2"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw', gaa.corp_gr, '%,전체,', 3, "(out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )
end event

type btn_update from wt_list`btn_update within w_ibs21f2
end type

type st_count from wt_list`st_count within w_ibs21f2
end type

type dw_list from wt_list`dw_list within w_ibs21f2
integer height = 2356
string title = "사전신청내역"
string dataobject = "d_ibs21f2"
boolean eb_always_1_insert = true
boolean eb_copy_false = true
string is_resize_column = "bigo"
end type

event dw_list::itemchanged;call super::itemchanged;IF AncestorReturnVALUE=1 THEN RETURN 1

CHOOSE CASE dwo.name
   CASE 'aek'
      Object.gyul_aek [row] = dec (data) - f_num (Object.tax [row])
   CASE 'tax'
      Object.gyul_aek [row] = f_num (Object.aek [row]) - dec (data)
END CHOOSE
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'meme_gb', gaa.corp_gr, '', 1, "sebu_cd in ('J3','K3','Z0')")
F_DDDWCTL (THIS, 'sangp_gb', gaa.corp_gr, '', 1, "substr(sebu_cd,2,1) >= 'C'")
F_DDDWCTL (THIS, 'tr_co_cd', gaa.corp_gr, '', 1, '')
end event

event dw_list::ue_setcodesearch;call super::ue_setcodesearch;CHOOSE CASE   GetColumnName()
   CASE 'jm_cd'
      rs_where = "type_gb = 'C'"
   CASE 'geajwa_no'
      // 계좌폐쇄일까지 거래등록이 가능해야 함     2020.07.30  준감요청
      IF f_null (Object.tr_ymd [row])  Then
         f_messageBox ('INFO','입출일자 등록 후 조회바랍니다.')
         RETURN 0
      ELSE
         rs_where = "t1.sb_cd='" + Object.sb_cd [row] + "' and NVL(t1.close_ymd,now ()) >='" + string (Object.tr_ymd [row],'yyyy.mm.dd') + "'"
      END IF
END CHOOSE
RETURN 1
end event

event dw_list::ue_insertstart;call super::ue_insertstart;uf_setColumn ('sb_cd', dw_c.object.dddw [1])
uf_setColumn ('sangp_gb', 'C')
uf_setColumn ('jm_cd', '10101')
uf_setColumn ('xx_jm_cd', '예금')
uf_SetColumn ('seq', '91')

RETURN 0
end event

event dw_list::ue_protect;call super::ue_protect;IF   Object.tr_ymd [row]>=idt_workdate OR GetItemStatus (row, 0, Primary!)=New! OR GetItemStatus (row, 0, Primary!)=NewModified! OR ib_managedata Then
   uf_protect (row, ia_protect [1])
Else
   uf_protect (row, ia_protect [2])
End IF
end event

event dw_list::itemchanged_next;call super::itemchanged_next;LONG ll, lseq = 0

CHOOSE CASE name
   CASE 'tr_ymd'  // 사전승인일 있는 경우 체크
      Object.gyul_ymd [row] = Object.tr_ymd [row]
      Object.sajun_ymd [row] = null_dt

      FOR  ll = 1  TO  rowcount ()
         IF Object.tr_ymd [ll]=Object.tr_ymd [row] And ll<>row THEN lseq = MAX (lseq,Object.seq [ll])
      NEXT
      Object.seq [row] = lseq + 1
END CHOOSE
end event

