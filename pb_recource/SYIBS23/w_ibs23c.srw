forward
global type w_ibs23c from wt_list
end type
type cb_2 from pf_u_commandbutton within w_ibs23c
end type
end forward

global type w_ibs23c from wt_list
boolean eb_direct_retrieve = true
cb_2 cb_2
end type
global w_ibs23c w_ibs23c

on w_ibs23c.create
int iCurrent
call super::create
this.cb_2=create cb_2
iCurrent=UpperBound(this.Control)
this.Control[iCurrent+1]=this.cb_2
end on

on w_ibs23c.destroy
call super::destroy
destroy(this.cb_2)
end on

event wue_retrieve;call super::wue_retrieve;dw_list.retrieve (gaa.corp_gr, dw_c.object.ym [1], '3')
end event

event wue_lastopen;call super::wue_lastopen;STRING   ls_ym

SELECT  NVL(max(check_ym),to_char(add_months (:idt_workdate,-1),'yyyymm'))
  INTO  :ls_ym
FROM    ic_check;

ls_ym = SQLCA.getitemstring (1)

dw_c.object.ym [1] = ls_ym
end event

type lb_dirlist from wt_list`lb_dirlist within w_ibs23c
end type

type ln_templeft from wt_list`ln_templeft within w_ibs23c
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs23c
end type

type ln_temptop from wt_list`ln_temptop within w_ibs23c
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs23c
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs23c
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs23c
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs23c
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs23c
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs23c
end type

type ln_tempright from wt_list`ln_tempright within w_ibs23c
end type

type uo_navi from wt_list`uo_navi within w_ibs23c
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs23c
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs23c
end type

type p_close from wt_list`p_close within w_ibs23c
end type

type p_excel from wt_list`p_excel within w_ibs23c
end type

type p_print from wt_list`p_print within w_ibs23c
end type

type p_delete from wt_list`p_delete within w_ibs23c
end type

type p_update from wt_list`p_update within w_ibs23c
end type

type p_input from wt_list`p_input within w_ibs23c
end type

type p_retrieve from wt_list`p_retrieve within w_ibs23c
end type

type p_clear from wt_list`p_clear within w_ibs23c
end type

type p_copy from wt_list`p_copy within w_ibs23c
end type

type dw_c from wt_list`dw_c within w_ibs23c
string title = "점검대상월"
string dataobject = "dc_dddw_ym"
end type

type btn_update from wt_list`btn_update within w_ibs23c
end type

type st_count from wt_list`st_count within w_ibs23c
end type

type dw_list from wt_list`dw_list within w_ibs23c
integer height = 2356
string dataobject = "d_ibs23c"
boolean eb_new_false = true
boolean eb_copy_false = true
boolean eb_delete_false = true
boolean eb_null_line = false
end type

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (THIS, 'xx_sb_cd', gaa.corp_gr, '', 1, '')
f_dddwctl (THIS, 'xx_conf_sb_cd', gaa.corp_gr, '', 1, '')
end event

event dw_list::ue_deleterow;call super::ue_deleterow;STRING   ls_sb_cd, ls_check_ym

ls_sb_cd    = Object.xx_sb_cd [row]
ls_check_ym = Object.check_ym [row]

// 삭제버튼 클릭시 SELF_CHECK_BOOK 점검리스트(32개)도 삭제  2020.06.19  HAN
DELETE   ic_check
 WHERE   sb_cd    = :ls_sb_cd
   AND   check_ym = :ls_check_ym
   AND   gr_seq   != '9999';
end event

type cb_2 from pf_u_commandbutton within w_ibs23c
integer x = 1637
integer y = 192
integer width = 695
integer taborder = 50
boolean bringtotop = true
integer weight = 400
fontcharset fontcharset = hangeul!
string text = "내부통제 자가진단 생성"
end type

event clicked;call super::clicked;STRING	ls_start_ym, ls_bungi_ym, ls_ym, ls_gr_seq, ls_gr, ls_book, ls_dept_cd, ls_dept_nm
STRING	ls_sqlsyntax1, ls_sqlsyntax2

LONG	lR1, lj1, lR2, lj2

aDS_jTier	lds_jtier1, lds_jtier2

dw_c.accepttext()

ls_ym = dw_c.object.ym [1]
ls_bungi_ym = MID (ls_ym, 1, 4) + STRING ((LONG ((LONG (MID (ls_ym,5,2)) - 1) / 3) + 1) * 3, '00')

IF f_messageBox ('P001', ls_ym+'월(분기)별 내부통제보고서 점검자료를 생성합니다.~r~n~r~n기존 점검자료가 있는 부서는 생성되지 않습니다.')=2 THEN RETURN

ls_sqlsyntax1 = "   SELECT  dept_cd " &
              + "         , dept_knm " &
              + "   FROM    prt0bs " &
              + "   WHERE   '" + ls_ym + "'  between fr_dt and to_dt " &
              + "     AND   use_gb = 'Y' "

lR1 = SQLCA.sql2ds (parent.classname(), ls_sqlsyntax1, lds_jtier1, 'rs')

FOR  lj1 = 1  TO  lR1
   ls_dept_cd = lds_jtier1.getitemstring (lj1, 1)
   ls_dept_nm = lds_jtier1.getitemstring (lj1, 2)

	ls_sqlsyntax2 = "      SELECT  start_ym " &
					  + "            , gr " &
					  + "            , gr_seq " &
					  + "      FROM    ic_book " &
					  + "      WHERE   start_ym <= '" + ls_ym + "'  " &
					  + "        AND   ((jugi='2' And '" + ls_ym + "' ='" + ls_bungi_ym + "' ) or jugi='1') " &
					  + "        AND   INSTR (check_role, '" + ls_dept_cd + "' , 1)>0 " &
					  + "        AND   (gr != '99' AND gr_seq != '9999') "

   lR2 = SQLCA.sql2ds (parent.classname(), ls_sqlsyntax2, lds_jtier2, 'rs')

	FOR  lj2 = 1  TO  lR2
		ls_start_ym = lds_jtier2.getitemstring (lj2, 1)
		ls_gr       = lds_jtier2.getitemstring (lj2, 2)
		ls_gr_seq   = lds_jtier2.getitemstring (lj2, 3)

      INSERT INTO ic_check (
                  bs_cd
                , check_ym
                , start_ym
                , gr
                , gr_seq
                , bs_nm)
      VALUES ( :ls_dept_cd
             , :ls_ym
             , :ls_start_ym
             , :ls_gr
             , :ls_gr_seq
             , :ls_dept_nm);
	NEXT
NEXT

SELECT  'exit'
  INTO  :ls_book
FROM    ic_book t1
WHERE   start_ym = :ls_ym
  AND   gr       = '99'
  AND   gr_seq   = '9999';

ls_book = SQLCA.getitemstring (1)

IF SQLCA.sqlcode()<>0  Then
   INSERT INTO ic_book (
               start_ym
             , gr
             , gr_seq
             , ic_naye
             )
   VALUES ( :ls_ym
          , '99'
          , '9999'
          , '내부통제 보고서'
          );
End IF

commitJ()

p_retrieve.POST EVENT clicked ()
end event

