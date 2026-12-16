forward
global type w_ibs21j from wt_list
end type
end forward

global type w_ibs21j from wt_list
boolean eb_direct_retrieve = true
end type
global w_ibs21j w_ibs21j

type variables

end variables

on w_ibs21j.create
int iCurrent
call super::create
end on

on w_ibs21j.destroy
call super::destroy
end on

event wue_lastopen;call super::wue_lastopen;dw_c.object.yyyy [1] = string (idt_workdate, 'yyyy')
end event

event wue_retrieve;call super::wue_retrieve;dw_List.retrieve (gaa.corp_gr, dw_c.object.yyyy [1])
end event

type lb_dirlist from wt_list`lb_dirlist within w_ibs21j
end type

type ln_templeft from wt_list`ln_templeft within w_ibs21j
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs21j
end type

type ln_temptop from wt_list`ln_temptop within w_ibs21j
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs21j
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs21j
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs21j
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs21j
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs21j
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs21j
end type

type ln_tempright from wt_list`ln_tempright within w_ibs21j
end type

type uo_navi from wt_list`uo_navi within w_ibs21j
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs21j
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs21j
end type

type p_close from wt_list`p_close within w_ibs21j
end type

type p_excel from wt_list`p_excel within w_ibs21j
end type

type p_print from wt_list`p_print within w_ibs21j
end type

type p_delete from wt_list`p_delete within w_ibs21j
end type

type p_update from wt_list`p_update within w_ibs21j
end type

type p_input from wt_list`p_input within w_ibs21j
end type

type p_retrieve from wt_list`p_retrieve within w_ibs21j
end type

type p_clear from wt_list`p_clear within w_ibs21j
end type

type p_copy from wt_list`p_copy within w_ibs21j
end type

type dw_c from wt_list`dw_c within w_ibs21j
string tag = "※ 임직원 평가대상년도 매매회전율을 위한 대상 평가금액 등록"
string title = "대상년도"
string dataobject = "dc_yyyy"
end type

type btn_update from wt_list`btn_update within w_ibs21j
end type

type st_count from wt_list`st_count within w_ibs21j
end type

type dw_list from wt_list`dw_list within w_ibs21j
string tag = "No Delete"
integer height = 2356
string dataobject = "d_ibs21j"
boolean eb_range_delcopy = false
end type

event dw_list::ue_insertstart;call super::ue_insertstart;uf_setColumn ('yyyy', dw_c.object.yyyy [1])

POST SetColumn ('sb_cd')

RETURN 0
end event

event dw_list::ue_setcodesearch;call super::ue_setcodesearch;CHOOSE CASE GetColumnName ()
   CASE 'sb_cd'
      rs_where = "out_ymd is null"
   CASE 'geajwa_no'
      rs_where = "sb_cd='" + Object.sb_cd [row] + "'"
END CHOOSE
RETURN 1
end event

event dw_list::retrieveend;call super::retrieveend;IF rowcount >0 OR ib_manageData=FALSE THEN RETURN

STRING	ls_sb_cd, ls_sb_nm, ls_geajwa_no, ls_geajwa_nm, ls_sqlsyntax

Datetime	ldt_in, ldt_out

LONG	ll, lR, lj

aDS_jTier	lds_jtier

ls_sqlsyntax = "    " &
             + "   SELECT  DISTINCT t1.sb_cd " &
             + "         , t2.sb_nm " &
             + "         , t1.geajwa_no " &
             + "         , t1.geajwa_nm " &
             + "         , t2.in_ymd " &
             + "         , t2.out_ymd " &
             + "   FROM    comp4ma_info t1 " &
             + "         , prm0sa t2 " &
             + "   WHERE   t1.corp_gr         = '" + gaa.corp_gr + "' " &
				 + "     AND   t1.sangp_gb        = '1' " &
             + "     AND   t1.close_ymd IS NULL " &
             + "     AND   t2.corp_gr         = t1.corp_gr " &
             + "     AND   t2.sb_cd           = t1.sb_cd " &
             + "     AND   t2.self_check_jugi != 1 " &
             + "     AND   t2.out_ymd IS NULL " &
             + "   ORDER BY  2 "

lR = SQLCA.sql2ds (parent.classname(), ls_sqlsyntax, lds_jtier, 'rs')

FOR  lj = 1  TO  lR
   ls_sb_cd     = lds_jtier.getitemstring (lj, 1)
   ls_sb_nm     = lds_jtier.getitemstring (lj, 2)
   ls_geajwa_no = lds_jtier.getitemstring (lj, 3)
   ls_geajwa_nm = lds_jtier.getitemstring (lj, 4)
   ldt_in       = lds_jtier.getitemdatetime (lj, 5)
   ldt_out      = lds_jtier.getitemdatetime (lj, 6)
	
   ll = insertrow (0)
   Object.yyyy [ll] = dw_c.object.yyyy [1]
   Object.sb_cd [ll] = ls_sb_cd
   Object.xx_sb_cd [ll] = ls_sb_nm
   Object.geajwa_no [ll] = ls_geajwa_no
   Object.xx_geajwa_no [ll] = ls_geajwa_nm
   Object.pyunga_aek [ll] = 0
   Object.in_ymd [ll] = ldt_in
   Object.out_ymd [ll] = ldt_out
NEXT
end event

