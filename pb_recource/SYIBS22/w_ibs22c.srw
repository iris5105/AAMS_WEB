forward
global type w_ibs22c from wt_listole
end type
end forward

global type w_ibs22c from wt_listole
boolean eb_direct_retrieve = true
integer ii_dddw_width = 450
end type
global w_ibs22c w_ibs22c

type variables
STRING   is_ym, is_modify
end variables

on w_ibs22c.create
int iCurrent
call super::create
end on

on w_ibs22c.destroy
call super::destroy
end on

event wue_retrieve;call super::wue_retrieve;dw_list.retrieve (gaa.corp_gr, dw_c.object.dddw [1], dw_c.object.ym [1])
end event

event wue_update;call super::wue_update;post event wue_retrieve ()
RETURN 1
end event

event wue_lastopen;call super::wue_lastopen;STRING ls_ym

is_modify = 'N'         // 준감승인 이후 수정

SELECT  max (check_ym)
  INTO  :ls_ym
FROM    self_check b1
WHERE   corp_gr = :gaa.corp_gr
  AND   sb_cd = :gnv_vari.is_user_id
  AND   ho    = '1';

ls_ym = SQLCA.getitemstring (1)

dw_c.object.ym [1] = ls_ym
dw_c.object.dddw [1] = gnv_vari.is_user_id

IF PosA ('221,256,admin',gnv_vari.is_user_id)=0 THEN f_setprotect (dw_c, NOT false, {'dddw'})

end event

event wue_clear;call super::wue_clear;// 초기화버튼 클릭시 현재 년월 지정
dw_c.object.ym [1] = string (idt_workdate,'yyyymm')
end event

type lb_dirlist from wt_listole`lb_dirlist within w_ibs22c
end type

type ln_templeft from wt_listole`ln_templeft within w_ibs22c
end type

type ln_tempbuttom from wt_listole`ln_tempbuttom within w_ibs22c
end type

type ln_temptop from wt_listole`ln_temptop within w_ibs22c
end type

type ln_tempbutton from wt_listole`ln_tempbutton within w_ibs22c
end type

type ln_tempstart from wt_listole`ln_tempstart within w_ibs22c
end type

type ln_cond1_yline from wt_listole`ln_cond1_yline within w_ibs22c
end type

type ln_dw1_yline from wt_listole`ln_dw1_yline within w_ibs22c
end type

type ln_cond2_yline from wt_listole`ln_cond2_yline within w_ibs22c
end type

type ln_dw2_yline from wt_listole`ln_dw2_yline within w_ibs22c
end type

type ln_tempright from wt_listole`ln_tempright within w_ibs22c
end type

type uo_navi from wt_listole`uo_navi within w_ibs22c
end type

type ln_temptop_shadow from wt_listole`ln_temptop_shadow within w_ibs22c
end type

type st_windelaytime from wt_listole`st_windelaytime within w_ibs22c
end type

type p_close from wt_listole`p_close within w_ibs22c
end type

type p_excel from wt_listole`p_excel within w_ibs22c
end type

type p_print from wt_listole`p_print within w_ibs22c
end type

type p_delete from wt_listole`p_delete within w_ibs22c
end type

type p_update from wt_listole`p_update within w_ibs22c
end type

type p_input from wt_listole`p_input within w_ibs22c
end type

type p_retrieve from wt_listole`p_retrieve within w_ibs22c
end type

type p_clear from wt_listole`p_clear within w_ibs22c
end type

type p_copy from wt_listole`p_copy within w_ibs22c
end type

type dw_c from wt_listole`dw_c within w_ibs22c
string tag = "※ 내용 변경시 초기화/조회 버튼을 눌러 신규 등록바랍니다."
string title = "점검대상월@점검대상자"
string dataobject = "dc_dddw_ym"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (THIS, 'dddw | sb_cd', gaa.corp_gr, '', 1, "(out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )
end event

type btn_update from wt_listole`btn_update within w_ibs22c
end type

type st_count from wt_listole`st_count within w_ibs22c
end type

type dw_list from wt_listole`dw_list within w_ibs22c
boolean visible = true
integer height = 652
string dataobject = "d_ibs22c"
boolean hscrollbar = false
boolean vscrollbar = false
boolean livescroll = false
end type

event dw_list::itemchanged;call super::itemchanged;IF AncestorReturnValue=1 THEN RETURN 1

STRING   ls_managedata, ls_sb_cd

ls_sb_cd = dw_c.object.dddw [1]
is_ym = dw_c.object.ym [1]

SELECT  'N'
  INTO  :ls_managedata
FROM    self_check b1
WHERE   corp_gr = :gaa.corp_gr
  AND   sb_cd      = :ls_sb_cd
  AND   ho         = '1'
  AND   check_ym   = :is_ym
  AND   conf_sb_cd is not null;

ls_managedata = SQLCA.getitemstring (1)

IF SQLCA.SQLCode()<>0 THEN   ls_managedata = 'Y'

// 수정시 승인해제 (본인, 준법감시인)
IF NOT (ls_managedata='Y')   Then
   CHOOSE CASE dwo.name
      CASE 'e_mail','tel_no','sns_id','hts_acct','answer'
         Object.conf_etc [row]   = '수정데이터 (' + string(data) + ')'
         Object.answer_dt [row]  = f_sysdate('')
         Object.conf_ymd [row]   = null_dt
         Object.conf_sb_cd [row] = null_s
   END CHOOSE
End IF

// 서약에 클릭
IF dwo.name='answer' Then
   IF data='Y' THEN Object.answer_dt [row] = f_sysdate ('') ELSE Object.answer_dt [row] = null_dt
   SetColumn ('e_mail')
End IF
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (this, 'sb_cd', gaa.corp_gr, '', 1, '')
end event

event dw_list::ue_insertstart;call super::ue_insertstart;STRING   ls_start_ym, ls_bs_nm, ls_jc_nm, ls_sb_cd

ls_sb_cd = dw_c.object.dddw [1]

SELECT  max (start_ym)
  INTO  :ls_start_ym
FROM    self_checK_book b1
WHERE   corp_gr = :gaa.corp_gr
  AND   ho = '1';

ls_start_ym = SQLCA.getitemstring (1)

SELECT  NVL(f_wgrpcode ('BS5', bs_cd),bs_cd)
      , NVL(f_wgrpcode ('JC_CD1',jc_cd), jc_cd)
  INTO  :ls_bs_nm
      , :ls_jc_nm
FROM    prm0sa b1
WHERE   corp_gr = :gaa.corp_gr
  AND   sb_cd = :ls_sb_cd;

ls_bs_nm = SQLCA.getitemstring (1)
ls_jc_nm = SQLCA.getitemstring (2)

uf_setColumn ('check_ym', dw_c.object.ym [1])
uf_setColumn ('start_ym', ls_start_ym)
uf_setColumn ('ho', '1')
uf_setColumn ('ho_seq', '9999')
uf_setColumn ('sb_cd', dw_c.object.dddw [1])
uf_setColumn ('bs_nm', ls_bs_nm)
uf_setColumn ('jc_nm', ls_jc_nm)
uf_setColumn ('hangmok_color', '19737901')

RETURN 0
end event

event dw_list::clicked;call super::clicked;STRING   ls_managedata, ls_sb_cd

ls_sb_cd = dw_c.object.dddw [1]
is_ym = dw_c.object.ym [1]

SELECT  'N'
  INTO  :ls_managedata
FROM    self_check b1
WHERE   corp_gr    = :gaa.corp_gr
  AND   sb_cd      = :ls_sb_cd
  AND   ho         = '1'
  AND   check_ym   = :is_ym
  AND   conf_sb_cd is not null;

ls_managedata = SQLCA.getitemstring (1)

IF SQLCA.SQLCode()<>0 THEN   ls_managedata = 'Y'

// 수정시 승인해제 (본인, 준법감시인)
//IF  NOT (ls_managedata='Y') Then
// IF is_modify = 'N'   Then
//    CHOOSE CASE dwo.name
//       CASE 'e_mail','tel_no','sns_id','hts_acct','answer'
//          IF f_messageBox ('INFO2', '준법감시인 승인이 이미 완료되어 재승인이 필요합니다.~r~n기존 동의서 내용을 변경 하시겠습니까?')=2 Then
//             SetItemStatus (row, 0, Primary!, NotModified!)
//             is_modify = 'N'
//             RETURN
//          ELSE
//             is_modify = 'Y'
//          End IF
//    END CHOOSE
// End IF
//End IF

// 수정시 새롭게 등록   2021.8.11
IF NOT (ls_managedata = 'Y') Then
   IF is_modify = 'N'   Then
      CHOOSE CASE dwo.name
         CASE 'e_mail','tel_no','sns_id','hts_acct','answer'
            f_messageBox ('INFO', '준법감시인 승인이 이미 완료되어 변경시 ~r~n상단 초기화/조회 버튼으로 신규 등록이 가능합니다.')
      END CHOOSE
   End IF
End IF
end event

type st_move from wt_listole`st_move within w_ibs22c
boolean visible = false
integer y = 1008
boolean enabled = false
end type

type ole_rd from wt_listole`ole_rd within w_ibs22c
integer y = 1028
integer height = 1676
integer ii_zoomratio = 140
end type

event ole_rd::ue_retrieve;call super::ue_retrieve;STRING	is_image, is_sb_cd

BLOB	lb_sign

BOOLEAN	lb_return

is_sb_cd = dw_c.object.dddw [1]

// 서명이 있는 경우
IF dw_list.object.answer [1] = 'Y'  Then
   SELECTBLOB sign_img
      INTO  :lb_sign
   FROM  fw_user_mst_sign
   WHERE corp_gr = :gaa.corp_gr
	  AND user_id = :is_sb_cd;
END IF

is_image = gnv_vari.basepath + "\photo"

IF	SQLCA.sqlcode ()=0	then
	lb_return = mo_.Hex2File (is_image, SQLCA.is_HexFile)
	IF	NOT lb_return	Then
		f_messageBox ('ERR', '파일생성오류')
	End IF
End IF

ole_rd.uf_fileopen ('rd_ibs22a1.mrd', &
                        'sb_cd[' + dw_c.object.dddw [1] + '] ' + &
                        'check_ym[' + dw_c.object.ym [1] + ']' + &
                        'image[' + is_image + ']' )

end event

type rb_onepage from wt_listole`rb_onepage within w_ibs22c
end type

