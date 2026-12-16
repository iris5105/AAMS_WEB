forward
global type w_ibs22i_approval from wt_vertpdf
end type
end forward

global type w_ibs22i_approval from wt_vertpdf
boolean eb_direct_retrieve = true
integer ii_dddw_width = 450
end type
global w_ibs22i_approval w_ibs22i_approval

type variables
STRING   is_pdf_file
end variables

event wue_lastopen;call super::wue_lastopen;STRING   ls_ym

SELECT  TO_CHAR (add_months (:idt_workdate, -1),'yyyymm')
  INTO  :ls_ym
FROM    dual;

ls_ym = SQLCA.getitemstring (1)

dw_c.object.ym [1] = ls_ym
dw_c.object.dddw [1] = '%'
dw_c.object.dddw2 [1] = '%'   //gnv_vari.is_user_id

IF PosA ('221,256,admin',gnv_vari.is_user_id)=0 THEN
   f_setprotect (dw_c, NOT false, {'dddw'})
   f_setprotect (dw_c, NOT false, {'dddw2'})
END IF

F_DDDWCTL (dw_c, 'dddw2 | dddw', gaa.corp_gr, '%,전체,', 3, "(out_ymd is null OR to_char(add_months(out_ymd,1),'yyyymm') >= '" + ls_ym + "')")
end event

event wue_retrieve;call super::wue_retrieve;dw_list.retrieve (gaa.corp_gr, dw_c.object.ym [1], dw_c.object.dddw [1], dw_c.object.dddw2 [1])

end event

on w_ibs22i_approval.create
int iCurrent
call super::create
end on

on w_ibs22i_approval.destroy
call super::destroy
end on

type lb_dirlist from wt_vertpdf`lb_dirlist within w_ibs22i_approval
end type

type ln_templeft from wt_vertpdf`ln_templeft within w_ibs22i_approval
end type

type ln_tempbuttom from wt_vertpdf`ln_tempbuttom within w_ibs22i_approval
end type

type ln_temptop from wt_vertpdf`ln_temptop within w_ibs22i_approval
end type

type ln_tempbutton from wt_vertpdf`ln_tempbutton within w_ibs22i_approval
end type

type ln_tempstart from wt_vertpdf`ln_tempstart within w_ibs22i_approval
end type

type ln_cond1_yline from wt_vertpdf`ln_cond1_yline within w_ibs22i_approval
end type

type ln_dw1_yline from wt_vertpdf`ln_dw1_yline within w_ibs22i_approval
end type

type ln_cond2_yline from wt_vertpdf`ln_cond2_yline within w_ibs22i_approval
end type

type ln_dw2_yline from wt_vertpdf`ln_dw2_yline within w_ibs22i_approval
end type

type ln_tempright from wt_vertpdf`ln_tempright within w_ibs22i_approval
integer endy = 2984
end type

type uo_navi from wt_vertpdf`uo_navi within w_ibs22i_approval
end type

type ln_temptop_shadow from wt_vertpdf`ln_temptop_shadow within w_ibs22i_approval
end type

type st_windelaytime from wt_vertpdf`st_windelaytime within w_ibs22i_approval
end type

type p_close from wt_vertpdf`p_close within w_ibs22i_approval
end type

type p_excel from wt_vertpdf`p_excel within w_ibs22i_approval
end type

type p_print from wt_vertpdf`p_print within w_ibs22i_approval
end type

type p_delete from wt_vertpdf`p_delete within w_ibs22i_approval
end type

type p_update from wt_vertpdf`p_update within w_ibs22i_approval
end type

type p_input from wt_vertpdf`p_input within w_ibs22i_approval
end type

type p_retrieve from wt_vertpdf`p_retrieve within w_ibs22i_approval
end type

type p_clear from wt_vertpdf`p_clear within w_ibs22i_approval
end type

type p_copy from wt_vertpdf`p_copy within w_ibs22i_approval
end type

type dw_c from wt_vertpdf`dw_c within w_ibs22i_approval
string title = "점검년월@보고주기@보고자"
string dataobject = "dc_ym_dddw3"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw | jugi', gaa.corp_gr, '%,전체,', 1, "")

end event

event dw_c::itemchanged;call super::itemchanged;IF AncestorReturnVALUE=1 THEN RETURN 1

CHOOSE CASE dwo.name
   CASE 'dddw'
      F_DDDWCTL (THIS, 'dddw2 | dddw', gaa.corp_gr, '%,전체,', 3, "self_check_jugi like '" + data + "' and (out_ymd is null OR to_char (add_months (out_ymd,1),'yyyymm') >= '" + Object.ym [1] + "')")
END CHOOSE
end event

event dw_c::itemchanged_next;call super::itemchanged_next;CHOOSE CASE name
   CASE 'ym'
      F_DDDWCTL (THIS, 'dddw2 | dddw', gaa.corp_gr, '%,전체,', 3, "self_check_jugi like '" + Object.dddw [1] + "' and (out_ymd is null OR to_char (add_months (out_ymd,1),'yyyymm') >= '" + Object.ym [1] + "')")
END CHOOSE
end event

type btn_update from wt_vertpdf`btn_update within w_ibs22i_approval
end type

type st_count from wt_vertpdf`st_count within w_ibs22i_approval
end type

type dw_list from wt_vertpdf`dw_list within w_ibs22i_approval
boolean visible = true
integer height = 2356
string dataobject = "d_ibs22i_approval"
boolean ibsetlist4tabudesign = true
string setlist4fontpointcolor = "file_no=1=e;file_no=2=c;file_no=3=a"
boolean eb_range_delcopy = false
boolean eb_null_line = false
end type

event dw_list::clicked;call super::clicked;IF row <= 0 OR dw_list.RowCount() <= 0 THEN
    RETURN
END IF

STRING	ls_path, ls_name, ls_check_file

BLOB	lb_file

BOOLEAN	lb_return

//ls_check_file = '||' + dw_c.object.ym [1] + dw_list.object.file_no [row]

IF IsNull(dw_list.object.file_no[row]) THEN
   return
ELSE
    ls_check_file = '||' + dw_c.object.ym[1] + String(dw_list.object.file_no[row])
END IF

CHOOSE CASE dwo.name
   CASE 'check_file1'
      ls_name = Object.check_file1 [row]
      ls_path = 'c:\down\' + Object.check_file1 [row]
      IF f_null (ls_name) OR is_pdf_file=ls_path THEN RETURN

      SELECTBLOB  data
        INTO  :lb_file
      FROM    inner_file t1
      WHERE   t1.corp_gr = :gaa.corp_gr
		  AND   t1.check_file = :ls_name||:ls_check_file||'1';
		
		IF	SQLCA.sqlcode ()=0	then
			lb_return = mo_.Hex2File (ls_path, SQLCA.is_HexFile)
			IF	NOT lb_return	Then
				f_messageBox ('ERR', '파일생성오류')
			End IF
		Else
         f_messageBox ('SQLCA', '첨부파일을 읽을 수 없습니다.')
         RETURN
		End IF
		
      ole_pdf.EVENT ue_retrieve (ls_path, 100)
      is_pdf_file = ls_path

   CASE 'check_file2'
      ls_name = Object.check_file2 [row]
      ls_path = 'c:\down\' + Object.check_file2 [row]
      IF f_null (ls_name) OR is_pdf_file=ls_path THEN RETURN

      SELECTBLOB  data
        INTO  :lb_file
      FROM    inner_file t1
      WHERE   t1.corp_gr = :gaa.corp_gr
		  AND   t1.check_file = :ls_name||:ls_check_file||'2';
		
		IF	SQLCA.sqlcode ()=0	then
			lb_return = mo_.Hex2File (ls_path, SQLCA.is_HexFile)
			IF	NOT lb_return	Then
				f_messageBox ('ERR', '파일생성오류')
			End IF
		Else
         f_messageBox ('SQLCA', '첨부파일을 읽을 수 없습니다.')
         RETURN
		End IF

      ole_pdf.EVENT ue_retrieve (ls_path, 100)
      is_pdf_file = ls_path

   CASE 'check_file3'
      ls_name = Object.check_file3 [row]
      ls_path = 'c:\down\' + Object.check_file3 [row]
      IF f_null (ls_name) OR is_pdf_file=ls_path THEN RETURN

      SELECTBLOB  data
        INTO  :lb_file
      FROM    inner_file t1
      WHERE   t1.corp_gr = :gaa.corp_gr
		  AND   t1.check_file = :ls_name||:ls_check_file||'3';
		
		IF	SQLCA.sqlcode ()=0	then
			lb_return = mo_.Hex2File (ls_path, SQLCA.is_HexFile)
			IF	NOT lb_return	Then
				f_messageBox ('ERR', '파일생성오류')
			End IF
		Else
         f_messageBox ('SQLCA', '첨부파일을 읽을 수 없습니다.')
         RETURN
		End IF

      ole_pdf.EVENT ue_retrieve (ls_path, 100)
      is_pdf_file = ls_path
END CHOOSE
end event

type st_move from wt_vertpdf`st_move within w_ibs22i_approval
integer height = 2356
end type

type ole_pdf from wt_vertpdf`ole_pdf within w_ibs22i_approval
integer height = 2356
end type

