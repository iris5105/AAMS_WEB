forward
global type w_ibs22b2 from wt_list
end type
type cb_1 from pf_u_commandbutton within w_ibs22b2
end type
end forward

global type w_ibs22b2 from wt_list
integer ii_dddw_width = 400
cb_1 cb_1
end type
global w_ibs22b2 w_ibs22b2

on w_ibs22b2.create
int iCurrent
call super::create
this.cb_1=create cb_1
iCurrent=UpperBound(this.Control)
this.Control[iCurrent+1]=this.cb_1
end on

on w_ibs22b2.destroy
call super::destroy
destroy(this.cb_1)
end on

event wue_retrieve;call super::wue_retrieve;dw_list.retrieve (gaa.corp_gr, dw_c.object.ym [1], '2')
end event

event wue_lastopen;call super::wue_lastopen;STRING   ls_ym

SELECT  NVL(max(check_ym),to_char(add_months (:idt_workdate,-1),'yyyymm'))
  INTO  :ls_ym
FROM    self_check
WHERE   corp_gr = :gaa.corp_gr
  AND   ho = '2';

ls_ym = SQLCA.getitemstring (1)

dw_c.object.ym [1] = ls_ym
dw_c.object.dddw [1] = '1'
end event

type lb_dirlist from wt_list`lb_dirlist within w_ibs22b2
end type

type ln_templeft from wt_list`ln_templeft within w_ibs22b2
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs22b2
end type

type ln_temptop from wt_list`ln_temptop within w_ibs22b2
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs22b2
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs22b2
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs22b2
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs22b2
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs22b2
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs22b2
end type

type ln_tempright from wt_list`ln_tempright within w_ibs22b2
end type

type uo_navi from wt_list`uo_navi within w_ibs22b2
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs22b2
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs22b2
end type

type p_close from wt_list`p_close within w_ibs22b2
end type

type p_excel from wt_list`p_excel within w_ibs22b2
end type

type p_print from wt_list`p_print within w_ibs22b2
end type

type p_delete from wt_list`p_delete within w_ibs22b2
end type

type p_update from wt_list`p_update within w_ibs22b2
end type

type p_input from wt_list`p_input within w_ibs22b2
end type

type p_retrieve from wt_list`p_retrieve within w_ibs22b2
end type

type p_clear from wt_list`p_clear within w_ibs22b2
end type

type p_copy from wt_list`p_copy within w_ibs22b2
end type

type dw_c from wt_list`dw_c within w_ibs22b2
string title = "점검대상월@생성구분"
string dataobject = "dc_dddw_ym"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw | dual', gaa.corp_gr, '1,신입직원,,%,전체,', 1, '')

end event

type btn_update from wt_list`btn_update within w_ibs22b2
end type

type st_count from wt_list`st_count within w_ibs22b2
end type

type dw_list from wt_list`dw_list within w_ibs22b2
integer height = 2356
string dataobject = "d_ibs22b"
boolean eb_null_line = false
end type

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (THIS, 'xx_sb_cd', gaa.corp_gr, '', 1, '')
f_dddwctl (THIS, 'xx_conf_sb_cd', gaa.corp_gr, '', 1, '')
end event

type cb_1 from pf_u_commandbutton within w_ibs22b2
integer x = 2062
integer y = 192
integer width = 535
integer taborder = 50
boolean bringtotop = true
integer weight = 400
fontcharset fontcharset = hangeul!
string text = "준법서약서생성"
end type

event clicked;call super::clicked;Datetime	ldt_in

LONG	ll_jugi, ll_self_check_jugi, lR1, lR2, lj2

STRING	ls_start_ym, ls_ym, ls_ho_seq, ls_sb_cd, ls_bs_nm, ls_jc_nm, ls_cre_gb, ls_sqlsyntax1
STRING	ls_sqlsyntax2

aDS_jTier	lds_jtier1, lds_jtier2

ls_ym = dw_c.object.ym [1]
ls_cre_gb = dw_c.object.dddw [1]

SELECT  max (start_ym)
  INTO  :ls_start_ym
FROM    self_checK_book b1
WHERE   corp_gr = :gaa.corp_gr
  AND   ho = '2';

ls_start_ym = SQLCA.getitemstring (1)

IF f_messageBox ('P001', ls_ym+' 준법서약서 점검자료를 생성합니다.')=2 THEN RETURN

ls_sqlsyntax1 = "   SELECT  ho_seq " &
              + "         , jugi " &
              + "   FROM    self_check_book b1 " &
              + "   WHERE   b1.corp_gr = '" + gaa.corp_gr + "' " &
				  + "     AND   b1.start_ym = '" + ls_start_ym + "'  " &
              + "     AND   b1.ho       = '2' "

ls_sqlsyntax2 = "   SELECT  sb_cd " &
              + "         , NVL(f_wgrpcode ('BS5',bs_cd),bs_cd) " &
              + "         , NVL(f_wgrpcode ('JC_CD1',jc_cd), jc_cd) " &
              + "         , in_ymd " &
              + "         , self_checK_jugi " &
              + "   FROM    pram0sa b1 " &
              + "   WHERE   b1.corp_gr = '" + gaa.corp_gr + "' " &
				  + "     AND   b1.out_ymd is null " &
              + "     AN    b1.sb_cd NOT IN ('admin') "

lR1 = SQLCA.sql2ds (parent.classname(), ls_sqlsyntax1, lds_jtier1, 'rs')

ls_ho_seq = lds_jtier1.getitemstring (1, 1)
ll_jugi   = lds_jtier1.getitemnumber (1, 2)

lR2 = SQLCA.sql2ds (parent.classname(), ls_sqlsyntax2, lds_jtier2, 'rs')

FOR  lj2 = 1  TO  lR2
   ls_sb_cd           = lds_jtier2.getitemstring (lj2, 1)
   ls_bs_nm           = lds_jtier2.getitemstring (lj2, 2)
   ls_jc_nm           = lds_jtier2.getitemstring (lj2, 3)
   ldt_in             = lds_jtier2.getitemdatetime (lj2, 4)
   ll_self_check_jugi = lds_jtier2.getitemnumber (lj2, 5)
	
   // 입사 후 1회 신입사원만 생성(임원 선임인 경우도 사원번호 신규배정으로 생성)
   // (개정) 내부규정이 개정되어 전체 생성해야 하는 경우    2021.06.03

   IF ls_cre_gb = '%'   THEN        // 전체생성
      SELECT  sb_cd
        INTO  :ls_sb_cd
      FROM    self_check t1
      WHERE   t1.corp_gr  = :gaa.corp_gr
		  AND   t1.check_ym = :ls_ym
        AND   t1.sb_cd    = :ls_sb_cd
        AND   t1.ho       = '2';
		
		ls_sb_cd = SQLCA.getitemstring (1)

      IF SQLCA.SQLCode()<>0  Then
            INSERT INTO  SELF_CHECK (
				           , corp_gr
                       , sb_cd                            /* _1:사원번호 */
                       , check_ym                         /* _2:사원별 점검년월 */
                       , start_ym                         /* _3:항목별 점점시작년월 */
                       , ho                               /* _4:별지 n호 */
                       , ho_seq                           /* _5:항목순서 */
                       , bs_nm                            /* _6:부서명 */
                       , jc_nm                            /* _7:직책명 */
                       , hangmok_color )                  /* _8: */
            VALUES ( :gaa.corp_gr
				       , :ls_sb_cd                                  /* _1: */
                   , :ls_ym                                     /* _2: */
                   , :ls_start_ym                               /* _3: */
                   , '2'                                        /* _4: */
                   , :ls_ho_seq                                 /* _5: */
                   , :ls_bs_nm                                  /* _6: */
                   , :ls_jc_nm                                  /* _7: */
                   , 19737901                                   /* _8: */
                   );
      End IF
   ELSE                       // 신입사원 생성
      SELECT  sb_cd
        INTO  :ls_sb_cd
      FROM    self_check t1
      WHERE   t1.sb_cd    = :ls_sb_cd
        AND   t1.ho       = '2';
		
		ls_sb_cd = SQLCA.getitemstring (1)

      IF SQLCA.SQLCode()<>0  Then
            INSERT INTO  SELF_CHECK (
				           , corp_gr
                       , sb_cd                            /* _1:사원번호 */
                       , check_ym                         /* _2:사원별 점검년월 */
                       , start_ym                         /* _3:항목별 점점시작년월 */
                       , ho                               /* _4:별지 n호 */
                       , ho_seq                           /* _5:항목순서 */
                       , bs_nm                            /* _6:부서명 */
                       , jc_nm                            /* _7:직책명 */
                       , hangmok_color )                  /* _8: */
            VALUES ( :gaa.corp_gr
				       , :ls_sb_cd                                  /* _1: */
                   , :ls_ym                                     /* _2: */
                   , :ls_start_ym                               /* _3: */
                   , '2'                                        /* _4: */
                   , :ls_ho_seq                                 /* _5: */
                   , :ls_bs_nm                                  /* _6: */
                   , :ls_jc_nm                                  /* _7: */
                   , 19737901                                   /* _8: */
                   );
      End IF
   End IF
NEXT

commitJ()

p_retrieve.POST EVENT clicked ()
end event

