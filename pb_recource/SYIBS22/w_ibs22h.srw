forward
global type w_ibs22h from wt_list
end type
type cb_2 from pf_u_commandbutton within w_ibs22h
end type
end forward

global type w_ibs22h from wt_list
cb_2 cb_2
end type
global w_ibs22h w_ibs22h

on w_ibs22h.create
int iCurrent
call super::create
this.cb_2=create cb_2
iCurrent=UpperBound(this.Control)
this.Control[iCurrent+1]=this.cb_2
end on

on w_ibs22h.destroy
call super::destroy
destroy(this.cb_2)
end on

event wue_retrieve;call super::wue_retrieve;dw_list.retrieve (gaa.corp_gr, dw_c.object.ym [1])
end event

event wue_lastopen;call super::wue_lastopen;STRING   ls_ym

SELECT  TO_CHAR (add_months (:idt_workdate, -1),'yyyymm')
  INTO  :ls_ym
FROM    dual;

ls_ym = SQLCA.getitemstring (1)

dw_c.object.ym [1] = ls_ym
end event

type lb_dirlist from wt_list`lb_dirlist within w_ibs22h
end type

type ln_templeft from wt_list`ln_templeft within w_ibs22h
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs22h
end type

type ln_temptop from wt_list`ln_temptop within w_ibs22h
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs22h
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs22h
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs22h
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs22h
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs22h
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs22h
end type

type ln_tempright from wt_list`ln_tempright within w_ibs22h
end type

type uo_navi from wt_list`uo_navi within w_ibs22h
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs22h
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs22h
end type

type p_close from wt_list`p_close within w_ibs22h
end type

type p_excel from wt_list`p_excel within w_ibs22h
end type

type p_print from wt_list`p_print within w_ibs22h
end type

type p_delete from wt_list`p_delete within w_ibs22h
end type

type p_update from wt_list`p_update within w_ibs22h
end type

type p_input from wt_list`p_input within w_ibs22h
end type

type p_retrieve from wt_list`p_retrieve within w_ibs22h
end type

type p_clear from wt_list`p_clear within w_ibs22h
end type

type p_copy from wt_list`p_copy within w_ibs22h
end type

type dw_c from wt_list`dw_c within w_ibs22h
string title = "점검대상월"
string dataobject = "dc_dddw_ym"
end type

type btn_update from wt_list`btn_update within w_ibs22h
end type

type st_count from wt_list`st_count within w_ibs22h
end type

type dw_list from wt_list`dw_list within w_ibs22h
integer height = 2356
string dataobject = "d_ibs22h"
boolean eb_null_line = false
string is_resize_column = "check_detail"
end type

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (THIS, 'check_buseo | sb_cd', gaa.corp_gr, '', 1, '')
end event

type cb_2 from pf_u_commandbutton within w_ibs22h
integer x = 1632
integer y = 192
integer width = 709
integer taborder = 50
boolean bringtotop = true
integer weight = 400
fontcharset fontcharset = hangeul!
string text = "증명서제출일정생성"
end type

event clicked;call super::clicked;Datetime	ldt_in

LONG	lR, lj

STRING	ls_ym, ls_sb_cd, ls_chk, ls_bs_cd, ls_sqlsyntax, ll_self_check_jugi

DEC	ldc_check_no, ldc_cnt

aDS_jTier	lds_jTier

ls_ym = dw_c.object.ym [1]

IF f_messageBox ('P001', ls_ym+'월(분기)별 잔고증명서 제출일정을 생성합니다.~r~n~r~n기존 점검자료가 있는경우 없는 사원만 추가 됩니다.')=2 THEN RETURN

// 퇴사자경우 월단위는 익월까지, 분기단위는 다음분기까지 생성     2020.6.2
ls_sqlsyntax = "   SELECT  t1.sb_cd " &
             + "         , t1.in_ymd " &
             + "         , t1.bs_cd               " &
             + "         , t1.self_checK_jugi " &
             + "         , t2.check_no " &
             + "   FROM    prm0sa t1 " &
             + "         , inner_check_book t2 " &
             + "   WHERE   t1.corp_gr = '" + gaa.corp_gr + "' " &
				 + "     AND   t1.sb_cd    NOT IN ('admin') " &
             + "     AND   CASE WHEN t1.self_checK_jugi = '1' THEN NVL(TO_CHAR (ADD_MONTHS(t1.out_ymd, 1),'yyyymm'),'" + ls_ym + "' ) " &
             + "                                              ELSE NVL(TO_CHAR (ADD_MONTHS(t1.out_ymd, 2),'yyyymm'),'" + ls_ym + "' ) END >= '" + ls_ym + "'  " &
             + "     AND   t2.corp_gr = t1.corp_gr  " &
             + "     AND   t2.inner_gr IN ('9901','9902','9903') " &
             + "   ORDER BY  t1.sb_cd " &
             + "           , t2.inner_gr "

lR = SQLCA.sql2ds (parent.classname(), ls_sqlsyntax, lds_jtier, 'rs')

FOR  lj = 1  TO  lR
   ls_sb_cd           = lds_jtier.getitemstring (lj, 1)
   ldt_in             = lds_jtier.getitemdatetime (lj, 2)
   ls_bs_cd           = lds_jtier.getitemstring (lj, 3)
   ll_self_check_jugi = lds_jtier.getitemstring (lj, 4)
   ldc_check_no       = lds_jtier.getitemnumber (lj, 5)

   // 매월 또는 분기 생성 (입사월 제외)
   IF ll_self_check_jugi='2' And string (ldt_in,'yyyymm')<=ls_ym  Then
      CHOOSE CASE MID (ls_ym,5,2)
         CASE '01','02','04','05','07','08','10','11'
            CONTINUE
      END CHOOSE
   End IF

   // 퇴사자가 있는 경우 익월(+1M)까지 생성  2021.06.03
   SELECT  count (*)
     INTO  :ldc_cnt
   FROM    comp4ma_info t1
   WHERE   t1.corp_gr = :gaa.corp_gr
	  AND   t1.sb_cd = :ls_sb_cd
     AND   NVL(TO_CHAR (ADD_MONTHS(t1.close_ymd, 1),'yyyymm'),:ls_ym) >= :ls_ym;
	
	ldc_cnt = SQLCA.getitemnumber (1)

   IF ls_bs_cd<>'AA110' AND ldc_cnt=0 THEN CONTINUE               // 임원의 경우 무조건 생성 (3.기타) 2020.10.28

   SELECT  check_buseo
     INTO  :ls_chk
   FROM    inner_check t1
   WHERE   t1.corp_gr = :gaa.corp_gr
	  AND   t1.check_ymd   = TO_DATE(:ls_ym,'yyyymm')
     AND   t1.check_no    = :ldc_check_no
     AND   t1.check_buseo = :ls_sb_cd;
	
	ls_chk = SQLCA.getitemstring (1)

   IF SQLCA.SQLCode()<>0  Then
         INSERT INTO  inner_check (
			               corp_gr
                      , check_ymd                        /* _1: */
                      , check_no                         /* _2: */
                      , check_buseo                      /* _3: */
                      , check_pass                       /* _4: */
                      , check_sb_cd )                    /* _5: */
         VALUES ( :gaa.corp_gr
			       , TO_DATE(:ls_ym,'yyyymm')                   /* _1: */
                , :ldc_check_no                              /* _2: */
                , :ls_sb_cd                                  /* _3: */
                , '1'                                        /* _4: */
                , :ls_sb_cd                                  /* _5: */
                );
   End IF
NEXT

commitJ()

p_retrieve.POST EVENT clicked ()
end event

