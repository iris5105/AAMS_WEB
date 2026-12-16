forward
global type w_ibs20c from wt_listshare
end type
type ole_rd from u_rd within w_ibs20c
end type
end forward

global type w_ibs20c from wt_listshare
boolean eb_direct_retrieve = true
integer ii_dddw_width = 450
ole_rd ole_rd
end type
global w_ibs20c w_ibs20c

type variables
STRING   is_title

INT   ii_Row

end variables

on w_ibs20c.create
int iCurrent
call super::create
this.ole_rd=create ole_rd
iCurrent=UpperBound(this.Control)
this.Control[iCurrent+1]=this.ole_rd
end on

on w_ibs20c.destroy
call super::destroy
destroy(this.ole_rd)
end on

event wue_lastopen;call super::wue_lastopen;dw_c.object.ymd [1] = idt_workdate      //f_sysdate ('')
dw_c.object.dddw [1] = gnv_vari.is_user_id

IF PosA ('221,admin',gnv_vari.is_user_id)=0 THEN   f_setprotect (dw_c, NOT false, {'dddw'})
end event

event wue_retrieve;call super::wue_retrieve;IF gaa.manager   Then
   dw_List.retrieve (gaa.corp_gr, '%')
Else
   dw_List.retrieve (gaa.corp_gr, dw_c.object.dddw [1] )
End IF
end event

type lb_dirlist from wt_listshare`lb_dirlist within w_ibs20c
end type

type ln_templeft from wt_listshare`ln_templeft within w_ibs20c
end type

type ln_tempbuttom from wt_listshare`ln_tempbuttom within w_ibs20c
end type

type ln_temptop from wt_listshare`ln_temptop within w_ibs20c
end type

type ln_tempbutton from wt_listshare`ln_tempbutton within w_ibs20c
end type

type ln_tempstart from wt_listshare`ln_tempstart within w_ibs20c
end type

type ln_cond1_yline from wt_listshare`ln_cond1_yline within w_ibs20c
end type

type ln_dw1_yline from wt_listshare`ln_dw1_yline within w_ibs20c
end type

type ln_cond2_yline from wt_listshare`ln_cond2_yline within w_ibs20c
end type

type ln_dw2_yline from wt_listshare`ln_dw2_yline within w_ibs20c
end type

type ln_tempright from wt_listshare`ln_tempright within w_ibs20c
end type

type uo_navi from wt_listshare`uo_navi within w_ibs20c
end type

type ln_temptop_shadow from wt_listshare`ln_temptop_shadow within w_ibs20c
end type

type st_windelaytime from wt_listshare`st_windelaytime within w_ibs20c
end type

type p_close from wt_listshare`p_close within w_ibs20c
end type

type p_excel from wt_listshare`p_excel within w_ibs20c
end type

type p_print from wt_listshare`p_print within w_ibs20c
end type

type p_delete from wt_listshare`p_delete within w_ibs20c
end type

type p_update from wt_listshare`p_update within w_ibs20c
end type

type p_input from wt_listshare`p_input within w_ibs20c
end type

type p_retrieve from wt_listshare`p_retrieve within w_ibs20c
end type

type p_clear from wt_listshare`p_clear within w_ibs20c
end type

type p_copy from wt_listshare`p_copy within w_ibs20c
end type

type dw_c from wt_listshare`dw_c within w_ibs20c
string title = "등록일자@등록사원"
string dataobject = "dc_ymd_dddw"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw | sb_cd', gaa.corp_gr, '', 9, "(out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )
end event

type btn_update from wt_listshare`btn_update within w_ibs20c
end type

type st_count from wt_listshare`st_count within w_ibs20c
end type

type dw_list from wt_listshare`dw_list within w_ibs20c
integer height = 2356
string dataobject = "d_ibs20c1"
boolean eb_range_delcopy = false
boolean eb_always_1_insert = true
end type

event dw_list::constructor;call super::constructor;eb_copy_false = NOT gaa.admin
eb_delete_false = NOT gaa.admin
end event

event dw_list::ue_setcodesearch;call super::ue_setcodesearch;CHOOSE CASE GetColumnName ()
   CASE 'sb_cd'
      rs_where = "out_ymd is null"
END CHOOSE
RETURN 1
end event

event dw_list::rowfocuschanged_if;call super::rowfocuschanged_if;ii_Row = currentrow
RETURN 0
end event

event dw_list::ue_insertstart;call super::ue_insertstart;DateTime ldt
INT   li_last

ldt = f_sysdate ('')

SELECT  MAX(seq)
  INTO  :li_last
FROM    recode_info t1
WHERE   seq is not null;

li_last = SQLCA.getitemnumber (1)

li_last = li_last + 1

uf_setColumn ('ymd', string (ldt))
uf_setColumn ('sb_cd', dw_c.object.dddw [1])
uf_setColumn ('xx_sb_cd', dw_c.describe ("Evaluate('LookupDisplay(dddw)',1)"))
uf_setColumn ('seq', string (li_last))

POST SetColumn ('ask_agency')

RETURN 0

end event

event dw_list::ue_protect;call super::ue_protect;// 수정권한 (등록 당일은 수정가능)
IF PosA ('admin,221,256',gnv_vari.is_user_id)>0 OR Object.ymd [row]=idt_workdate OR ib_manageData And (gaa.manager OR f_null (Object.give_ymd [row]))  Then
   uf_protect (row, ia_protect [1])
   dw_master.uf_protect (row, dw_master.ia_protect [1])
Else
   uf_protect (row, ia_protect [2])
   dw_master.uf_protect (row, dw_master.ia_protect [2])
End IF
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (dw_List, 'ask_agency', gaa.corp_gr, '', 1, "")
F_DDDWCTL  (dw_Master, 'ask_agency', gaa.corp_gr, '', 1, "")
end event

type dw_master from wt_listshare`dw_master within w_ibs20c
integer x = 1673
integer y = 1448
integer width = 3648
integer height = 1124
string dataobject = "d_ibs20c2"
end type

event dw_master::constructor;call super::constructor;eb_copy_false = NOT gaa.admin
eb_delete_false = NOT gaa.admin
end event

event dw_master::ue_setcodesearch;call super::ue_setcodesearch;CHOOSE CASE GetColumnName ()
   CASE 'sb_cd'
      rs_where = "out_ymd is null"
END CHOOSE
RETURN 1

end event

event dw_master::ue_protect;call super::ue_protect;// 수정권한 (등록 당일은 수정가능)
IF PosA ('admin,221,256',gnv_vari.is_user_id)>0 OR Object.ymd [row]=idt_workdate OR ib_manageData And (gaa.manager OR f_null (Object.give_ymd [row]))  Then
   uf_protect (row, ia_protect [1])
   dw_list.uf_protect (row, dw_list.ia_protect [1])
Else
   uf_protect (row, ia_protect [2])
   dw_list.uf_protect (row, dw_list.ia_protect [1])
End IF
end event

event dw_master::itemchanged_next;call super::itemchanged_next;CHOOSE CASE name
   CASE 'ymd'
      IF NOT gaa.manager And Object.ymd [row]<dw_c.object.ymd [1]  Then
         uf_itemerr (row, 'ymd', '등록일 이전은 입력할 수 없습니다.')
      End IF
END CHOOSE
end event

type ole_rd from u_rd within w_ibs20c
boolean visible = false
integer x = 4841
integer y = 268
integer taborder = 30
boolean bringtotop = true
boolean enabled = false
string binarykey = "w_ibs20c.win"
end type

event constructor;//
end event

event fileopenfinished;call super::fileopenfinished;is_title = dw_Master.object.xx_sb_cd [ii_Row] + ' ' + dw_List.describe ("Evaluate('LookupDisplay(recv_ymd)'," + string (ii_Row) + ")") + ' 편익수령'
IF f_messageBox ('MAKE', is_title)=2 THEN RETURN

FileDelete ('c:\up\__benefits.pdf')
Object.SaveAsPDFFile ('c:\up\__benefits.pdf')
end event

