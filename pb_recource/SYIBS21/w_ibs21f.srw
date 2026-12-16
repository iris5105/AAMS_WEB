forward
global type w_ibs21f from wt_list
end type
end forward

global type w_ibs21f from wt_list
integer ii_dddw_width = 450
end type
global w_ibs21f w_ibs21f

type variables
DateTime idt_f, idt_t, idt_fymd
end variables

event wue_lastopen;call super::wue_lastopen;idt_f = idt_workdate
idt_t = idt_workdate
dw_c.object.fr_ym [1] = string (f_sysdate ('yyyy'), 'yyyymm')
dw_c.object.to_ym [1] = string (f_sysdate(''), 'yyyymm')
//dw_c.object.dddw [1]  = gnv_vari.is_user_id
dw_c.object.dddw [1]  = '256'

// 수정권한 : 운용역은 1개월 전, 비운용역은 3개월 전부터 매매내역 수정이 가능
SELECT  CASE WHEN self_check_jugi = '1' THEN ADD_MONTHS(TRUNC(now (),'MM'), -1)
                                        ELSE ADD_MONTHS(TRUNC(now (),'MM'), -3) END
  INTO  :idt_fymd
FROM    prm0sa
WHERE   corp_gr = :gaa.corp_gr
  AND   sb_cd   = :gnv_vari.is_user_id;

idt_fymd = SQLCA.getitemdatetime (1)

// 311김범수, 334심주희 (준감대행)
IF PosA ('221,256,311,334,admin',gnv_vari.is_user_id)=0 THEN f_setprotect (dw_c, NOT FALSE, {'dddw'})
end event

event wue_retrieve;call super::wue_retrieve;dw_list.retrieve (gaa.corp_gr, dw_c.object.fr_ym [1], dw_c.object.to_ym [1], dw_c.object.dddw [1])
end event

on w_ibs21f.create
int iCurrent
call super::create
end on

on w_ibs21f.destroy
call super::destroy
end on

event wue_update;call super::wue_update;IF   AncestorReturnValue=1   Then
   STRING   ls_msg, ls_sr_err_msg, la_args[]

   ls_msg = SPACE (200)
   // 저장시 잔고생성 sr_jango_exec (idt_f, idt_t, 사번, ls_msg)
	la_args[1] = string (idt_f, 'yyyy.mm.dd')
	la_args[2] = string (idt_t, 'yyyy.mm.dd')
	la_args[3] = dw_c.object.dddw[1]
	la_args[4] = 'ref'
	SQLCA.SP_CALL( THIS, 'SR_JANGO_EXEC ( ?, ?, ?, ? )', la_args[], ls_sr_err_msg )
	ls_msg     = f_nvl (SQLCA.getitemplsql (1), 'N')
   IF SQLCA.SQLCode()=-1  Then
      f_messagebox ("ORA0", "") //서버의 물리적 오류 입니다.
      rollbackJ()
      RETURN -1
   End IF
   IF ls_msg<>'Y' Then
      f_messageBox ('ERR', ls_msg)
   Else
      idt_f = idt_workdate
      idt_t = idt_workdate
   End IF
End IF
RETURN AncestorReturnValue
end event

type lb_dirlist from wt_list`lb_dirlist within w_ibs21f
end type

type ln_templeft from wt_list`ln_templeft within w_ibs21f
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs21f
end type

type ln_temptop from wt_list`ln_temptop within w_ibs21f
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs21f
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs21f
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs21f
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs21f
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs21f
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs21f
end type

type ln_tempright from wt_list`ln_tempright within w_ibs21f
end type

type uo_navi from wt_list`uo_navi within w_ibs21f
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs21f
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs21f
end type

type p_close from wt_list`p_close within w_ibs21f
end type

type p_excel from wt_list`p_excel within w_ibs21f
end type

type p_print from wt_list`p_print within w_ibs21f
end type

type p_delete from wt_list`p_delete within w_ibs21f
end type

type p_update from wt_list`p_update within w_ibs21f
end type

type p_input from wt_list`p_input within w_ibs21f
end type

type p_retrieve from wt_list`p_retrieve within w_ibs21f
end type

type p_clear from wt_list`p_clear within w_ibs21f
end type

type p_copy from wt_list`p_copy within w_ibs21f
end type

type dw_c from wt_list`dw_c within w_ibs21f
string tag = "제출대상구간(전분기 또는 전월) 매매내역 등록"
string title = "대상구간@등록사원"
string dataobject = "dc_ftmm_dddw2"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw', gaa.corp_gr, '%,전체,', 3, "(out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )
end event

type btn_update from wt_list`btn_update within w_ibs21f
end type

type st_count from wt_list`st_count within w_ibs21f
end type

type dw_list from wt_list`dw_list within w_ibs21f
integer height = 2356
string dataobject = "d_ibs21f1"
boolean eb_copy_false = true
end type

event dw_list::itemchanged;call super::itemchanged;IF AncestorReturnVALUE=1 THEN RETURN 1

STRING   ls_sangp_gb, ls_jm_cd

CHOOSE CASE dwo.name
   CASE 'xx_jm_cd'
      Object.jm_nm [row] = data
      ls_sangp_gb = Object.sangp_gb [row]

      SELECT  jm_cd
        INTO  :ls_jm_cd
      FROM    comp4ma_jm ta
      WHERE   ta.corp_gr  = :gaa.corp_gr
		  AND   ta.sangp_gb = :ls_sangp_gb
        AND   ta.jm_nm    = :data;
		
		ls_jm_cd = SQLCA.getitemstring (1)

      IF SQLCA.SQLCode()<>0  Then
         SELECT  :ls_sangp_gb || TRIM (to_char (nvl(max(substr (jm_cd,2,5)),0) + 1))
           INTO  :ls_jm_cd
         FROM    comp4ma_jm ta
         WHERE   ta.corp_gr  = :gaa.corp_gr
		     AND   ta.jm_cd    Between  :ls_sangp_gb||'00000' And :ls_sangp_gb||'99999'
           AND   ta.sangp_gb = :ls_sangp_gb;

			ls_jm_cd = SQLCA.getitemstring (1)

         INSERT INTO  comp4ma_jm
         VALUES ( :gaa.corp_gr
			       , :ls_sangp_gb                               /* _1: */
                , 'KRW'                                      /* _2: */
                , :ls_jm_cd                                  /* _3: */
                , :data                                      /* _4: */
                , NULL                                       /* _5: */
                );
         commitJ()
      End IF
      Object.jm_cd [row] = ls_jm_cd
   CASE 'jusu'
      Object.aek [row] = f_num (Object.danga [row]) * dec (data)
      IF Object.meme_gb [row]='J1' THEN
         Object.gyul_aek [row] = f_num (Object.aek [row]) + f_num (Object.susu [row]) + f_num (Object.tax [row])
      Else
         Object.gyul_aek [row] = f_num (Object.aek [row]) - f_num (Object.susu [row]) - f_num (Object.tax [row])
      End IF
   CASE 'danga'
      Object.aek [row] = f_num (Object.jusu [row]) * dec (data)
      IF Object.meme_gb [row]='J1' THEN
         Object.gyul_aek [row] = f_num (Object.aek [row]) + f_num (Object.susu [row]) + f_num (Object.tax [row])
      Else
         Object.gyul_aek [row] = f_num (Object.aek [row]) - f_num (Object.susu [row]) - f_num (Object.tax [row])
      End IF
   CASE 'susu'
      IF Object.meme_gb [row]='J1' THEN
         Object.gyul_aek [row] = f_num (Object.aek [row]) + dec (data) + f_num (Object.tax [row])
      Else
         Object.gyul_aek [row] = f_num (Object.aek [row]) - dec (data) - f_num (Object.tax [row])
      End IF
   CASE 'tax'
      IF Object.meme_gb [row]='J1' THEN
         Object.gyul_aek [row] = f_num (Object.aek [row]) + f_num (Object.susu [row]) + dec (data)
      Else
         Object.gyul_aek [row] = f_num (Object.aek [row]) - f_num (Object.susu [row]) - dec (data)
      End IF
END CHOOSE
// 잔고생성시 시작일자~현재까지 생성
IF idt_f>Object.tr_ymd [row] THEN idt_f = Object.tr_ymd [row]
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (THIS, 'meme_gb',  gaa.corp_gr, '', 1, "sebu_cd in ('J1','J2','K1','K2','Z0')")
F_DDDWCTL  (THIS, 'sangp_gb',  gaa.corp_gr, '', 1, "sebu_cd < 'C'")    // 예금 등 제외
F_DDDWCTL  (THIS, 'relation',  gaa.corp_gr, '', 1, '')
F_DDDWCTL  (THIS, 'tr_co_cd',  gaa.corp_gr, '', 1, '')
end event

event dw_list::ue_insertstart;call super::ue_insertstart;uf_setColumn ('sb_cd', dw_c.object.dddw [1])
uf_setColumn ('p_visible', '1')
uf_SetColumn ('seq', '1')

RETURN 0
end event

event dw_list::ue_protect;call super::ue_protect;// 수정권한 (운용역 1개월전, 비운용역 3개월전 수정가능)
IF PosA ('admin,221,256',gnv_vari.is_user_id)>0 OR Object.tr_ymd [row]>=idt_fymd OR GetItemStatus (row, 0, Primary!)=New! OR GetItemStatus (row, 0, Primary!)=NewModified! Then
   uf_protect (row, ia_protect [1])
Else
   uf_protect (row, ia_protect [2])
End IF
end event

event dw_list::ue_setcodesearch;call super::ue_setcodesearch;CHOOSE CASE   GetColumnName()
   CASE 'sajun_ymd'
      rs_where = "ymd>'" + string (f_add_months (Object.tr_ymd [row], -1, null_dt),'yyyy.mm.dd') + "' and sb_cd='" + dw_c.object.dddw [1] + "' order by 1,6"
   CASE 'jm_cd'
      IF LEFT (Object.meme_gb [row],1)='J'   Then
         CHOOSE CASE Object.sangp_gb [row]
            CASE '1'
               RETURN 10
            CASE 'B'
               rs_where = "regexp_like (종목코드,'^[K][R][1236]') And 종목명 is not null"
               RETURN 11
            CASE '6'
               rs_where = "유효종료일자 > '" + string (Object.tr_ymd [row],'yyyy.mm.dd') + "'"
               RETURN 12
            CASE '9'
               RETURN 9
            CASE ELSE
               rs_where = "sangp_gb='" + Object.sangp_gb [row] + "'"
         END CHOOSE
      Else
         rs_where = "t1.sangp_gb = '" + f_nvl (Object.sangp_gb [row],'') + "' and t1.ymd = '" + string (Object.tr_ymd [row],'yyyy.mm.dd') + "' and t1.sb_cd = '" + Object.sb_cd [row] + "' and t1.geajwa_no = '" + f_nvl (Object.geajwa_no [row],'') + "' order by 1,3"
         RETURN 21
      End IF
   CASE 'geajwa_no'
      // 계좌폐쇄일까지 거래등록이 가능해야 함     2020.07.30  준감요청
      IF f_null (Object.tr_ymd [row])  Then
         f_messageBox ('INFO','매매일자 또는 결제일자 등록 후 조회바랍니다.')
         RETURN 0
      ELSE
         rs_where = "t1.sb_cd='" + dw_c.object.dddw [1] + "' and t1.conf_ymd IS NOT NULL and NVL(t1.close_ymd,sysdate) >='" + string (Object.tr_ymd [row],'yyyy.mm.dd') + "'"
      END IF
END CHOOSE
RETURN 1 // 순번
end event

event dw_list::itemchanged_next;call super::itemchanged_next;LONG ll, lseq = 0

DateTime ldt, ldt_f_value

CHOOSE CASE name
   CASE 'tr_ymd'  // 사전승인일 있는 경우 체크
      ldt = Object.tr_ymd [row]
      FOR  ll = 1  TO  rowcount ()
         IF Object.tr_ymd [ll]=ldt And ll<>row THEN lseq = MAX (lseq,Object.seq [ll])
      NEXT
      Object.seq [row] = lseq + 1

//    IF ldt>=SQLCA.f_open_ymd (datetime (date (Object.sajun_ymd [row])), '+2')  Then
//       Object.bigo [row] = '사전승인일 초과'
//    Else
//       Object.bigo [row] = null_s
//    End IF
   CASE 'gyul_ymd'
      ldt = Object.gyul_ymd [row]

		SELECT F_OPEN_YMD( F_OPEN_YMD( :ldt, '-1' ), '-1' )
		  INTO :ldt_f_value
		FROM   DUAL;
		ldt_f_value = SQLCA.getitemdatetime (1)

      Object.tr_ymd [row] = ldt_f_value
      ldt = Object.tr_ymd [row]
      FOR  ll = 1  TO  rowcount ()
         IF Object.tr_ymd [ll]=ldt And ll<>row THEN lseq = MAX (lseq,Object.seq [ll])
      NEXT
      Object.seq [row] = lseq + 1
//    IF Object.tr_ymd [row]>=SQLCA.f_open_ymd (datetime (date (Object.sajun_ymd [row])), '+2') Then
//       Object.bigo [row] = '사전승인일 초과'
//    Else
//       Object.bigo [row] = null_s
//    End IF
END CHOOSE
IF idt_f>Object.tr_ymd [row] THEN idt_f = Object.tr_ymd [row]
end event

event dw_list::buttonup;STRING   ls_ret, la_column [], ls_type

INT   li_ret, li_col = 2, ll, lm, ll_row, lseq

Datetime ldt

str_parameter  sp, sp_rows

IF dwo.name='p_xx_jm_cd' And row>0  Then
   setcolumn (MID (string (dwo.name),6))

   sp.str [1] = Object.sangp_gb [row]
   sp.str [2] = Object.sb_cd [row]
   sp.str [3] = Object.geajwa_no [row]
   sp.str [4] = Object.meme_gb [row]
   sp.str [5] = 'ibs21f'
   sp.dt [1] = Object.tr_ymd [row]

   openwithparm (w_ibs20f_popup, sp)

   sp_rows = message.powerobjectparm
   IF isvalid (sp_rows) Then
      IF upperbound (sp_rows.long)=0 THEN RETURN
      IF sp_rows.long [1]>0   Then
         //첫줄은 그대로 입력
         //복수행은 신규입력
         FOR  ll = 1  TO  sp_rows.long [1]
            ll_row = row + ll - 1
            IF ll>1  THEN rowscopy (row, row, primary!, dw_list, ll_row, primary!)

            // 처음 한번은 컬럼명
            // 두번째부터 컬럼데이터
            FOR  lm = 1  TO  sp_rows.long [2]
               uf_setitem (ll_row, sp_rows.str [lm], sp_rows.str [ll * (sp_rows.long [2]) + lm])
            NEXT

            IF f_notnull (Object.tr_ymd [ll_row])  Then
               ldt = Object.tr_ymd [ll_row]
               FOR  lm = 1  TO  rowcount ()
                  IF Object.tr_ymd [lm]=ldt And lm<>ll_row THEN lseq = MAX (lseq,Object.seq [lm])
               NEXT
               Object.seq [ll_row] = lseq + 1
            End IF
         NEXT
      End IF
   End IF
Else
   call super::buttonup
End IF
end event

event dw_list::rbuttondown;STRING   ls_protect, ls_ret

str_parameter  sp, sp_rows

LONG  ll, ll_row, lm, lseq

Datetime ldt

IF dwo.name='jm_cd' And row>0 Then
   ls_protect = dwo.Protect
   IF isNumber (ls_protect)=FALSE THEN ls_protect = describe ("Evaluate(~""+RightA(ls_protect, LenA(ls_protect)-PosA(ls_protect,"~t"))+", "+string (row)+")")
   uf_setrow (row, FALSE)
   IF ls_protect='0' And (dec (dwo.TabSequence)>0) Then
      SetColumn (string (dwo.name))

      sp.str [1] = Object.sangp_gb [row]
      sp.str [2] = Object.sb_cd [row]
      sp.str [3] = Object.geajwa_no [row]
      sp.str [4] = Object.meme_gb [row]
      sp.str [5] = 'ibs21f'
      sp.dt [1] = Object.tr_ymd [row]

      openwithparm (w_ibs20f_popup, sp)

      sp_rows = message.powerobjectparm
      IF isvalid (sp_rows) Then
         IF upperbound (sp_rows.long)=0 THEN RETURN
         IF sp_rows.long [1]>0   Then
            //첫줄은 그대로 입력
            //복수행은 신규입력
            ll_row = row
            FOR  ll = 1  TO  sp_rows.long [1]
               ll_row = row + ll - 1
               IF ll>1  THEN rowscopy (row, row, primary!, dw_list, ll_row, primary!)

               // 처음 한번은 컬럼명
               // 두번째부터 컬럼데이터
               FOR  lm = 1  TO  sp_rows.long [2]
                  uf_setitem (ll_row, sp_rows.str [lm], sp_rows.str [ll * (sp_rows.long [2]) + lm])
               NEXT

               IF f_notnull (Object.tr_ymd [ll_row])  Then
                  ldt = Object.tr_ymd [ll_row]
                  FOR  lm = 1  TO  rowcount ()
                     IF Object.tr_ymd [lm]=ldt And lm<>ll_row THEN lseq = MAX (lseq,Object.seq [lm])
                  NEXT
                  Object.seq [ll_row] = lseq + 1
               End IF
            NEXT
         End IF
      End IF
   End IF

   RETURN
End IF
call super::rbuttondown
end event

