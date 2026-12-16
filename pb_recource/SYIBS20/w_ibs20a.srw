forward
global type w_ibs20a from wt_list
end type
end forward

global type w_ibs20a from wt_list
end type
global w_ibs20a w_ibs20a

type variables
Double   ll_gi, dang_gi

DateTime ldt_gicho_ymd, ldt_gimal_ymd, ldt_jun_gicho_ymd, ldt_jun_gimal_ymd
DateTime idt_gijun

LONG  il_seq

STR_Parameter  sp

end variables

on w_ibs20a.create
int iCurrent
call super::create
end on

on w_ibs20a.destroy
call super::destroy
end on

event wue_lastopen;call super::wue_lastopen;dw_c.object.yyyy [1] = string (idt_workdate, 'yyyy')
dw_c.object.dddw [1] = '1'
end event

event wue_retrieve;call super::wue_retrieve;STRING	ls_yyyy, ls_gu

ls_yyyy = dw_c.object.yyyy [1]
ls_gu   = dw_c.object.dddw [1]

CHOOSE CASE ls_gu
   CASE '3'          // COMP1MA  (3)
      SELECT NVL(MAX(seq), 0)
        INTO :il_seq
        FROM COMP1MA t1
       WHERE t1.CORP_GR = :gaa.CORP_GR
         AND t1.ymd     = (SELECT MAX(ymd)
                             FROM COMP1MA ta
                            WHERE ta.CORP_GR              = :gaa.CORP_GR
                              AND TO_CHAR(ta.ymd,'yyyy')  = :ls_yyyy) ;

      il_seq = SQLCA.GETITEMNUMBER (1)

   CASE ELSE         // COMP0MA (1,2,4)
      SELECT NVL(MAX(seq), 0)
        INTO :il_seq
        FROM COMP0MA t1
       WHERE t1.CORP_GR = :gaa.CORP_GR
         AND t1.ymd     = (SELECT MAX(ymd)
                             FROM COMP0MA ta
                            WHERE ta.CORP_GR              = :gaa.CORP_GR
                              AND TO_CHAR(ta.ymd,'yyyy')  = :ls_yyyy
                              AND ta.gu                   = :ls_gu)
         AND t1.gu      = :ls_gu ;

      il_seq = SQLCA.GETITEMNUMBER (1)
END CHOOSE

dw_List.uf_DataObject ('d_ibs20a_' + ls_gu, FALSE)
dw_List.retrieve (gaa.CORP_GR, ls_yyyy, ls_gu)
end event

type lb_dirlist from wt_list`lb_dirlist within w_ibs20a
end type

type ln_templeft from wt_list`ln_templeft within w_ibs20a
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs20a
end type

type ln_temptop from wt_list`ln_temptop within w_ibs20a
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs20a
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs20a
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs20a
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs20a
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs20a
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs20a
end type

type ln_tempright from wt_list`ln_tempright within w_ibs20a
end type

type uo_navi from wt_list`uo_navi within w_ibs20a
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs20a
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs20a
end type

type p_close from wt_list`p_close within w_ibs20a
end type

type p_excel from wt_list`p_excel within w_ibs20a
end type

type p_print from wt_list`p_print within w_ibs20a
end type

type p_delete from wt_list`p_delete within w_ibs20a
end type

type p_update from wt_list`p_update within w_ibs20a
end type

type p_input from wt_list`p_input within w_ibs20a
end type

type p_retrieve from wt_list`p_retrieve within w_ibs20a
end type

type p_clear from wt_list`p_clear within w_ibs20a
end type

type p_copy from wt_list`p_copy within w_ibs20a
end type

type dw_c from wt_list`dw_c within w_ibs20a
string title = "승인년도@승인종류"
string dataobject = "dc_yyyy_dddw2"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (THIS, 'dddw | dual', gaa.corp_gr, '1,협회심사필,,2,협회준감필,,3,내부준감필,,4,비심사광고,', 1, '')
end event

type btn_update from wt_list`btn_update within w_ibs20a
end type

type st_count from wt_list`st_count within w_ibs20a
end type

type dw_list from wt_list`dw_list within w_ibs20a
string tag = "No Delete"
integer height = 2356
string dataobject = "d_ibs20a_1"
boolean eb_range_delcopy = false
boolean eb_always_1_insert = true
string is_resize_column = "bigo"
end type

event dw_list::itemchanged;call super::itemchanged;IF AncestorReturnVALUE=1 THEN RETURN 1

STRING   ls_name, ls_name2, ls_year
STRING   ls_sim_no, ls_fund_nm, ls_ad_cd, ls_ad_media, ls_ad_gb, ls_local, ls_format, ls_seq, ls_ad_ja

Datetime ld_to_ymd

INT   il_no

ls_year = dw_c.object.yyyy [1]
ls_name = Right (dw_c.object.yyyy [1], 2)
ls_name2 = dw_c.object.yyyy [1] + '-'

CHOOSE CASE dwo.name
   CASE 'seq'
      CHOOSE CASE dw_c.object.dddw [1]
         CASE '1'
            ls_name = ls_name + '-가-' + string (data)
            Object.ga_rec_no [row] = ls_name2
            Object.ga_sim_no [row] = '제' + ls_name2
            Object.conf_seq [row] = ls_name
         CASE '2'
            ls_name = ls_name + '-나-' + string (data)
            Object.ga_sim_no [row] = '제' + ls_name2
            Object.conf_seq [row] = ls_name
         CASE '3'
            ls_name = ls_name + '-다-' + string (data)
            Object.conf_seq [row] = ls_name
            // seq 중복이 되는 경우 (마케팅본부 변경사항 등록)
            ls_seq = string (data)

            SELECT  NVL(max(no),0)
              INTO  :il_no
            FROM    comp1ma t1
            WHERE   t1.corp_gr = :gaa.corp_gr
				  AND   TO_CHAR(t1.ymd,'yyyy') = :ls_year
              AND   t1.seq                 = :ls_seq;

				il_no = SQLCA.getitemnumber (1)

            il_no ++

            SELECT  fund_nm
                  , ad_ja
              INTO  :ls_fund_nm
                  , :ls_ad_ja
            FROM    comp1ma t1
            WHERE   t1.corp_gr = :gaa.corp_gr
				  AND   TO_CHAR(t1.ymd,'yyyy') = :ls_year
              AND   t1.seq                 = :ls_seq;
				
				ls_fund_nm = SQLCA.getitemstring (1)
				ls_ad_ja   = SQLCA.getitemstring (2)

            IF SQLCA.SQLCode()=100 THEN
               // 데이터 값이 없는 경우
            Else
               // 사전확인번호가 있는 경우
               Object.no [row] = il_no
               Object.ad_ja [row] = ls_ad_ja
               Object.fund_nm [row] = ls_fund_nm
               POST SetColumn ('sell_co')
            End IF
         CASE '4'
            ls_name = ls_name + '-라-' + string (data)
            Object.ga_sim_no [row] = '제' + ls_name2
            Object.conf_seq [row] = ls_name
      END CHOOSE

   CASE 'ga_sim_no'
      CHOOSE CASE dw_c.object.dddw [1]
         CASE '2','4'
            ls_sim_no = string (data)
            SELECT  fund_nm
                  , ad_cd
                  , ad_media
                  , ad_gb
                  , local
                  , format
                  , TO_YMD
              INTO  :ls_fund_nm
                  , :ls_ad_cd
                  , :ls_ad_media
                  , :ls_ad_gb
                  , :ls_local
                  , :ls_format
                  , :ld_to_ymd
            FROM    comp0ma t1
            WHERE   corp_gr   = :gaa.corp_gr
				  AND   gu        = '1'
              AND   ga_sim_no = :ls_sim_no;
				
				ls_fund_nm  = SQLCA.getitemstring (1)
				ls_ad_cd    = SQLCA.getitemstring (2)
				ls_ad_media = SQLCA.getitemstring (3)
				ls_ad_gb    = SQLCA.getitemstring (4)
				ls_local    = SQLCA.getitemstring (5)
				ls_format   = SQLCA.getitemstring (6)
				ld_to_ymd   = SQLCA.getitemdatetime (7)

            IF SQLCA.SQLCode()=100 THEN
               // 데이터 값이 없는 경우
            Else
               // 사전승인에 있는 경우 종료일자 검색
               Object.fund_nm [row] = ls_fund_nm
               Object.ad_cd [row] = ls_ad_cd
               Object.ad_media [row] = ls_ad_media
               Object.ad_gb [row] = ls_ad_gb
               Object.to_ymd [row] = ld_to_ymd
               Object.format [row] = ls_format
               POST SetColumn ('local')
            End IF
      END CHOOSE
END CHOOSE
end event

event dw_list::constructor;call super::constructor;//eb_delete_false = NOT gaa.admin // 일반사용자 삭제기능 제외 2015.09.10 김혜진씨 요청
IF PosA ('221,256,admin',gnv_vari.is_user_id)=0 THEN eb_delete_false = TRUE



end event

event dw_list::ue_insertstart;call super::ue_insertstart;LONG  lRow

STRING   ls_name, ls_name2

ls_name = Right (dw_c.object.yyyy [1], 2)
ls_name2 = dw_c.object.yyyy [1] + '-'

lRow = GetRow ()

uf_SetColumn ('gu', dw_c.object.dddw [1])

IF gaa.admin And lRow>0 THEN uf_SetColumn ('ymd', string (Object.ymd [lRow])) &
Else                         uf_SetColumn ('ymd', string (idt_workdate))

il_seq ++ ; uf_SetColumn ('seq', string (il_seq))

CHOOSE CASE dw_c.object.dddw [1]
   CASE '1'
      ls_name = ls_name + '-가-' + string (il_seq)
      uf_SetColumn ('ga_rec_no', ls_name2)
      uf_SetColumn ('ga_sim_no', '제' + ls_name2)
      uf_SetColumn ('conf_seq', ls_name)
      uf_SetColumn ('use_id', gnv_vari.is_user_id)
   CASE '2'
      ls_name = ls_name + '-나-' + string (il_seq)
      uf_SetColumn ('ga_sim_no', '제' + ls_name2)
      uf_SetColumn ('conf_seq', ls_name)
      uf_SetColumn ('use_id', gnv_vari.is_user_id)
   CASE '3'
      ls_name = ls_name + '-다-' + string (il_seq)
      uf_SetColumn ('conf_seq', ls_name)
      uf_SetColumn ('use_id', gnv_vari.is_user_id)
      uf_SetColumn ('no', '1')
   CASE '4'
      ls_name = ls_name + '-라-' + string (il_seq)
      uf_SetColumn ('ga_sim_no', '제' + ls_name2)
      uf_SetColumn ('conf_seq', ls_name)
      uf_SetColumn ('use_id', gnv_vari.is_user_id)
END CHOOSE

POST SetColumn ('seq')

RETURN 0
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (THIS, 'ad_cd', gaa.corp_gr, '', 1, "")
F_DDDWCTL  (THIS, 'ad_gb', gaa.corp_gr, '', 1, "")
F_DDDWCTL  (THIS, 'ad_ja', gaa.corp_gr, '', 1, "")
F_DDDWCTL  (THIS, 'ad_media', gaa.corp_gr, '', 1, "")
F_DDDWCTL  (THIS, 'format', gaa.corp_gr, '', 1, "")
end event

event dw_list::buttonup;call super::buttonup;IF row=0 THEN RETURN

IF dwo.name = 'p_file'  Then
   str_parameter  sp_file

   STRING   ls_key

   IF f_null (dw_list.object.file_key [row]) Then
      ls_key = string (f_sysdate (''), 'yyyymmddhhmiss') + gaa.login
      dw_list.object.file_key [row] = ls_key
   End IF

   sp_file.str [1] = dw_list.object.file_key [row]
   IF ib_managedata  Then
      sp_file.str [2] = '11111'
   Else
      sp_file.str [2] = '00111'
   End IF

   openwithparm (w_file_manage, sp_file)

   IF f_notnull(message.stringparm) Then
      dw_list.object.file_count [row] = long (message.stringparm)
   End IF

   post event wue_update()
End IF
end event

event dw_list::updateend;call super::updateend;LONG   ll

STRING   ls_file_key

FOR  ll = 1  TO  rowsdeleted
   ls_file_key = getitemstring (ll, 'file_key', delete!, true)

   DELETE from  ic_file
   WHERE   file_key = :ls_file_key;

   commitJ()
NEXT
end event

