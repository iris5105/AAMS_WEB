forward
global type w_ibs23b from wt_list
end type
type mle_1 from u_mle within w_ibs23b
end type
type dw_1 from u_dw within w_ibs23b
end type
end forward

global type w_ibs23b from wt_list
boolean eb_direct_retrieve = true
integer ii_dddw_width = 450
mle_1 mle_1
dw_1 dw_1
end type
global w_ibs23b w_ibs23b

type variables
BOOLEAN  lb_leader=FALSE

STRING   is_leader='1', is_rep_jc, is_user_id, is_user_nm, is_login
STRING   is_ym, ls_dept_cd
STRING   ia_lookup [] = {'EQ100|EQ110','EQ100|EQ120','MA100|MA110'}
end variables

on w_ibs23b.create
int iCurrent
call super::create
this.mle_1=create mle_1
this.dw_1=create dw_1
iCurrent=UpperBound(this.Control)
this.Control[iCurrent+1]=this.mle_1
this.Control[iCurrent+2]=this.dw_1
end on

on w_ibs23b.destroy
call super::destroy
destroy(this.mle_1)
destroy(this.dw_1)
end on

event wue_retrieve;call super::wue_retrieve;dw_list.retrieve (gaa.corp_gr, dw_c.object.bs_cd [1], dw_c.object.ym [1])
end event

event wue_update;IF  dw_List.AcceptText ()=-1 OR dw_1.accepttext ()=-1  Then
   f_messageBox ('W006', '')
   RETURN -1
End IF

IF EVENT ue_wpage_modified () Then
   IF uf_updateCommit (dw_1, dw_List)=-1 THEN RETURN -1
End IF
RETURN 1
end event

event ue_wpage_modified;IF dw_List.uf_isModified () OR dw_1.uf_isModified ()  THEN RETURN TRUE
RETURN FALSE
end event

event wue_clear;call super::wue_clear;mle_1.text = ''
mle_1.enabled = FALSE
dw_1.uf_reset()
end event

event resize;call super::resize;dw_list.height = height - dw_list.y - mle_1.height - dw_1.height - 185 - 60
mle_1.y = dw_list.y + dw_list.height + 30
mle_1.width = dw_list.width
dw_1.y = mle_1.y + mle_1.height + 30
dw_1.width = dw_list.width
end event

event open;call super::open;dw_1.settransobject (SQLCA)
end event

event wue_lastopen;call super::wue_lastopen;STRING ls_bs_nm, ls_bs_cd, ls_dddw='', ls_rep_list, la_rep_list[]

LONG  ll

// 최근 생성된 자료
SELECT  max (check_ym)
  INTO  :is_ym
FROM   ic_check t1;

is_ym = SQLCA.getitemstring (1)

//유저 초기값 세팅
is_login   = gaa.login
is_user_id = gnv_vari.is_user_id
is_user_nm = gnv_vari.is_user_nm

dw_c.object.ym [1] = is_ym
dw_c.object.dddw [1] = is_user_id
IF PosA ('221,256,admin',is_user_id)=0 THEN f_setprotect (dw_c, NOT false, {'dddw'})

ls_dept_cd = gnv_vari.is_dept_cd
SELECT  sebu_cd_nm
  INTO  :ls_rep_list
FROM    szx1gr
WHERE   gr_cd = 'CHECK_IN'
  AND   sebu_cd = :ls_dept_cd
  AND   seccode = '조회';

ls_rep_list = SQLCA.getitemstring (1)

is_rep_jc = '0'
f_get_array (ls_rep_list, ',', la_rep_list)
FOR  ll = 1  TO  upperbound (la_rep_list)
   IF la_rep_list [ll]=is_user_id   Then
      is_rep_jc = '2'
      EXIT
   End IF
NEXT

IF is_rep_jc<>'2' Then
   SELECT  DISTINCT bs_cd
         , dept_knm
     INTO  :ls_bs_cd
         , :ls_bs_nm
   FROM    ic_check t1
         , prt0bs t2
   WHERE   t1.check_ym = :is_ym
     AND   t2.dept_cd  = :ls_dept_cd
     AND   (t2.dept_cd != 'RM100' and (t2.dept_parent = t1.bs_cd or t2.dept_cd = t1.bs_cd)
            or (t2.dept_cd = 'RM100' and t2.dept_cd = t1.bs_cd));

	ls_bs_cd = SQLCA.getitemstring (1)
	ls_bs_nm = SQLCA.getitemstring (2)

   f_dddwctl (dw_c, 'bs_cd | dual', gaa.corp_gr, ls_bs_cd + ',' + ls_bs_nm + ',', 1, '')
   dw_c.object.bs_cd [1] = ls_bs_cd
   f_setprotect (dw_c, NOT false, {'bs_cd'})
Else
   FOR  ll = 1  TO  upperbound (ia_lookup)
      IF MID(ia_lookup [ll], 1, POS (ia_lookup [ll], '|') - 1)=ls_dept_cd  Then
         ls_bs_cd = MID(ia_lookup [ll], POS (ia_lookup [ll], '|') + 1)

         SELECT  dept_knm
           INTO  :ls_bs_nm
         FROM    prt0bs
         WHERE   dept_cd = :ls_bs_cd;

			ls_bs_nm = SQLCA.getitemstring (1)

         IF f_notnull (ls_dddw) THEN ls_dddw += ',' ELSE dw_c.object.bs_cd [1] = ls_bs_cd
         ls_dddw += ls_bs_cd + ',' + ls_bs_nm + ','
      End IF
   NEXT

   f_dddwctl (dw_c, 'bs_cd | dual', gaa.corp_gr, ls_dddw, 1, '')
   f_setprotect (dw_c, NOT true, {'bs_cd'})
End IF

ls_dept_cd = dw_c.object.bs_cd[1]
end event

type lb_dirlist from wt_list`lb_dirlist within w_ibs23b
end type

type ln_templeft from wt_list`ln_templeft within w_ibs23b
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs23b
end type

type ln_temptop from wt_list`ln_temptop within w_ibs23b
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs23b
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs23b
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs23b
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs23b
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs23b
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs23b
end type

type ln_tempright from wt_list`ln_tempright within w_ibs23b
end type

type uo_navi from wt_list`uo_navi within w_ibs23b
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs23b
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs23b
end type

type p_close from wt_list`p_close within w_ibs23b
end type

type p_excel from wt_list`p_excel within w_ibs23b
end type

type p_print from wt_list`p_print within w_ibs23b
end type

type p_delete from wt_list`p_delete within w_ibs23b
end type

type p_update from wt_list`p_update within w_ibs23b
end type

type p_input from wt_list`p_input within w_ibs23b
end type

type p_retrieve from wt_list`p_retrieve within w_ibs23b
end type

event p_retrieve::clicked;call super::clicked;mle_1.enabled = TRUE
end event

type p_clear from wt_list`p_clear within w_ibs23b
end type

type p_copy from wt_list`p_copy within w_ibs23b
end type

type dw_c from wt_list`dw_c within w_ibs23b
string title = "영업년월@점검자@dsa@dsa"
string dataobject = "d_ibs23b_c"
end type

event dw_c::ue_valid;call super::ue_valid;STRING   ls_managedata

IF is_rep_jc<>'2' Then
   SELECT  'N'
     INTO  :ls_managedata
   FROM    ic_check t1
         , prt0bs t2
   WHERE   t1.check_ym = :is_ym
     AND   t2.dept_cd  = :ls_dept_cd
     AND   t1.conf_sb_cd is not null
     AND   (t2.dept_parent = t1.bs_cd or t2.dept_cd = t1.bs_cd);

	ls_managedata = SQLCA.getitemstring (1)

   IF SQLCA.SQLCode()<>0 THEN ls_managedata = 'Y'
   ib_managedata = (ls_managedata = 'Y')
Else
   ib_managedata = FALSE
End IF

IF ib_managedata=FALSE Then
   is_leader='0'
   mle_1.displayonly = TRUE
Else
   is_leader='1'
   mle_1.displayonly = FALSE
End IF
RETURN TRUE
end event

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (THIS, 'dddw | sb_cd', gaa.corp_gr, '', 1, "(out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )
end event

event dw_c::itemchanged_next;call super::itemchanged_next;IF row=0   THEN RETURN

STRING   ls_bs_nm, ls_bs_cd, ls_dddw='', ls_rep_list, la_rep_list []

LONG  ll

IF name='dddw' Then
   // 부서 재등록
   is_user_id = dw_c.object.dddw [1]
   is_ym = dw_c.object.ym [1]

   SELECT   bs_cd
          , sb_nm
     INTO  :ls_dept_cd
         , :is_user_nm
   FROM    prm0sa
   WHERE   corp_gr = :gaa.corp_gr
	  AND   sb_cd = :is_user_id;

	ls_dept_cd = SQLCA.getitemstring (1)
	is_user_nm = SQLCA.getitemstring (2)

   SELECT  sebu_cd_nm
     INTO  :ls_rep_list
   FROM    szx1gr
   WHERE   gr_cd = 'CHECK_IN'
     AND   sebu_cd = :ls_dept_cd
     AND   seccode = '조회';

	ls_rep_list = SQLCA.getitemstring (1)

   is_rep_jc = '0'
   f_get_array (ls_rep_list, ',', la_rep_list)
   FOR  ll = 1  TO  upperbound (la_rep_list)
      IF la_rep_list [ll]=is_user_id   Then
         is_rep_jc = '2'
         EXIT
      End IF
   NEXT

   IF is_rep_jc<>'2' Then
      SELECT  DISTINCT bs_cd
            , dept_knm
        INTO  :ls_bs_cd
            , :ls_bs_nm
      FROM    ic_check t1
            , prt0bs t2
      WHERE   t1.check_ym = :is_ym
        AND   t2.dept_cd  = :ls_dept_cd
        AND   (t2.dept_cd != 'RM100' and (t2.dept_parent = t1.bs_cd or t2.dept_cd = t1.bs_cd)
               or (t2.dept_cd = 'RM100' and t2.dept_cd = t1.bs_cd));

		ls_bs_cd = SQLCA.getitemstring (1)
		ls_bs_nm = SQLCA.getitemstring (2)

      f_dddwctl (dw_c, 'bs_cd | dual', gaa.corp_gr, ls_bs_cd + ',' + ls_bs_nm + ',', 1, '')
      dw_c.object.bs_cd [1] = ls_bs_cd
      f_setprotect (dw_c, NOT false, {'bs_cd'})
   Else
      FOR  ll = 1  TO  upperbound (ia_lookup)
         IF MID(ia_lookup [ll], 1, POS (ia_lookup [ll], '|') - 1)=ls_dept_cd  Then
            ls_bs_cd = MID(ia_lookup [ll], POS (ia_lookup [ll], '|') + 1)

            SELECT  dept_knm
              INTO  :ls_bs_nm
            FROM    prt0bs
            WHERE   dept_cd = :ls_bs_cd;

				ls_bs_nm = SQLCA.getitemstring (1)

            IF f_notnull (ls_dddw) THEN ls_dddw += ',' ELSE dw_c.object.bs_cd [1] = ls_bs_cd
            ls_dddw += ls_bs_cd + ',' + ls_bs_nm + ','
         End IF
      NEXT

      f_dddwctl (dw_c, 'bs_cd | dual', gaa.corp_gr, ls_dddw, 1, '')
      f_setprotect (dw_c, NOT true, {'bs_cd'})
   End IF

   ls_dept_cd = dw_c.object.bs_cd[1]
End IF
end event

type btn_update from wt_list`btn_update within w_ibs23b
end type

type st_count from wt_list`st_count within w_ibs23b
end type

type dw_list from wt_list`dw_list within w_ibs23b
integer height = 1784
string dataobject = "d_ibs23b"
boolean eb_new_false = true
boolean eb_copy_false = true
boolean eb_delete_false = true
boolean eb_null_line = false
end type

event dw_list::buttonup;call super::buttonup;IF row=0 THEN RETURN

// 상황 1
// 데이터 입력중 첨부파일을 실행할 때
// >> DB에 저장되어있지 않음.
//    >> 작업 후 저장을 안하면 파일관련데이터 사라짐

// 상황 2
// 데이터 입력 후 첨부파일을 실행할 때
// >> 자료는 가져오지만 따로 저장하지 않으면 개수가 맞지않음
//    >> 1번 상황때문에 바로 저장은 일단 보류
IF dwo.name = 'p_file'  Then
   str_parameter  sp

   STRING   ls_key

   IF f_null (dw_list.object.file_key [row]) Then
      ls_key = string (f_sysdate (''), 'yyyymmddhhmiss') + is_login
      dw_list.object.file_key [row] = ls_key
   End IF

   sp.str [1] = dw_list.object.file_key [row]
   IF f_null (dw_list.object.conf_ymd [row]) And ib_managedata Then
      sp.str [2] = '11111'
   Else
      sp.str [2] = '00111'
   End IF

   openwithparm (w_file_manage, sp)

   IF f_notnull(message.stringparm) Then
      dw_list.object.file_count [row] = long (message.stringparm)
   End IF

   post event wue_update()
End IF
end event

event dw_list::rowfocuschanged_if;call super::rowfocuschanged_if;iRow = currentrow

mle_1.text = dw_list.object.answer_detail [iRow]

RETURN 0
end event

event dw_list::itemchanged_next;call super::itemchanged_next;IF row=0   THEN RETURN

STRING   ls_chk

LONG  ll

CHOOSE CASE name
   CASE 'chk_y'
      dw_list.object.chk_n [row]='0'
      dw_list.object.chk_c [row]='0'
      IF dw_list.object.chk_y [row]='1'   Then
         dw_list.object.answer [row] = 'Y'
         dw_list.object.answer_dt [row] = f_sysdate ('')
         dw_list.object.sb_cd [row] = is_user_id
         dw_list.object.sb_nm [row] = is_user_nm
      End IF

   CASE 'chk_n'
      dw_list.object.chk_y [row]='0'
      dw_list.object.chk_c [row]='0'
      IF dw_list.object.chk_n [row]='1'   Then
         dw_list.object.answer [row] = 'N'
         dw_list.object.answer_dt [row] = f_sysdate ('')
         dw_list.object.sb_cd [row] = is_user_id
         dw_list.object.sb_nm [row] = is_user_nm
         mle_1.post setfocus()
      End IF

   CASE 'chk_c'
      dw_list.object.chk_y [row]='0'
      dw_list.object.chk_n [row]='0'
      IF dw_list.object.chk_c [row]='1'   Then
         dw_list.object.answer [row] = 'C'
         dw_list.object.answer_dt [row] = f_sysdate ('')
         dw_list.object.sb_cd [row] = is_user_id
         dw_list.object.sb_nm [row] = is_user_nm
      End IF
END CHOOSE

IF dw_list.object.chk_y [row]='0' And dw_list.object.chk_n [row]='0' And dw_list.object.chk_c [row]='0'  Then
   dw_list.object.answer [row] = null_s
   dw_list.object.answer_dt [row] = null_dt
   dw_list.object.sb_cd [row] = null_s
   dw_list.object.sb_nm [row] = null_s
End IF

IF dw_1.rowcount()>0 Then
   dw_1.object.answer [1] = null_s
   dw_1.object.answer_dt [1] = null_dt
End IF

IF lb_leader   Then
   ls_chk='Y'
   FOR  ll = 1  TO  dw_list.rowcount()
      IF f_null (dw_list.object.answer [ll]) Then
         ls_chk='N'
         EXIT
      End IF
   NEXT

   IF ls_chk='Y'  Then
      is_leader = '1'
      dw_1.object.leader [1] = '1'
   Else
      is_leader = '0'
      dw_1.object.leader [1] = '0'
      dw_1.object.answer [1] = null_s
      dw_1.object.answer_dt [1] = null_dt
   End IF
End IF
end event

event dw_list::retrieveend;call super::retrieveend;LONG  ll

STRING   ls_cf_list, ls_bs_cd, la_cf_list []

lb_leader = FALSE
IF rowcount>0  Then
   // 첫번째로우로 부서찾기
   ls_bs_cd = dw_list.object.bs_cd [1]

   SELECT  sebu_cd_nm
     INTO  :ls_cf_list
   FROM    szx1gr
   WHERE   gr_cd = 'CHECK_IN'
     AND   sebu_cd = :ls_bs_cd
     AND   seccode = '확인';

	ls_cf_list = SQLCA.getitemstring (1)

   f_get_array (ls_cf_list, ',', la_cf_list)

   FOR  ll = 1  TO  upperbound (la_cf_list)
      IF la_cf_list [ll] = is_user_id  Then
         lb_leader = TRUE
         EXIT
      End IF
   NEXT
End IF

IF NOT lb_leader THEN is_leader='0'

IF rowcount>0 And is_leader='1'  Then
   FOR  ll = 1  TO  rowcount
      IF f_null (Object.answer [ll])   Then
         is_leader='0'
         EXIT
      End IF
   NEXT
End IF

IF rowcount>0  Then
   dw_1.retrieve (gaa.corp_gr, dw_list.object.bs_cd [1], dw_c.object.ym [1], is_leader)
Else
   dw_1.retrieve (gaa.corp_gr, '', dw_c.object.ym [1], is_leader)
End IF
end event

type mle_1 from u_mle within w_ibs23b
integer x = 50
integer y = 2152
integer width = 5381
integer height = 248
integer taborder = 40
boolean bringtotop = true
string text = "답변 상세내역"
boolean scaletoright = true
end type

event modified;call super::modified;dw_list.object.answer_detail [iRow] = TEXT
end event

event getfocus;call super::getfocus;IF dw_list.rowcount()>0 Then
   IF dw_list.object.answer [iRow]='N' And f_null (text) Then
      text = '[사유] '
      selecttext (6,0)
   End IF
End IF
end event

type dw_1 from u_dw within w_ibs23b
integer x = 50
integer y = 2420
integer width = 5381
integer height = 284
integer taborder = 30
string dataobject = "d_ibs23b_2"
boolean scaletoright = true
boolean ibdesign4cond = true
end type

event ue_insertstart;call super::ue_insertstart;// 해당부서 확인자로 세팅
STRING   ls_sb_cd, ls_bs_nm, ls_jc_nm, ls_sb_nm

SELECT  sebu_cd_nm
  INTO  :ls_sb_cd
FROM    szx1gr
WHERE   gr_cd = 'CHECK_IN'
  AND   sebu_cd = :ls_dept_cd
  AND   seccode = '확인';

ls_sb_cd = SQLCA.getitemstring (1)

SELECT  f_bs_nm (corp_gr, bs_cd)
      , rep_jc
      , f_sb_nm (corp_gr, sb_cd)
  INTO  :ls_bs_nm
      , :ls_jc_nm
      , :ls_sb_nm
FROM    prm0sa
WHERE   corp_gr = :gaa.corp_gr
  AND   sb_cd = :ls_sb_cd;

ls_bs_nm = SQLCA.getitemstring (1)
ls_jc_nm = SQLCA.getitemstring (2)
ls_sb_nm = SQLCA.getitemstring (3)

uf_setcolumn ('leader', is_leader)
uf_setcolumn ('bs_nm', ls_bs_nm)
uf_setcolumn ('jc_nm', ls_jc_nm)
uf_setcolumn ('sb_nm', ls_sb_nm)
uf_setcolumn ('bs_cd', ls_dept_cd)
uf_setcolumn ('sb_cd', ls_sb_cd)
uf_setcolumn ('check_ym', dw_c.object.ym [1])
uf_setcolumn ('start_ym', dw_c.object.ym [1])
uf_setcolumn ('gr', '99')
uf_setcolumn ('gr_seq', '9999')
uf_setcolumn ('leader', is_leader)

RETURN 0
end event

event retrieveend;call super::retrieveend;uf_retrieveend ('', rowcount, eb_null_line)
end event

event itemchanged_next;call super::itemchanged_next;IF row=0   THEN RETURN

STRING   ls_bs_nm, ls_jc_nm, ls_sb_nm

IF name='answer'  Then
   IF Object.answer [1]='Y'   Then
      Object.answer_dt [1] = f_sysdate ('')

      SELECT  f_bs_nm (corp_gr, bs_cd)
            , rep_jc
            , f_sb_nm (corp_gr, sb_cd)
        INTO  :ls_bs_nm
            , :ls_jc_nm
            , :ls_sb_nm
      FROM    prm0sa
      WHERE   corp_gr = :gaa.corp_gr
		and sb_cd = :is_user_id;

		ls_bs_nm = SQLCA.getitemstring (1)
		ls_jc_nm = SQLCA.getitemstring (2)
		ls_sb_nm = SQLCA.getitemstring (3)

      Object.sb_cd [1] = is_user_id
      Object.bs_nm [1] = ls_bs_nm
      Object.jc_nm [1] = ls_jc_nm
      Object.sb_nm [1] = ls_sb_nm
   Else
      Object.answer [1] = null_s
      Object.answer_dt [1] = null_dt
      setitemstatus (1, 0, primary!, notmodified!)
   End IF
End IF
end event

