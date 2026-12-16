forward
global type w_ibs21b from wt_vertshare
end type
end forward

global type w_ibs21b from wt_vertshare
integer ii_dddw_width = 450
integer ii_dddw_width2 = 450
end type
global w_ibs21b w_ibs21b

type variables

end variables

on w_ibs21b.create
int iCurrent
call super::create
end on

on w_ibs21b.destroy
call super::destroy
end on

event wue_lastopen;call super::wue_lastopen;dw_c.object.fr_ym [1] = string (gnv_vari.idt_in_ymd,'yyyymm')
dw_c.object.to_ym [1] = string (idt_workdate,'yyyymm')
dw_c.object.dddw [1] = gnv_vari.is_user_id
IF PosA ('221,256,admin',gnv_vari.is_user_id)=0 THEN f_setprotect (dw_c, NOT FALSE, {'fr_ym','dddw'})

end event

event wue_retrieve;call super::wue_retrieve;dw_List.retrieve (gaa.corp_gr, dw_c.object.fr_ym [1], dw_c.object.to_ym [1], dw_c.object.dddw [1])
end event

type lb_dirlist from wt_vertshare`lb_dirlist within w_ibs21b
end type

type ln_templeft from wt_vertshare`ln_templeft within w_ibs21b
end type

type ln_tempbuttom from wt_vertshare`ln_tempbuttom within w_ibs21b
end type

type ln_temptop from wt_vertshare`ln_temptop within w_ibs21b
end type

type ln_tempbutton from wt_vertshare`ln_tempbutton within w_ibs21b
end type

type ln_tempstart from wt_vertshare`ln_tempstart within w_ibs21b
end type

type ln_cond1_yline from wt_vertshare`ln_cond1_yline within w_ibs21b
end type

type ln_dw1_yline from wt_vertshare`ln_dw1_yline within w_ibs21b
end type

type ln_cond2_yline from wt_vertshare`ln_cond2_yline within w_ibs21b
end type

type ln_dw2_yline from wt_vertshare`ln_dw2_yline within w_ibs21b
end type

type ln_tempright from wt_vertshare`ln_tempright within w_ibs21b
integer endy = 2984
end type

type uo_navi from wt_vertshare`uo_navi within w_ibs21b
end type

type ln_temptop_shadow from wt_vertshare`ln_temptop_shadow within w_ibs21b
end type

type st_windelaytime from wt_vertshare`st_windelaytime within w_ibs21b
end type

type p_close from wt_vertshare`p_close within w_ibs21b
end type

type p_excel from wt_vertshare`p_excel within w_ibs21b
end type

type p_print from wt_vertshare`p_print within w_ibs21b
end type

type p_delete from wt_vertshare`p_delete within w_ibs21b
end type

type p_update from wt_vertshare`p_update within w_ibs21b
end type

type p_input from wt_vertshare`p_input within w_ibs21b
end type

type p_retrieve from wt_vertshare`p_retrieve within w_ibs21b
end type

type p_clear from wt_vertshare`p_clear within w_ibs21b
end type

type p_copy from wt_vertshare`p_copy within w_ibs21b
end type

type dw_c from wt_vertshare`dw_c within w_ibs21b
string title = "조회구간@등록사원"
string dataobject = "dc_ftmm_dddw2"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw', gaa.corp_gr, '%,전체,', 3, "(out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )
end event

type btn_update from wt_vertshare`btn_update within w_ibs21b
end type

type st_count from wt_vertshare`st_count within w_ibs21b
end type

type dw_list from wt_vertshare`dw_list within w_ibs21b
integer height = 2356
string dataobject = "d_ibs21b_1"
boolean eb_range_delcopy = false
boolean eb_always_1_insert = true
string is_resize_column = "bigo"
end type

event dw_list::itemchanged;call super::itemchanged;IF AncestorReturnVALUE=1 THEN RETURN 1

CHOOSE CASE dwo.name
   CASE 'relation'
      IF data='1' THEN Object.geajwa_nm [row] = Object.xx_sb_cd [row] &
      Else             Object.geajwa_nm [row] = null_s
   CASE 'reason'
      IF data='1' THEN     // 신고사유가 신규입사 경우
         Object.open_ymd [row] = Object.ymd [row]
         Object.close_ymd [row] = null_dt
      ELSEIF data='3' THEN // 신고사유가 계좌폐쇄 경우
         Object.open_ymd [row] = null_dt
         Object.close_ymd [row] = Object.ymd [row]
      Else
         Object.close_ymd [row] = null_dt
      End IF
END CHOOSE
end event

event dw_list::ue_setcodesearch;call super::ue_setcodesearch;CHOOSE CASE GetColumnName ()
   CASE 'sb_cd'
      RETURN 2
END CHOOSE
RETURN 1
end event

event dw_list::ue_insertstart;call super::ue_insertstart;uf_setColumn ('ymd', string(idt_workdate))
uf_setColumn ('sb_cd', dw_c.object.dddw [1])
uf_setColumn ('xx_sb_cd', f_dddw_desc (dw_c, 'dddw', 1))
uf_setColumn ('bs_cd', gnv_vari.is_dept_cd)
uf_setColumn ('jc_cd', gnv_vari.is_dept_jc)
uf_setColumn ('in_ymd', string(gnv_vari.idt_in_ymd))

RETURN 0
end event

event dw_list::ue_protect;call super::ue_protect;dw_master.EVENT ue_protect (row)
IF ib_manageData And (gaa.manager OR f_null (Object.conf_ymd [row])) Then
   uf_protect (row, ia_protect [1], TRUE, FALSE, TRUE)
Else
   uf_protect (row, ia_protect [2], TRUE, FALSE, FALSE)
End IF
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;UF_DDDWCTL  (THIS, 'relation', dw_master, 'relation', gaa.corp_gr, '', 1, '')
UF_DDDWCTL  (THIS, 'reason', dw_master, 'reason', gaa.corp_gr, '', 1, '')
UF_DDDWCTL  (THIS, 'geajwa_gb', dw_master, 'geajwa_gb', gaa.corp_gr, '', 1, '')
UF_DDDWCTL  (THIS, 'sangp_gb', dw_master, 'sangp_gb', gaa.corp_gr, '', 1, '')

F_DDDWCTL  (dw_master, 'jc_cd', gaa.corp_gr, '', 1, '')
F_DDDWCTL  (dw_master, 'bs_cd', gaa.corp_gr, '', 1, '')
end event

event dw_list::updatestart;call super::updatestart;IF AncestorReturnValue=1 THEN RETURN 1

LONG     ll, ll_count
DateTime ldt_ymd, ldt_open_ymd, ldt_close_ymd
STRING   ls_sb_cd, ls_tr_co_cd, ls_geajwa_no, ls_geajwa_gb, ls_sangp_gb, ls_reason

ll_count = rowcount ()
FOR  ll = 1  TO  ll_count
   ls_sb_cd       = GetItemString (ll, 'sb_cd')
   ls_tr_co_cd    = GetItemString (ll, 'tr_co_cd')
   ls_geajwa_no   = GetItemString (ll, 'geajwa_no')
   ls_geajwa_gb   = GetItemString (ll, 'geajwa_gb')
   ls_sangp_gb    = GetItemString (ll, 'sangp_gb')
   ls_reason      = GetItemString (ll, 'reason')

   ldt_ymd        = GetItemDatetime (ll, 'ymd')
   ldt_open_ymd   = GetItemDatetime (ll, 'open_ymd')
   ldt_close_ymd  = GetItemDatetime (ll, 'close_ymd')

   // 이전 개설계좌에 계좌폐쇄일자 UPDATE        // DataModified! , NewModified! , NotModified!
   IF ls_reason='2' AND IsNull(ldt_open_ymd) Then
         Messagebox('Notice', '계좌 개설일자 정보가 없으니 확인바랍니다.')
         Return 1

   ELSEIF ls_reason='3' AND GetItemStatus (ll, 'close_ymd', Primary!)<>NotModified! Then
      UPDATE comp4ma_info
         SET  close_ymd =  :ldt_close_ymd
      WHERE   corp_gr   = :gaa.corp_gr
		  AND   ymd       <  :ldt_ymd
        AND   reason    <> '3'
        AND   sb_cd     =  :ls_sb_cd
        AND   tr_co_cd  =  :ls_tr_co_cd
        AND   geajwa_no =  :ls_geajwa_no
        AND   geajwa_gb =  :ls_geajwa_gb
        AND   sangp_gb  =  :ls_sangp_gb;
      // UPDATE ROW가 없는 경우
      IF SQLCA.SQLNRows=0  Then
         Messagebox('Notice', '이전 해당 계좌정보가 없으니 확인바랍니다.')
         Return 1
      End If
   End IF
NEXT
end event

type dw_master from wt_vertshare`dw_master within w_ibs21b
integer height = 2356
string dataobject = "d_ibs21b_2"
end type

event dw_master::itemchanged;call super::itemchanged;IF AncestorReturnVALUE=1 THEN RETURN 1

CHOOSE CASE dwo.name
   CASE 'relation'
      IF data='1' THEN Object.geajwa_nm [row] = Object.xx_sb_cd [row] &
      Else             Object.geajwa_nm [row] = null_s
   CASE 'reason'
      IF data='1' THEN     // 신고사유가 신규입사 경우
         Object.open_ymd [row] = Object.ymd [row]
         Object.close_ymd [row] = null_dt
      ELSEIF data='3' THEN // 신고사유가 계좌폐쇄 경우
         Object.open_ymd [row] = null_dt
         Object.close_ymd [row] = Object.ymd [row]
      Else
         Object.close_ymd [row] = null_dt
      End IF
END CHOOSE
end event

event dw_master::ue_setcodesearch;call super::ue_setcodesearch;CHOOSE CASE GetColumnName ()
   CASE 'sb_cd'
      RETURN 2
END CHOOSE
RETURN 1
end event

type st_move from wt_vertshare`st_move within w_ibs21b
integer height = 2356
end type

