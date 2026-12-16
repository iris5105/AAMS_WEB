forward
global type w_ibs22f from wt_vertdetail
end type
end forward

global type w_ibs22f from wt_vertdetail
boolean eb_direct_retrieve = true
integer ii_dddw_position = 1
end type
global w_ibs22f w_ibs22f

type variables
LONG  il_check_no
end variables

event wue_retrieve;call super::wue_retrieve;SELECT  NVL(max(check_no),0)
  INTO  :il_check_no
FROM    inner_check_book t1
where t1.corp_gr = :gaa.corp_gr;

il_check_no = SQLCA.getitemnumber (1)

dw_list.retrieve (gaa.corp_gr)
end event

on w_ibs22f.create
int iCurrent
call super::create
end on

on w_ibs22f.destroy
call super::destroy
end on

type lb_dirlist from wt_vertdetail`lb_dirlist within w_ibs22f
end type

type ln_templeft from wt_vertdetail`ln_templeft within w_ibs22f
end type

type ln_tempbuttom from wt_vertdetail`ln_tempbuttom within w_ibs22f
end type

type ln_temptop from wt_vertdetail`ln_temptop within w_ibs22f
end type

type ln_tempbutton from wt_vertdetail`ln_tempbutton within w_ibs22f
end type

type ln_tempstart from wt_vertdetail`ln_tempstart within w_ibs22f
end type

type ln_cond1_yline from wt_vertdetail`ln_cond1_yline within w_ibs22f
end type

type ln_dw1_yline from wt_vertdetail`ln_dw1_yline within w_ibs22f
end type

type ln_cond2_yline from wt_vertdetail`ln_cond2_yline within w_ibs22f
end type

type ln_dw2_yline from wt_vertdetail`ln_dw2_yline within w_ibs22f
end type

type ln_tempright from wt_vertdetail`ln_tempright within w_ibs22f
end type

type uo_navi from wt_vertdetail`uo_navi within w_ibs22f
end type

type ln_temptop_shadow from wt_vertdetail`ln_temptop_shadow within w_ibs22f
end type

type st_windelaytime from wt_vertdetail`st_windelaytime within w_ibs22f
end type

type p_close from wt_vertdetail`p_close within w_ibs22f
end type

type p_excel from wt_vertdetail`p_excel within w_ibs22f
end type

type p_print from wt_vertdetail`p_print within w_ibs22f
end type

type p_delete from wt_vertdetail`p_delete within w_ibs22f
end type

type p_update from wt_vertdetail`p_update within w_ibs22f
end type

type p_input from wt_vertdetail`p_input within w_ibs22f
end type

type p_retrieve from wt_vertdetail`p_retrieve within w_ibs22f
end type

type p_clear from wt_vertdetail`p_clear within w_ibs22f
end type

type p_copy from wt_vertdetail`p_copy within w_ibs22f
end type

type dw_c from wt_vertdetail`dw_c within w_ibs22f
boolean visible = false
boolean enabled = false
string title = ""
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (THIS, 'dddw | dual', gaa.corp_gr, "1,정보제공 동의서,,2,준법서약서,,3,자가진단 보고서,", 1, "")
end event

type btn_update from wt_vertdetail`btn_update within w_ibs22f
end type

type st_count from wt_vertdetail`st_count within w_ibs22f
end type

type dw_list from wt_vertdetail`dw_list within w_ibs22f
integer y = 156
integer height = 2548
string dataobject = "d_ibs22f_1"
boolean hscrollbar = true
boolean ibsetlist4excelclip = true
string setlist4rowpointcolor = "use_yn=N=e"
string is_resize_column = "check_naye"
end type

event dw_list::ue_insertstart;call super::ue_insertstart;il_check_no ++
uf_SetColumn ('check_no', string (il_check_no))
IF iRow>0 THEN uf_setcolumn ('check_jugi', Object.check_jugi [iRow])
uf_setcolumn ('use_yn','Y')

POST SetColumn ('inner_gr')

RETURN 0
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (THIS, 'inner_gr', gaa.corp_gr, '', 1, '')
f_dddwctl (THIS, 'check_jugi', gaa.corp_gr, '', 1, '')
end event

event dw_list::itemchanged;call super::itemchanged;IF AncestorReturnValue=1 THEN RETURN 1

LONG  ll, ll_no

CHOOSE CASE dwo.name
   CASE 'inner_gr'
      FOR  ll = row + 1  TO  rowcount ()
         IF f_null (Object.inner_gr [ll]) OR Object.inner_gr [ll]=dwo.primary [row] THEN Object.inner_gr [ll] = data
      NEXT
      FOR  ll = 1  TO  dw_detail.rowcount ()
         dw_detail.object.inner_gr [ll] = data
      NEXT
   CASE 'check_jugi'
      FOR  ll = row + 1  TO  rowcount ()
         IF f_null (Object.check_jugi [ll]) OR Object.check_jugi [ll]=dwo.primary [row] THEN Object.check_jugi [ll] = data
      NEXT
   CASE 'inner_no'
      ll_no = dec (data)
      FOR  ll = row + 1  TO  rowcount ()
         IF Object.inner_gr [ll]<>Object.inner_gr [row] THEN EXIT
         ll_no ++ ; Object.inner_no [ll] = ll_no
      NEXT
END CHOOSE
end event

event dw_list::doubleclicked;call super::doubleclicked;LONG ll

CHOOSE CASE dwo.name
   CASE 'check_detail_t'
      FOR  ll = 1  TO  rowcount ()
         IF POS (Object.check_detail [ll],'~r~n')=0 And POS (Object.check_detail [ll],'~n')>0   Then
            Object.check_detail [ll] = f_replace (Object.check_detail [ll],'~n','~r~n')
         End IF
      NEXT
   CASE 'low_detail_t'
      FOR  ll = 1  TO  rowcount ()
         IF POS (Object.low_detail [ll],'~r~n')=0 And POS (Object.low_detail [ll],'~n')>0 Then
            Object.low_detail [ll] = f_replace (Object.low_detail [ll],'~n','~r~n')
         End IF
      NEXT
END CHOOSE
end event

type dw_detail from wt_vertdetail`dw_detail within w_ibs22f
integer height = 2356
string dataobject = "d_ibs22f_2"
boolean ibsetlist4subbtn = false
end type

event dw_detail::ue_retrieve;call super::ue_retrieve;retrieve (gaa.corp_gr, dw_list.object.inner_gr [iRow])
end event

event dw_detail::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (THIS, 'check_buseo', gaa.corp_gr, '', 1, "seccode='Y'")
end event

event dw_detail::ue_insertstart;call super::ue_insertstart;uf_SetColumn ('inner_gr', string (dw_list.object.inner_gr [iRow]))
RETURN 0
end event

type st_move from wt_vertdetail`st_move within w_ibs22f
integer height = 2356
end type

