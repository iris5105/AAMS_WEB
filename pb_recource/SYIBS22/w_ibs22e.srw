forward
global type w_ibs22e from wt_listdetail
end type
end forward

global type w_ibs22e from wt_listdetail
boolean eb_direct_retrieve = true
integer ii_dddw_width = 450
end type
global w_ibs22e w_ibs22e

type variables
STRING   is_ym
end variables

on w_ibs22e.create
int iCurrent
call super::create
end on

on w_ibs22e.destroy
call super::destroy
end on

event wue_retrieve;call super::wue_retrieve;dw_list.retrieve   (gaa.corp_gr, dw_c.object.dddw [1], is_ym)
dw_detail.retrieve (gaa.corp_gr, dw_c.object.dddw [1], is_ym)
end event

event wue_lastopen;call super::wue_lastopen;// 최근 생성된 자료
SELECT  max (check_ym)
  INTO  :is_ym
FROM    self_check b1
WHERE   corp_gr = :gaa.corp_gr
  AND   sb_cd = :gnv_vari.is_user_id
  AND   ho    = '3';

is_ym = SQLCA.getitemstring (1)

dw_c.object.ym [1] = is_ym
dw_c.object.dddw [1] = gnv_vari.is_user_id
IF PosA ('221,256,admin',gnv_vari.is_user_id)=0 THEN f_setprotect (dw_c, NOT false, {'dddw'})
end event

type lb_dirlist from wt_listdetail`lb_dirlist within w_ibs22e
end type

type ln_templeft from wt_listdetail`ln_templeft within w_ibs22e
end type

type ln_tempbuttom from wt_listdetail`ln_tempbuttom within w_ibs22e
end type

type ln_temptop from wt_listdetail`ln_temptop within w_ibs22e
end type

type ln_tempbutton from wt_listdetail`ln_tempbutton within w_ibs22e
end type

type ln_tempstart from wt_listdetail`ln_tempstart within w_ibs22e
end type

type ln_cond1_yline from wt_listdetail`ln_cond1_yline within w_ibs22e
end type

type ln_dw1_yline from wt_listdetail`ln_dw1_yline within w_ibs22e
end type

type ln_cond2_yline from wt_listdetail`ln_cond2_yline within w_ibs22e
end type

type ln_dw2_yline from wt_listdetail`ln_dw2_yline within w_ibs22e
end type

type ln_tempright from wt_listdetail`ln_tempright within w_ibs22e
end type

type uo_navi from wt_listdetail`uo_navi within w_ibs22e
end type

type ln_temptop_shadow from wt_listdetail`ln_temptop_shadow within w_ibs22e
end type

type st_windelaytime from wt_listdetail`st_windelaytime within w_ibs22e
end type

type p_close from wt_listdetail`p_close within w_ibs22e
end type

type p_excel from wt_listdetail`p_excel within w_ibs22e
end type

type p_print from wt_listdetail`p_print within w_ibs22e
end type

type p_delete from wt_listdetail`p_delete within w_ibs22e
end type

type p_update from wt_listdetail`p_update within w_ibs22e
end type

type p_input from wt_listdetail`p_input within w_ibs22e
end type

type p_retrieve from wt_listdetail`p_retrieve within w_ibs22e
end type

type p_clear from wt_listdetail`p_clear within w_ibs22e
end type

type p_copy from wt_listdetail`p_copy within w_ibs22e
end type

type dw_c from wt_listdetail`dw_c within w_ibs22e
string title = "점검대상월@점검대상자"
string dataobject = "dc_dddw_ym"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (THIS, 'dddw | sb_cd', gaa.corp_gr, '', 1, "(out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )
end event

event dw_c::ue_valid;call super::ue_valid;STRING   ls_managedata, ls_sb_cd

ls_sb_cd = dw_c.object.dddw [1]
is_ym = dw_c.object.ym [1]

SELECT  'N'
  INTO  :ls_managedata
FROM    self_check b1
WHERE   corp_gr = :gaa.corp_gr
  AND   sb_cd      = :ls_sb_cd
  AND   ho         = '3'
  AND   check_ym   = :is_ym
  AND   conf_sb_cd is not null;

ls_managedata = SQLCA.getitemstring (1)

IF SQLCA.SQLCode()<>0 THEN   ls_managedata = 'Y'

ib_managedata = (ls_managedata = 'Y')
RETURN TRUE
end event

type btn_update from wt_listdetail`btn_update within w_ibs22e
end type

type st_count from wt_listdetail`st_count within w_ibs22e
end type

type dw_list from wt_listdetail`dw_list within w_ibs22e
integer height = 1084
string dataobject = "d_ibs22e1"
end type

event dw_list::rowfocuschanging_return;RETURN 0
end event

event dw_list::rowfocuschanged_if;RETURN 0
end event

event dw_list::ue_protect;call super::ue_protect;//IF row=0 THEN RETURN

STRING   ls_managedata, ls_sb_cd

ls_sb_cd = dw_c.object.dddw [1]
is_ym = dw_c.object.ym [1]

SELECT  'N'
  INTO  :ls_managedata
FROM    self_check b1
WHERE   corp_gr    = :gaa.corp_gr
  AND   sb_cd      = :ls_sb_cd
  AND   ho         = '3'
  AND   check_ym   = :is_ym
  AND   conf_sb_cd is not null;

ls_managedata = SQLCA.getitemstring (1)

IF SQLCA.SQLCode()<>0 THEN   ls_managedata = 'Y'

ib_managedata = (ls_managedata='Y')

IF NOT ib_managedata OR Object.hangmok_color [row]=12632256 Then        // 준감 승인 또는 '해당없음' 경우 수정불가
   uf_protect (row, ia_protect [2])
Else
   uf_protect (row, ia_protect [1])
End IF
end event

event dw_list::updateend;call super::updateend;// ANSWER_DT (답변일시)가 없는 경우 메시지

LONG  lRow, lm

lRow = 0
FOR  lm = 1  TO  rowcount ()
   IF f_null (dw_list.object.answer_dt [lm]) THEN  lRow ++
NEXT

IF lRow <> 0   Then
   f_messagebox ('I000', '답변 안된 문항이 있습니다. ~r~n~r~n저장하시고 초기화(조회) 버튼으로 재확인 바랍니다.')
End IF
end event

event dw_list::itemchanged_next;call super::itemchanged_next;IF   row=0 THEN RETURN

CHOOSE CASE name
   CASE 'chk1'
      Object.chk2 [row]='0'
      IF Object.chk1 [row]='1'   Then
         Object.answer [row] = 'Y'
         Object.answer_dt [row] = f_sysdate ('')
      End IF
   CASE 'chk2'
      Object.chk1 [row]='0'
      IF Object.chk2 [row]='1'   Then
         Object.answer [row] = 'N'
         Object.answer_dt [row] = f_sysdate ('')
      End IF
END CHOOSE

IF Object.chk1 [row]='0' And Object.chk2 [row]='0' Then
   Object.answer [row] = null_s
   Object.answer_dt [row] = null_dt
End IF

IF f_notnull (Object.ho_next [row]) Then
   LONG  lRow, lm

   STRING   ls_0701 [] = {'0702','0703','0704'}, ls_0711 [] = {'0712','0713','0714','0715'}, ls_0713 [] = {'0714','0715'}

   lRow = FIND ("ho_seq='" + Object.ho_next [row] + "'", row + 1, rowcount ())
   IF (Object.ho_next [row]='0713' And Object.answer [row]='Y') OR (Object.ho_next [row]<>'0713' And Object.answer [row]='N') Then
      Object.chk1 [lRow] = '0'
      Object.chk2 [lRow] = '0'
      Object.answer [lRow] = null_s
      Object.answer_dt [lRow] = f_sysdate ('')
      Object.hangmok_color [lRow] = 12632256       // [해당없음] Light Gray
   Else
      Object.hangmok_color [lRow] = 19737901       // [조건] 만약 ~ 했다면.. 아래항목 색상
      Object.answer_dt [lRow] = null_dt
   End IF

   IF Object.ho_seq [row]='0701' Then
      FOR  lm = 1  TO  3
         lRow = FIND ("ho_seq='" + ls_0701 [lm] + "'", row + 1, rowcount ())
         IF Object.answer [row]='N' Then
            Object.chk1 [lRow] = '0'
            Object.chk2 [lRow] = '0'
            Object.answer [lRow] = null_s
            Object.answer_dt [lRow] = f_sysdate ('')
            Object.hangmok_color [lRow] = 12632256
         Else
            Object.hangmok_color [lRow] = 19737901
            Object.answer_dt [lRow] = null_dt
         End IF
      NEXT
   ElseIF Object.ho_seq [row]='0711'   Then
      FOR  lm = 1  TO  4
         lRow = FIND ("ho_seq='" + ls_0711 [lm] + "'", row + 1, rowcount ())
         IF Object.answer [row]='N' Then
            Object.chk1 [lRow] = '0'
            Object.chk2 [lRow] = '0'
            Object.answer [lRow] = null_s
            Object.answer_dt [lRow] = f_sysdate ('')
            Object.hangmok_color [lRow] = 12632256
         Else
            Object.hangmok_color [lRow] = 19737901
            Object.answer_dt [lRow] = null_dt
         End IF
      NEXT
   ElseIF Object.ho_seq [row]='0713'   Then
      FOR  lm = 1  TO  2
         lRow = FIND ("ho_seq='" + ls_0713 [lm] + "'", row + 1, rowcount ())
         IF Object.answer [row]='Y' Then
            Object.chk1 [lRow] = '0'
            Object.chk2 [lRow] = '0'
            Object.answer [lRow] = null_s
            Object.answer_dt [lRow] = f_sysdate ('')
            Object.hangmok_color [lRow] = 12632256
         Else
            Object.hangmok_color [lRow] = 19737901
            Object.answer_dt [lRow] = null_dt
         End IF
      NEXT
   End IF
End IF

lRow = 0
FOR  lm = 1  TO  rowcount ()
   IF f_null (dw_list.object.answer_dt [lm]) THEN lRow ++
NEXT

IF lRow=0   Then
   dw_detail.object.answer [1] = 'Y'
   dw_detail.object.answer_dt [1] = f_sysdate ('')
Else
   dw_detail.object.answer [1] = null_s
   dw_detail.object.answer_dt [1] = null_dt
End IF
end event

type dw_detail from wt_listdetail`dw_detail within w_ibs22e
integer y = 2360
integer height = 344
string title = "진단완료확인"
string dataobject = "d_ibs22e2"
boolean hscrollbar = false
boolean vscrollbar = false
boolean livescroll = false
boolean ibsetlist4subbtn = false
end type

event dw_detail::itemchanged;call super::itemchanged;IF  AncestorReturnValue=1 THEN RETURN 1

// 클릭시 dw_list에서 점검 항목수가 모두 완료되어야 한다. (조건 추가)
IF dwo.name='answer' Then
   IF data='Y' THEN
      Object.answer_dt [row] = f_sysdate ('')
   ELSE
      Object.answer_dt [row] = null_dt
   End IF
End IF
end event

event dw_detail::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (this, 'sb_cd', gaa.corp_gr, '', 1, '')
end event

type st_move from wt_listdetail`st_move within w_ibs22e
boolean visible = false
integer y = 2332
boolean enabled = false
end type

