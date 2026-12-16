forward
global type w_ibs23e from wt_listdetail
end type
type mle_1 from u_mle within w_ibs23e
end type
end forward

global type w_ibs23e from wt_listdetail
boolean eb_direct_retrieve = true
integer ii_dddw_width = 500
mle_1 mle_1
end type
global w_ibs23e w_ibs23e

type variables
STRING   is_dept_cd
end variables

event wue_retrieve;call super::wue_retrieve;mle_1.enabled = TRUE
mle_1.displayonly = TRUE
dw_list.retrieve (gaa.corp_gr, is_dept_cd, dw_c.object.ym [1])
end event

event wue_lastopen;call super::wue_lastopen;STRING is_ym, is_rep_jc

// 최근 생성된 자료
SELECT  max (check_ym)
  INTO  :is_ym
FROM   ic_check t1;

is_ym = SQLCA.getitemstring (1)

dw_c.object.ym [1] = is_ym

SELECT  CASE nvl (rep_jc,'x') WHEN '팀장'   THEN '1'
                              WHEN '본부장' THEN '1'
                              WHEN '부문장' THEN '2'
                                            ELSE '0' END
       , bs_cd
  INTO  :is_rep_jc, :is_dept_cd
FROM    prm0sa
WHERE   corp_gr = :gaa.corp_gr
and sb_cd = :gnv_vari.is_user_id;

is_rep_jc  = SQLCA.getitemstring (1)
is_dept_cd = SQLCA.getitemstring (2)
end event

on w_ibs23e.create
int iCurrent
call super::create
this.mle_1=create mle_1
iCurrent=UpperBound(this.Control)
this.Control[iCurrent+1]=this.mle_1
end on

on w_ibs23e.destroy
call super::destroy
destroy(this.mle_1)
end on

event wue_clear;call super::wue_clear;mle_1.enabled = FALSE
mle_1.text = ''
end event

event resize;call super::resize;dw_detail.height = height - dw_detail.y - mle_1.height - 185 - 60
mle_1.x = dw_detail.x
mle_1.y = dw_detail.y + dw_detail.height + 30
mle_1.width = dw_detail.width
end event

type lb_dirlist from wt_listdetail`lb_dirlist within w_ibs23e
end type

type ln_templeft from wt_listdetail`ln_templeft within w_ibs23e
end type

type ln_tempbuttom from wt_listdetail`ln_tempbuttom within w_ibs23e
end type

type ln_temptop from wt_listdetail`ln_temptop within w_ibs23e
end type

type ln_tempbutton from wt_listdetail`ln_tempbutton within w_ibs23e
end type

type ln_tempstart from wt_listdetail`ln_tempstart within w_ibs23e
end type

type ln_cond1_yline from wt_listdetail`ln_cond1_yline within w_ibs23e
end type

type ln_dw1_yline from wt_listdetail`ln_dw1_yline within w_ibs23e
end type

type ln_cond2_yline from wt_listdetail`ln_cond2_yline within w_ibs23e
end type

type ln_dw2_yline from wt_listdetail`ln_dw2_yline within w_ibs23e
end type

type ln_tempright from wt_listdetail`ln_tempright within w_ibs23e
end type

type uo_navi from wt_listdetail`uo_navi within w_ibs23e
end type

type ln_temptop_shadow from wt_listdetail`ln_temptop_shadow within w_ibs23e
end type

type st_windelaytime from wt_listdetail`st_windelaytime within w_ibs23e
end type

type p_close from wt_listdetail`p_close within w_ibs23e
end type

type p_excel from wt_listdetail`p_excel within w_ibs23e
end type

type p_print from wt_listdetail`p_print within w_ibs23e
end type

type p_delete from wt_listdetail`p_delete within w_ibs23e
end type

type p_update from wt_listdetail`p_update within w_ibs23e
end type

type p_input from wt_listdetail`p_input within w_ibs23e
end type

type p_retrieve from wt_listdetail`p_retrieve within w_ibs23e
end type

type p_clear from wt_listdetail`p_clear within w_ibs23e
end type

type p_copy from wt_listdetail`p_copy within w_ibs23e
end type

type dw_c from wt_listdetail`dw_c within w_ibs23e
string title = "확인일자@@@"
string dataobject = "dc_ym_dddw3"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw | dual', gaa.corp_gr, "1,확인자료,,2,미확인자료,", 1, "")
end event

type btn_update from wt_listdetail`btn_update within w_ibs23e
end type

type st_count from wt_listdetail`st_count within w_ibs23e
end type

type dw_list from wt_listdetail`dw_list within w_ibs23e
string dataobject = "d_ibs23e"
boolean eb_null_line = false
end type

event dw_list::rowfocuschanging_return;RETURN 0
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'xx_sb_cd', gaa.corp_gr, '', 1, '')
end event

type dw_detail from wt_listdetail`dw_detail within w_ibs23e
integer height = 960
string dataobject = "d_ibs23b"
boolean ibsetlist4subbtn = false
end type

event dw_detail::ue_retrieve;call super::ue_retrieve;retrieve (gaa.corp_gr, dw_list.object.bs_cd [iRow], dw_list.object.check_ym [iRow])
end event

event dw_detail::rowfocuschanged_if;call super::rowfocuschanged_if;mle_1.text = dw_detail.object.answer_detail [dw_detail.getrow()]

RETURN ancestorReturnValue
end event

event dw_detail::buttonup;call super::buttonup;IF row=0  THEN RETURN

IF dwo.name = 'p_file'  Then
   str_parameter  sp

   STRING   ls_key

   IF f_null (dw_detail.object.file_key [row])  Then
      f_messageBox ('ERR', '저장된 파일이 없습니다.')
      RETURN
   End IF

   sp.str [1] = dw_detail.object.file_key [row]
   sp.str [2] = '00111'

   openwithparm (w_file_manage, sp)
End IF
end event

event dw_detail::ue_protect;call super::ue_protect;dw_detail.uf_protect (0, dw_detail.ia_protect [2])
end event

type st_move from wt_listdetail`st_move within w_ibs23e
end type

type mle_1 from u_mle within w_ibs23e
integer x = 50
integer y = 2456
integer width = 5381
integer height = 248
integer taborder = 40
boolean bringtotop = true
string text = "답변 상세내역"
boolean displayonly = true
boolean scaletoright = true
end type

