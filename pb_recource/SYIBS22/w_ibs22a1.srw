forward
global type w_ibs22a1 from wt_list
end type
end forward

global type w_ibs22a1 from wt_list
end type
global w_ibs22a1 w_ibs22a1

event wue_lastopen;call super::wue_lastopen;STRING   ls_ym

SELECT  NVL(max(start_ym),to_char(:idt_workdate,'yyyymm'))
  INTO  :ls_ym
FROM    self_check_book b1
WHERE   corp_gr = :gaa.corp_gr
  AND   ho = '1';

ls_ym = SQLCA.getitemstring (1)

dw_c.object.ym [1] = ls_ym
end event

event wue_retrieve;call super::wue_retrieve;dw_List.retrieve (gaa.corp_gr, '1', dw_c.object.ym [1])
end event

on w_ibs22a1.create
int iCurrent
call super::create
end on

on w_ibs22a1.destroy
call super::destroy
end on

type lb_dirlist from wt_list`lb_dirlist within w_ibs22a1
end type

type ln_templeft from wt_list`ln_templeft within w_ibs22a1
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs22a1
end type

type ln_temptop from wt_list`ln_temptop within w_ibs22a1
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs22a1
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs22a1
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs22a1
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs22a1
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs22a1
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs22a1
end type

type ln_tempright from wt_list`ln_tempright within w_ibs22a1
end type

type uo_navi from wt_list`uo_navi within w_ibs22a1
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs22a1
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs22a1
end type

type p_close from wt_list`p_close within w_ibs22a1
end type

type p_excel from wt_list`p_excel within w_ibs22a1
end type

type p_print from wt_list`p_print within w_ibs22a1
end type

type p_delete from wt_list`p_delete within w_ibs22a1
end type

type p_update from wt_list`p_update within w_ibs22a1
end type

type p_input from wt_list`p_input within w_ibs22a1
end type

type p_retrieve from wt_list`p_retrieve within w_ibs22a1
end type

type p_clear from wt_list`p_clear within w_ibs22a1
end type

type p_copy from wt_list`p_copy within w_ibs22a1
end type

type dw_c from wt_list`dw_c within w_ibs22a1
string title = "진단내용기준월"
string dataobject = "dc_dddw_ym"
end type

type btn_update from wt_list`btn_update within w_ibs22a1
end type

type st_count from wt_list`st_count within w_ibs22a1
end type

type dw_list from wt_list`dw_list within w_ibs22a1
integer height = 2356
string dataobject = "d_ibs22a"
boolean eb_null_line = false
string is_resize_column = "check_naye"
end type

event dw_list::ue_insertstart;call super::ue_insertstart;uf_SetColumn ('ho', '1')

IF iRow=0   Then
   uf_SetColumn ('ho_seq', '1010')
Else
   uf_SetColumn ('ho_seq', f_n0 (dec (Object.ho_seq [iRow]) + 1,4,0))
   uf_SetColumn ('hangmok', Object.hangmok [iRow])
End IF
uf_SetColumn ('start_ym', dw_c.object.ym [1])
uf_setcolumn ('jugi','12')

POST SetColumn ('hangmok')

RETURN 0
end event

event dw_list::retrieveend;call super::retrieveend;IF rowcount =0  Then
   STRING   ls_ym, ls_mod

   ls_mod = dw_c.object.ym [1]

   SELECT  max (start_ym)
     INTO  :ls_ym
   FROM    self_checK_book b1
   WHERE   corp_gr = :gaa.corp_gr
	  AND   ho = '1';

	ls_ym = SQLCA.getitemstring (1)

   IF f_messageBox ('I002','최근 점검내용(' + ls_ym + ')을 복사합니다.')=2 THEN RETURN

   INSERT INTO  self_check_book
    select :gaa.corp_gr
	      , :ls_mod        /* _1: */
         , '1'            /* _2: */
         , ho_seq         /* _3: */
         , hangmok        /* _4: */
         , check_naye     /* _5: */
         , ho_next        /* _6: */
         , jugi           /* _7: */
         , hangmok_rd     /* _8: */
      from self_check_book t1
    where  start_ym = :ls_ym
      and  ho       = '1';

   commitJ()

   p_retrieve.POST EVENT clicked ()
End IF
end event

