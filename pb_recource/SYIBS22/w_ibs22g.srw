forward
global type w_ibs22g from wt_list
end type
end forward

global type w_ibs22g from wt_list
boolean eb_direct_retrieve = true
integer ii_dddw_width = 450
end type
global w_ibs22g w_ibs22g

type variables
STRING   is_bs_cd
end variables

event wue_lastopen;call super::wue_lastopen;dw_c.object.ymd [1] = f_gijunga_ymd ('-')
dw_c.object.dddw [1] = gnv_vari.is_user_id
f_setprotect (dw_c, NOT false, {'dddw'})
end event

event wue_retrieve;call super::wue_retrieve;SELECT  nvl(bs_cd,'A410')
  INTO  :is_bs_cd
FROM    prm0sa t1
WHERE   t1.corp_gr = :gaa.corp_gr
and t1.sb_cd = :gnv_vari.is_user_id;

is_bs_cd = SQLCA.getitemstring (1)

dw_c.object.tag_text.TEXT = '부서코드 : ' + is_bs_cd

dw_list.retrieve (gaa.corp_gr, dw_c.object.ymd [1], is_bs_cd)
end event

on w_ibs22g.create
int iCurrent
call super::create
end on

on w_ibs22g.destroy
call super::destroy
end on

type lb_dirlist from wt_list`lb_dirlist within w_ibs22g
end type

type ln_templeft from wt_list`ln_templeft within w_ibs22g
end type

type ln_tempbuttom from wt_list`ln_tempbuttom within w_ibs22g
end type

type ln_temptop from wt_list`ln_temptop within w_ibs22g
end type

type ln_tempbutton from wt_list`ln_tempbutton within w_ibs22g
end type

type ln_tempstart from wt_list`ln_tempstart within w_ibs22g
end type

type ln_cond1_yline from wt_list`ln_cond1_yline within w_ibs22g
end type

type ln_dw1_yline from wt_list`ln_dw1_yline within w_ibs22g
end type

type ln_cond2_yline from wt_list`ln_cond2_yline within w_ibs22g
end type

type ln_dw2_yline from wt_list`ln_dw2_yline within w_ibs22g
end type

type ln_tempright from wt_list`ln_tempright within w_ibs22g
end type

type uo_navi from wt_list`uo_navi within w_ibs22g
end type

type ln_temptop_shadow from wt_list`ln_temptop_shadow within w_ibs22g
end type

type st_windelaytime from wt_list`st_windelaytime within w_ibs22g
end type

type p_close from wt_list`p_close within w_ibs22g
end type

type p_excel from wt_list`p_excel within w_ibs22g
end type

type p_print from wt_list`p_print within w_ibs22g
end type

type p_delete from wt_list`p_delete within w_ibs22g
end type

type p_update from wt_list`p_update within w_ibs22g
end type

type p_input from wt_list`p_input within w_ibs22g
end type

type p_retrieve from wt_list`p_retrieve within w_ibs22g
end type

type p_clear from wt_list`p_clear within w_ibs22g
end type

type p_copy from wt_list`p_copy within w_ibs22g
end type

type dw_c from wt_list`dw_c within w_ibs22g
string tag = "점검부서 :      "
string title = "점검일자@점검자"
string dataobject = "dc_ymd_dddw"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (THIS, 'dddw | sb_cd', gaa.corp_gr, '', 1, "(out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )
end event

type btn_update from wt_list`btn_update within w_ibs22g
end type

type st_count from wt_list`st_count within w_ibs22g
end type

type dw_list from wt_list`dw_list within w_ibs22g
integer height = 2356
string dataobject = "d_ibs22g"
boolean ibsetlist4singleselect = false
boolean ibsetlist4tabudesign = true
boolean eb_range_delcopy = false
boolean eb_new_false = true
boolean eb_copy_false = true
boolean eb_null_line = false
end type

event dw_list::retrieveend;call super::retrieveend;parent.setredraw (FALSE)

STRING   ls_buseo, ls_gr, ls_jugi, ls_detail, ls_check, ls_bungi [] = {'01','04','07','10'}

LONG  ll, ll_no, ll_sort

DateTime ldt, ldt_check

STRING		ls_sqlsyntax

LONG		lR, lj

aDS_jTier	lds_jtier

ldt = dw_c.object.ymd [1]

ls_sqlsyntax = "   SELECT  t1.inner_gr " &
             + "         , t1.check_detail " &
             + "         , t1.check_jugi " &
             + "         , t1.check_no " &
             + "         , t1.inner_no " &
             + "   FROM    inner_check_book t1 " &
             + "         , inner_check_buseo t2 " &
             + "   WHERE   t1.corp_gr     = '" + gaa.corp_gr + "' " &
				 + "     AND   t1.use_yn      = 'Y' " &
             + "     AND   t2.corp_gr     = t1.corp_gr " &
             + "     AND   t2.inner_gr    = t1.inner_gr " &
             + "     AND   t2.check_buseo = '" + is_bs_cd + "'  " &
             + "   ORDER BY  t1.inner_gr " &
             + "           , t1.inner_no "

lR = SQLCA.sql2ds (parent.classname(), ls_sqlsyntax, lds_jtier, 'rs')

FOR  lj = 1  TO  lR
   ls_gr     = lds_jtier.getitemstring (lj, 1)
   ls_detail = lds_jtier.getitemstring (lj, 2)
   ls_jugi   = lds_jtier.getitemstring (lj, 3)
   ll_no     = lds_jtier.getitemnumber (lj, 4)
   ll_sort   = lds_jtier.getitemnumber (lj, 5)
	
	ll = FIND ("inner_gr='" + ls_gr + "' and check_detail='" + ls_detail + "'", 1, rowcount ())
	IF ll=0  Then
		ls_check = 'N'

		SELECT  TO_CHAR (:ldt,'q')
		  INTO  :ll
		FROM    dual;

		ll = SQLCA.getitemnumber (1)

		CHOOSE CASE ls_jugi
			CASE '20'   // 월
				SELECT  f_dtrunc (:ldt,'dd')
				  INTO  :ldt_check
				FROM    dual;

				ldt_check = SQLCA.getitemdatetime (1)

				SELECT  'Y'
				  INTO  :ls_check
				FROM    inner_check t1
				WHERE   corp_gr = :gaa.corp_gr
				  AND   check_ymd >= :ldt_check
				  AND   check_no  = :ll_no;
				
				ls_check = SQLCA.getitemstring (1)

			CASE '40'   // 분기
				ldt_check = datetime (date (string (ldt,'yyyy') + '-' + ls_bungi [ll] + '-01'))

				SELECT  'Y'
				  INTO  :ls_check
				FROM    inner_check t1
				WHERE   corp_gr = :gaa.corp_gr
				  AND   check_ymd >= :ldt_check
				  AND   check_no  = :ll_no;
				
				ls_check = SQLCA.getitemstring (1)

			CASE '50'   // 반기
				IF ll=1 OR ll=2   Then
					ldt_check = datetime (date (string (ldt,'yyyy') + '-' + ls_bungi [1] + '-01'))
				Else
					ldt_check = datetime (date (string (ldt,'yyyy') + '-' + ls_bungi [3] + '-01'))
				End IF

				SELECT  'Y'
				  INTO  :ls_check
				FROM    inner_check t1
				WHERE   corp_gr = :gaa.corp_gr
				  AND   check_ymd >= :ldt_check
				  AND   check_no  = :ll_no;
				
				ls_check = SQLCA.getitemstring (1)

		END CHOOSE
		IF ls_check='Y'   Then    // 이미 점검했음
			continue
		End IF

		ll = dw_list.insertrow (0)
		dw_list.object.inner_gr [ll] = ls_gr
		dw_list.object.check_detail [ll] = ls_detail
		dw_list.object.check_ymd [ll] = ldt
		dw_list.object.check_no [ll] = ll_no
		dw_list.object.check_buseo [ll] = is_bs_cd
		dw_list.object.check_ok [ll] = null_s
		dw_list.object.check_conf [ll] = null_s
		dw_list.object.check_jugi [ll] = ls_jugi
		IF ls_jugi='10'   Then
			dw_list.object.check_pass [ll] = '1'
		Else
			dw_list.object.check_pass [ll] = '0'
		End IF
		dw_list.object.check_ok [ll] = '0'
		dw_list.object.check_none [ll] = '0'
		dw_list.object.check_conf [ll] = '0'
		dw_list.object.check_dt [ll] = F_SYSDATE ('')
		dw_list.object.check_sb_cd [ll] = gnv_vari.is_user_id
		dw_list.object.inner_no [ll] = ll_sort
		f_dw_resetstatus (THIS, ll, null_a)
	End IF
NEXT

GroupCalc ()

parent.setredraw (TRUE)

uf_setrow (1,false)
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (THIS, 'inner_gr', gaa.corp_gr, '', 1, '')
end event

event dw_list::itemchanged;call super::itemchanged;IF AncestorReturnValue=1 THEN RETURN 1

CHOOSE CASE dwo.name
   CASE 'check_pass'
      IF data='0' Then
         IF f_notnull (Object.check_file1 [row])   Then
            IF f_messagebox ('I002', '점검미비 입력자료를 삭제합니다.')=2  Then
               RETURN 1
            End IF
            Object.check_answer [row] = null_s
         End IF
         Object.check_ok [row] = null_s
         Object.check_conf [row] = null_s
      Else
         Object.check_ok [row] = '0'
         Object.check_none [row] = '0'
         Object.check_conf [row] = '0'
      End IF
   CASE 'check_ok'
         Object.check_none [row] = '0'
         Object.check_conf [row] = '0'
   CASE 'check_none'
         Object.check_ok [row] = '0'
         Object.check_conf [row] = '0'
   CASE 'check_conf'
         Object.check_ok [row] = '0'
         Object.check_none [row] = '0'
END CHOOSE
Object.check_dt [row] = f_sysdate ('')
end event

event dw_list::clicked;call super::clicked;LONG  ll_file, lo, lf

STRING   ls_path, la_name [], ls_file, ls_check_file, ls_ext, ls_file_name = ''

BLOB  lb_file

CHOOSE CASE dwo.name
   CASE 'p_clip'
      IF GetFileOpenName ("첨부파일 선택", ls_path, la_name, '', "All Files (*.*),*.*", gaa.excel, 2)<>1 THEN RETURN

      ll_file = UPPERBOUND (la_name)
      IF ll_file>5   Then
         f_messageBox ('INFO','5개까지 첨부 할 수 있습니다.')
         RETURN
      End IF
      FOR  lf = 1  TO  ll_file
         IF ll_file=1   Then
            ls_file = ls_path
         Else
            ls_file = ls_path + '\' + la_name [lf]
         End IF

         ls_check_file = getitemstring (row, 'check_file' + string (lf))
         ls_ext = MID (ls_file, LASTPOS (ls_file,'.'))
         IF f_null (ls_check_file)  Then
            ls_check_file = string (Object.check_ymd [row],'yyyymmdd') + f_n0 (Object.check_no [row],0,0) + string (lf)
            INSERT INTO  inner_file (
				             corp_gr
                       , check_file                       /* _1: */
                       , check_ext )                      /* _2: */
            VALUES ( :gaa.corp_gr
				       , :ls_check_file                             /* _1: */
                   , :ls_ext                                    /* _2: */
                   );
            IF SQLCA.SQLCode()<>0  Then
               f_messageBox ('SQLCA', 'INSERT check_file insert error')
               RETURN
            End IF
         Else
            UPDATE  inner_file
               SET  check_ext = :ls_ext
            WHERE   corp_gr = :gaa.corp_gr
				  AND   check_file = :ls_check_file;
         End IF
         setItem (row, 'check_file' + string (lf), ls_check_file)

         lo = FileOpen (ls_file, StreamMode!, Read!, Shared!)
         FileReadEx (lo, lb_file)
         FileClose (lo)

			LONG		ll_blob
			STRING	ls_blob_err
			
			ll_blob = mo_.blob2hex(lb_file, SQLCA.is_updateblob, ls_blob_err)
			lb_file = BLOB(" ")

         UPDATEBLOB  inner_file
            SET  data = :lb_file
         WHERE   corp_gr = :gaa.corp_gr
				  AND   check_file = :ls_check_file;
         IF SQLCA.SQLCode()<>0  Then
            f_messageBox ('SQLCA', 'UPDATEBLOB check_file update error')
            RETURN
         End IF
         ls_file_name += ls_file + '~r~n'
      NEXT
      FOR  lf = ll_file + 1  TO  5
         ls_check_file = getitemstring (row, 'check_file' + string (lf))
         IF f_notnull (ls_check_file)  Then
            DELETE  from inner_file
            WHERE   corp_gr = :gaa.corp_gr
				  AND   check_file = :ls_check_file;
         End IF
         setItem (row, 'check_file' + string (lf), null_s)
      NEXT
      Object.check_answer [row] = ls_file_name

   CASE 'p_open1','p_open2','p_open3','p_open4','p_open5'
      ls_check_file = getitemstring (row, 'check_file' + MID (string (dwo.name),7))

      SELECTBLOB  data
        INTO  :lb_file
      FROM    inner_file t1
      WHERE   t1.corp_gr = :gaa.corp_gr
	     AND   t1.check_file = :ls_check_file;
				
		BOOLEAN	lb_return
		
		IF	SQLCA.sqlcode ()=0	then
	      SELECT  :ls_check_file || NVL(check_ext,'')
			  INTO  :ls_check_file
			FROM    inner_file  t1
			WHERE   corp_gr = :gaa.corp_gr
				  AND   check_file = :ls_check_file;
			ls_check_file = SQLCA.getitemstring (1)

			lb_return = mo_.Hex2File ('c:\down\__' + ls_check_file, SQLCA.is_HexFile)
			IF	NOT lb_return	Then
				f_messageBox ('ERR', '파일생성오류')
			End IF
		Else
         f_messageBox ('SQLCA', '첨부파일을 읽을 수 없습니다.')
         RETURN
		End IF

      ShellExecute (handle (THIS), 'open', 'c:\down\__' + ls_check_file, '', 'c:\down', 1)

   CASE 'check_answer'
      IF Object.check_conf [row]='0'   Then
         f_messageBox ('INFO','점검 미비사항 입력항목 입니다.')
         RETURN
      End IF

      STR_CLOB lclob

      lclob.title = '점검미비 상세내용'
      lclob.text = Object.check_answer [row]
      OpenWithParm (w_clob, lclob)
      lclob = message.PowerObjectParm
      IF NOT ISvalid (lclob) THEN RETURN
      IF lclob.text='cancel' THEN RETURN
      Object.check_answer [row] = lclob.text
END CHOOSE
end event

event dw_list::updatestart;call super::updatestart;IF AncestorReturnValue=1 THEN RETURN 1

LONG  ll

FOR  ll = 1  TO  rowcount ()
   IF Object.check_pass [ll]='0' Then
      f_dw_resetstatus (THIS, ll, null_a)
   Else
      IF Object.check_ok [ll]='0' And Object.check_none [ll]='0' And Object.check_conf [ll]='0' Then
         f_messageBox ('I000', '점검결과를 입력해야 합니다.')
         uf_setrow (ll, true)
         POST SetFocus ()
         RETURN 1
      End IF
   End IF
NEXT
end event

event dw_list::buttonclicked;call super::buttonclicked;LONG ll

FOR  ll = row  TO  rowcount ()
   IF Object.inner_gr [row]=Object.inner_gr [ll] And Object.check_ok [ll]='0' And Object.check_conf [ll]='0' And Object.check_pass [ll]='1' THEN Object.check_none [ll] = '1'
NEXT
POST EVENT ue_setenabled (eb_new_false, eb_copy_false, eb_delete_false)
end event

