forward
global type w_ibs20f from wt_listdetail
end type
end forward

global type w_ibs20f from wt_listdetail
integer ii_dddw_width = 450
end type
global w_ibs20f w_ibs20f

type variables
LONG  il_seq
end variables

event wue_lastopen;call super::wue_lastopen;dw_c.object.fymd [1] = f_sysdate ('yyyy')
dw_c.object.tymd [1] = idt_workdate
//dw_c.object.dddw [1] = gnv_vari.is_user_id
dw_c.object.dddw [1] = '256'

// 311김범수, 334심주희 (준감대행)
IF PosA ('221,256,311,334,admin',gnv_vari.is_user_id)=0 THEN f_setprotect (dw_c, NOT false, {'dddw'})
end event

on w_ibs20f.create
int iCurrent
call super::create
end on

on w_ibs20f.destroy
call super::destroy
end on

event wue_retrieve;call super::wue_retrieve;dw_list.retrieve (gaa.corp_gr, dw_c.object.fymd [1], dw_c.object.tymd [1], dw_c.object.dddw [1])
end event

type lb_dirlist from wt_listdetail`lb_dirlist within w_ibs20f
end type

type ln_templeft from wt_listdetail`ln_templeft within w_ibs20f
end type

type ln_tempbuttom from wt_listdetail`ln_tempbuttom within w_ibs20f
end type

type ln_temptop from wt_listdetail`ln_temptop within w_ibs20f
end type

type ln_tempbutton from wt_listdetail`ln_tempbutton within w_ibs20f
end type

type ln_tempstart from wt_listdetail`ln_tempstart within w_ibs20f
end type

type ln_cond1_yline from wt_listdetail`ln_cond1_yline within w_ibs20f
end type

type ln_dw1_yline from wt_listdetail`ln_dw1_yline within w_ibs20f
end type

type ln_cond2_yline from wt_listdetail`ln_cond2_yline within w_ibs20f
end type

type ln_dw2_yline from wt_listdetail`ln_dw2_yline within w_ibs20f
end type

type ln_tempright from wt_listdetail`ln_tempright within w_ibs20f
end type

type uo_navi from wt_listdetail`uo_navi within w_ibs20f
end type

type ln_temptop_shadow from wt_listdetail`ln_temptop_shadow within w_ibs20f
end type

type st_windelaytime from wt_listdetail`st_windelaytime within w_ibs20f
end type

type p_close from wt_listdetail`p_close within w_ibs20f
end type

type p_excel from wt_listdetail`p_excel within w_ibs20f
end type

type p_print from wt_listdetail`p_print within w_ibs20f
end type

type p_delete from wt_listdetail`p_delete within w_ibs20f
end type

type p_update from wt_listdetail`p_update within w_ibs20f
end type

type p_input from wt_listdetail`p_input within w_ibs20f
end type

type p_retrieve from wt_listdetail`p_retrieve within w_ibs20f
end type

type p_clear from wt_listdetail`p_clear within w_ibs20f
end type

type p_copy from wt_listdetail`p_copy within w_ibs20f
end type

type dw_c from wt_listdetail`dw_c within w_ibs20f
string title = "신청구간@신청사원"
string dataobject = "dc_ftymd_dddw"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (THIS, 'dddw | sb_cd', gaa.corp_gr, '', 1, "(out_ymd is null OR last_day (add_months (out_ymd,1))>='" + string (idt_workdate,'yyyy.mm.dd') + "')" )
end event

type btn_update from wt_listdetail`btn_update within w_ibs20f
end type

type st_count from wt_listdetail`st_count within w_ibs20f
end type

type dw_list from wt_listdetail`dw_list within w_ibs20f
string dataobject = "d_ibs20f_1"
string setlist4rowpointcolor = "detail_color=e=e"
boolean eb_always_1_insert = true
string is_resize_column = "bigo"
end type

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (THIS, 'relation', gaa.corp_gr, '', 1, '')
F_DDDWCTL  (THIS, 'geajwa_gb', gaa.corp_gr, '', 1, '')
F_DDDWCTL  (THIS, 'tr_co_cd', gaa.corp_gr, '', 1, '')
F_DDDWCTL  (THIS, 'conf_gb', gaa.corp_gr, '', 1, '')
end event

event dw_list::ue_protect;call super::ue_protect;LONG       ll_cnt
DateTime ldt_ymd
STRING   ls_sb_cd, ls_tr_co_cd, ls_geajwa_no

ldt_ymd        = Object.ymd [row]
ls_sb_cd       = Object.sb_cd [row]
ls_tr_co_cd    = Object.tr_co_cd [row]
ls_geajwa_no   = Object.geajwa_no [row]

// 사전매매 건수 (당일 건만 삭제가능)
IF dw_list.object.ymd [row] = idt_workdate   Then
   SELECT   count(*)
     INTO   :ll_cnt
     FROM   comp4ma_sajun_tr
    WHERE   corp_gr  = :gaa.corp_gr
	   AND   ymd      = :ldt_ymd
      AND   sb_cd    = :ls_sb_cd
      AND   tr_co_cd = :ls_tr_co_cd
      AND   geajwa_no= :ls_geajwa_no;
		
	ll_cnt = SQLCA.getitemnumber (1)

   IF SQLCA.SQLCode()<>0  THEN  ll_cnt = 0;
Else
   ll_cnt = 99
End IF

// 신청일자 당일만 dw_Detail 추가,수정 가능
// 당일이면서 사전내용이 없으면 리스트(상단) 삭제 가능
IF dw_list.object.ymd [row] = idt_workdate AND ll_cnt = 0   Then
   uf_protect (row, ia_protect [1], TRUE, FALSE, TRUE)
   dw_detail.uf_protect (row, dw_detail.ia_protect [1], TRUE, FALSE, TRUE)
ELSEIF   PosA ('admin,221,256',gnv_vari.is_user_id)>0 OR dw_list.object.ymd [row] = idt_workdate Then
   uf_protect (row, ia_protect [1], TRUE, FALSE, FALSE)                             // 리스트(상단) 삭제권한 없음 (사전주문 건수 존재시)
   dw_detail.uf_protect (row, dw_detail.ia_protect [1], TRUE, FALSE, TRUE)
Else
   uf_protect (row, ia_protect [2], TRUE, FALSE, FALSE)
   dw_detail.uf_protect (row, dw_detail.ia_protect [2], FALSE, FALSE, FALSE)
End IF

end event

event dw_list::ue_insertstart;call super::ue_insertstart;uf_setcolumn ('ymd', f_sysdate_str ('yyyy.mm.dd'))
uf_setcolumn ('sb_cd', dw_c.object.dddw [1])

POST SetColumn ('geajwa_no')

RETURN 0
end event

event dw_list::ue_setcodesearch;call super::ue_setcodesearch;CHOOSE CASE   GetColumnName()
   CASE 'geajwa_no'
      rs_where = "t1.sb_cd='" + dw_c.object.dddw [1] + "' and to_date (t1.conf_ymd,'yyyy.mm.dd') <= '" + string (dw_c.object.tymd [1],'yyyy.mm.dd') + "' and t1.close_ymd is null"
END CHOOSE
RETURN 1
end event

event dw_list::rowfocuschanged_if;call super::rowfocuschanged_if;DateTime  ldt_ymd

STRING   ls_sb_cd, ls_tr_co_cd, ls_geajwa_no

ldt_ymd = Object.ymd [currentrow]
ls_sb_cd = Object.sb_cd [currentrow]
ls_tr_co_cd = Object.tr_co_cd [currentrow]
ls_geajwa_no = Object.geajwa_no [currentrow]

SELECT  NVL(max(seq),0)
  INTO  :il_seq
FROM    comp4ma_sajun_tr t1
WHERE   t1.corp_gr   = :gaa.corp_gr
  AND   t1.ymd       = :ldt_ymd
  AND   t1.sb_cd     = :ls_sb_cd
  AND   t1.tr_co_cd  = :ls_tr_co_cd
  AND   t1.geajwa_no = :ls_geajwa_no;

il_seq = SQLCA.getitemnumber (1)

RETURN 0
end event

event dw_list::itemchanged_next;call super::itemchanged_next;LONG ll

CHOOSE CASE name
   CASE 'ymd'
      IF Object.ymd [row]<idt_workdate Then
         uf_itemerr (row, name, '작업일(' + string (idt_workdate,'yyyy.mm.dd') + ') 이전일(' + string (Object.ymd [row],'yyyy.mm.dd') + ')로 변경 할 수 없습니다.')
         RETURN
      End IF
      FOR  ll = 1  TO  dw_detail.rowcount ()
         dw_detail.object.ymd [ll] = Object.ymd [row]
      NEXT
   CASE 'geajwa_no'
      FOR  ll = 1  TO  dw_detail.rowcount ()
         dw_detail.object.geajwa_no [ll] = Object.geajwa_no [row]
      NEXT
   CASE 'tr_co_cd'
      FOR  ll = 1  TO  dw_detail.rowcount ()
         dw_detail.object.tr_co_cd [ll] = Object.tr_co_cd [row]
      NEXT
END CHOOSE
end event

type dw_detail from wt_listdetail`dw_detail within w_ibs20f
integer height = 1228
string title = ""
string dataobject = "d_ibs20f_2"
boolean ibsetlist4subbtn = false
end type

event dw_detail::ue_retrieve;call super::ue_retrieve;retrieve (gaa.corp_gr, dw_list.object.ymd [iRow], dw_list.object.sb_cd [iRow], dw_list.object.geajwa_no [iRow])
end event

event dw_detail::itemchanged;IF Object.sangp_gb [row]<>'1'  Then
   f_microhelp ('종목명을 확인(입력)하십시오.')
//Else
//   call super::itemchanged
//   IF AncestorReturnVALUE=1 THEN RETURN 1
End IF

call super::itemchanged
IF AncestorReturnVALUE=1 THEN RETURN 1

DateTime ldt_ymd
STRING   ls_sangp_gb, ls_jm_cd, ls_univ_gb, ls_meme_gb

CHOOSE CASE dwo.name
   CASE 'meme_gb'
      IF data='J1' THEN Object.buy_date [row] = '%'

   CASE 'sangp_gb'
      IF data='1' And Object.meme_gb [row]='J1' Then
         f_setprotect (THIS, NOT FALSE, {'xx_jm_cd'})
      Else
         f_setprotect (THIS, NOT TRUE, {'xx_jm_cd'})
      End IF

   CASE 'xx_jm_cd'
      ls_sangp_gb = Object.sangp_gb [row]

      SELECT  jm_cd
        INTO  :ls_jm_cd
      FROM    comp4ma_jm ta
      WHERE   ta.corp_gr  = :gaa.corp_gr
		  AND   ta.sangp_gb = :ls_sangp_gb
        AND   ta.jm_nm    = :data;
		
		ls_jm_cd = SQLCA.getitemstring (1)

      IF SQLCA.SQLCode()<>0  Then
         SELECT  :ls_sangp_gb || f_n0 (nvl(max(substr (jm_cd,2,5)),0) + 1, 6)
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
      //매도시 매수일자 잔고와 비교    2021.1.20   준감요청
      ls_meme_gb = Object.meme_gb [row]
      IF ls_meme_gb = 'K1' AND Long (data) > Object.dang_jusu [row]  THEN
         Messagebox('Notice', string(Object.xx_jm_cd [row]) + ', 매도수량이 매수일자 잔고수량을 초과하였습니다. ~r~n' + '매수일자 신청일잔고 수량을 확인하시기 바랍니다.')
         This.Post SetColumn('jusu')
      END IF

END CHOOSE
end event

event dw_detail::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (THIS, 'sangp_gb', gaa.corp_gr, '', 1, "regexp_like (sebu_cd,'[123456789BC]')")
end event

event dw_detail::ue_insertstart;call super::ue_insertstart;il_seq ++

uf_setcolumn ('ymd', string (dw_list.object.ymd [iRow]))
uf_setcolumn ('sb_cd', dw_c.object.dddw [1])
uf_setcolumn ('tr_co_cd', dw_list.object.tr_co_cd [iRow])
uf_setcolumn ('geajwa_no', dw_list.object.geajwa_no [iRow])
uf_setcolumn ('sangp_gb', '1')
uf_setcolumn ('buy_date', '%')
uf_setcolumn ('meme_gb', 'J1')
uf_setcolumn ('seq', string (il_seq))

POST SetColumn ('sangp_gb')

RETURN 0
end event

event dw_detail::ue_setcodesearch;call super::ue_setcodesearch;CHOOSE CASE GetColumnName()
   CASE 'jm_cd'
      IF Object.meme_gb [row]='J1'  Then
         CHOOSE CASE Object.sangp_gb [row]
            CASE '1'
               rs_where = "(종목코드 like 'KR7%' or 종목코드 like 'KR8%')"
               RETURN 10
            CASE 'B'
               rs_where = "regexp_like (종목코드,'[K][R][1236]') And 종목명 is not null"
               RETURN 11
            CASE '6'
               rs_where = "유효종료일자 > '" + string (Object.ymd [row],'yyyy.mm.dd') + "'"
               RETURN 12
            CASE '9'
               RETURN 9
            CASE ELSE
               rs_where = "sangp_gb='" + Object.sangp_gb [row] + "'"
         END CHOOSE
      Else
         rs_where = "t1.sangp_gb = '" + Object.sangp_gb [row] + "' and t1.ymd = '" + string (Object.ymd [row],'yyyy.mm.dd') + "' and t1.sb_cd = '" + Object.sb_cd [row] + "' and t1.geajwa_no = '" + Object.geajwa_no [row] + "' order by 1,3"
         RETURN 21
      End IF
END CHOOSE
RETURN 1
end event

event dw_detail::itemchanged_next;call super::itemchanged_next;IF f_null (Object.jm_cd [row]) THEN RETURN

DateTime ldt_ymd

STRING   ls_univ_gb = '', ls_jm_cd

ldt_ymd  = object.ymd [row]
ls_jm_cd = Object.jm_cd [row]

//SELECT  DISTINCT TO_CHAR(편입일자,'yyyy.mm.dd') || '(편입) 유니버스(사전)'
//  INTO  :ls_univ_gb
//FROM    컴플_주문유니버스주식 t1
//WHERE   편입일자 = ( select max(편입일자)
//                       from 컴플_주문유니버스주식 t1
//                     where  종목코드     = :ls_jm_cd
//                       and  :ldt_ymd     Between  유효시작일자 And 유효종료일자
//                       and  유니버스코드 = '209JS06' )
//  AND   종목코드 = :ls_jm_cd;

ls_univ_gb = SQLCA.getitemstring (1)

IF SQLCA.SQLCode()<>0 THEN ls_univ_gb = '미포함(사전)';

Object.univ_gb [row] = ls_univ_gb
Object.aek [row] = f_num (Object.jusu [row]) * f_num (Object.danga [row])
Object.aek [row] = f_num (Object.jusu [row]) * f_num (Object.danga [row])
Object.sb_dt [row] = f_sysdate ('')

dw_list.object.conf_gb [iRow] = null_s
dw_list.object.conf_sb_cd [iRow] = null_s
dw_list.object.conf_ymd [iRow] = null_dt
end event

event dw_detail::ue_protect;call super::ue_protect;// 신청 일자가 당일이고 준감 승인시 삭제 불가
IF PosA ('admin,221,256',gnv_vari.is_user_id)>0 OR Object.ymd [row] = idt_workdate AND f_null (Object.conf_dt [row]) Then  // 승인이전 또는 신규는 삭제가능
   uf_protect (row, ia_protect [1], TRUE, FALSE, TRUE)
ELSEIF Object.ymd [row] = idt_workdate AND NOT (f_null (Object.conf_dt [row]))   Then     // 승인이후 삭제불가
   uf_protect (row, ia_protect [1], TRUE, FALSE, FALSE)
ELSE
   uf_protect (row, ia_protect [2], FALSE, FALSE, FALSE)
End IF


end event

event dw_detail::updatestart;call super::updatestart;IF AncestorReturnValue=1 THEN RETURN 1

LONG     ll, ll_count, ll_jusu, ll_dang_jusu
STRING   ls_sb_cd, ls_meme_gb, ls_sangp_gb, ls_tr_co_cd, ls_geajwa_no, ls_jm_cd, ls_jm_nm, ls_jusu, ls_dang_jusu
DateTime ldt_ymd

ll_count = rowcount ()
FOR ll = 1 to ll_count
      ldt_ymd      = GetItemDatetime (ll, 'ymd')
      ls_sb_cd     = GetItemString (ll, 'sb_cd')
      ls_meme_gb   = GetItemString (ll, 'meme_gb')
      ls_tr_co_cd  = GetItemString (ll, 'tr_co_cd')
      ls_geajwa_no = GetItemString (ll, 'geajwa_no')
      ls_jm_cd     = GetItemString (ll, 'jm_cd')
      ls_jm_nm     = GetItemString (ll, 'xx_jm_cd')
      ll_jusu      = GetItemDecimal (ll, 'jusu')
      ll_dang_jusu = GetItemDecimal (ll, 'dang_jusu')

      IF ls_meme_gb = 'K1' AND ll_jusu > ll_dang_jusu THEN
            Messagebox('Notice', '(' + string(ll) + ') ' + ls_jm_nm + ' 매도수량이 매수일자 잔고수량을 초과하였습니다.')
            RETURN 1

      ELSEIF ldt_ymd <> idt_workdate   THEN
            Messagebox('Notice', '사전신청일자(' + string(ldt_ymd,'yyyy.mm.dd') + ')가 초과되어 신청할 수 없습니다. ~r~n' + '현재 화면을 닫고 다시 등록하여 주시기 바랍니다.')
            RETURN 1
      END if
NEXT

end event

event dw_detail::buttonup;STRING   ls_ret, la_column [], ls_type

INT   li_ret, li_col = 2, ll, lm, ll_row

str_parameter  sp, sp_rows

IF dwo.name='p_xx_jm_cd' And row>0  Then
   setcolumn (MID (string (dwo.name),6))

   sp.str [1] = Object.sangp_gb [row]
   sp.str [2] = Object.sb_cd [row]
   sp.str [3] = Object.geajwa_no [row]
   sp.str [4] = Object.meme_gb [row]
   sp.str [5] = 'ibs20f'
   sp.dt [1] = Object.ymd [row]

   openwithparm (w_ibs20f_popup, sp)

   sp_rows = message.powerobjectparm
   IF isvalid (sp_rows) Then
      IF upperbound (sp_rows.long)=0 THEN RETURN
      IF sp_rows.long [1]>0   Then
         //첫줄은 그대로 입력
         //복수행은 신규입력
         FOR  ll = 1  TO  sp_rows.long [1]
            ll_row = row + ll - 1
            IF ll>1  Then
               rowscopy (row, row, primary!, dw_detail, ll_row, primary!)
               il_seq ++
               dw_detail.object.seq [ll_row] = il_seq
            End IF

            // 처음 한번은 컬럼명
            // 두번째부터 컬럼데이터
            FOR  lm = 1  TO  sp_rows.long [2]
               uf_setitem (ll_row, sp_rows.str [lm], sp_rows.str [ll * (sp_rows.long [2]) + lm])
            NEXT

            EVENT itemchanged_next (ll_row, sp_rows.str [1])
         NEXT
      End IF
   End IF
Else
   call super::buttonup
End IF
end event

event dw_detail::rbuttondown;STRING ls_protect, ls_ret

str_parameter  sp, sp_rows

LONG  ll, ll_row, lm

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
      sp.str [5] = 'ibs20f'
      sp.dt [1] = Object.ymd [row]

      openwithparm (w_ibs20f_popup, sp)

      sp_rows = message.powerobjectparm
      IF isvalid (sp_rows) Then
         IF upperbound (sp_rows.long)=0 THEN RETURN
         IF sp_rows.long [1]>0   Then
            //첫줄은 그대로 입력
            //복수행은 신규입력
            FOR  ll = 1  TO  sp_rows.long [1]
               ll_row = row + ll - 1
               IF ll>1  Then
                  rowscopy (row, row, primary!, dw_detail, ll_row, primary!)
                  il_seq ++
                  dw_detail.object.seq [ll_row] = il_seq
               End IF

               // 처음 한번은 컬럼명
               // 두번째부터 컬럼데이터
               FOR  lm = 1  TO  sp_rows.long [2]
                  uf_setitem (ll_row, sp_rows.str [lm], sp_rows.str [ll * (sp_rows.long [2]) + lm])
               NEXT

               EVENT itemchanged_next (ll_row, sp_rows.str [1])
            NEXT
         End IF
      End IF
   End IF

   RETURN
End IF
call super::rbuttondown
end event

type st_move from wt_listdetail`st_move within w_ibs20f
end type

