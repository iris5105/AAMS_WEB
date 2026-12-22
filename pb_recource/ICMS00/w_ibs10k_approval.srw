forward
global type w_ibs10k_approval from wt_vertshare
end type
end forward

global type w_ibs10k_approval from wt_vertshare
boolean eb_direct_retrieve = true
end type
global w_ibs10k_approval w_ibs10k_approval

type variables
DateTime idt_gijun
end variables

event open;call super::open;SELECT  :idt_workdate - 7
  INTO  :idt_gijun
FROM    dual;
end event

event wue_lastopen;call super::wue_lastopen;dw_c.object.fymd [1] = f_sysdate ('yyyy')
dw_c.object.tymd [1] = idt_workdate
dw_c.object.dddw [1] = '%'
end event

on w_ibs10k_approval.create
int iCurrent
call super::create
end on

on w_ibs10k_approval.destroy
call super::destroy
end on

event wue_retrieve;call super::wue_retrieve;dw_List.retrieve (dw_c.object.fymd [1], dw_c.object.tymd [1], idt_gijun, dw_c.object.dddw [1])
end event

type lb_dirlist from wt_vertshare`lb_dirlist within w_ibs10k_approval
end type

type ln_templeft from wt_vertshare`ln_templeft within w_ibs10k_approval
end type

type ln_tempbuttom from wt_vertshare`ln_tempbuttom within w_ibs10k_approval
end type

type ln_temptop from wt_vertshare`ln_temptop within w_ibs10k_approval
end type

type ln_tempbutton from wt_vertshare`ln_tempbutton within w_ibs10k_approval
end type

type ln_tempstart from wt_vertshare`ln_tempstart within w_ibs10k_approval
end type

type ln_cond1_yline from wt_vertshare`ln_cond1_yline within w_ibs10k_approval
end type

type ln_dw1_yline from wt_vertshare`ln_dw1_yline within w_ibs10k_approval
end type

type ln_cond2_yline from wt_vertshare`ln_cond2_yline within w_ibs10k_approval
end type

type ln_dw2_yline from wt_vertshare`ln_dw2_yline within w_ibs10k_approval
end type

type ln_tempright from wt_vertshare`ln_tempright within w_ibs10k_approval
end type

type uo_navi from wt_vertshare`uo_navi within w_ibs10k_approval
end type

type ln_temptop_shadow from wt_vertshare`ln_temptop_shadow within w_ibs10k_approval
end type

type st_windelaytime from wt_vertshare`st_windelaytime within w_ibs10k_approval
end type

type st_top_rect from wt_vertshare`st_top_rect within w_ibs10k_approval
end type

type p_close from wt_vertshare`p_close within w_ibs10k_approval
end type

type p_excel from wt_vertshare`p_excel within w_ibs10k_approval
end type

type p_print from wt_vertshare`p_print within w_ibs10k_approval
end type

type p_delete from wt_vertshare`p_delete within w_ibs10k_approval
end type

type p_update from wt_vertshare`p_update within w_ibs10k_approval
end type

type p_input from wt_vertshare`p_input within w_ibs10k_approval
end type

type p_retrieve from wt_vertshare`p_retrieve within w_ibs10k_approval
end type

type p_clear from wt_vertshare`p_clear within w_ibs10k_approval
end type

type p_copy from wt_vertshare`p_copy within w_ibs10k_approval
end type

type dw_c from wt_vertshare`dw_c within w_ibs10k_approval
string tag = "※ 내부통제기준 제47조에 의거하여 대내(외) 해당 업무 회의 및 통신에 관한 사항을 보고함."
string title = "등록구간@등록부서"
string dataobject = "dc_ftymd_dddw"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw', gaa.corp_gr, '%,전체,', 2, '')
end event

type btn_update from wt_vertshare`btn_update within w_ibs10k_approval
end type

type st_count from wt_vertshare`st_count within w_ibs10k_approval
end type

type dw_list from wt_vertshare`dw_list within w_ibs10k_approval
string dataobject = "d_ibs10k_approval"
boolean eb_range_delcopy = false
boolean eb_always_1_insert = true
boolean eb_new_false = true
boolean eb_copy_false = true
boolean eb_delete_false = true
boolean eb_null_line = false
end type

event dw_list::clicked;call super::clicked;DateTime ldt

LONG  lo

DEC   ldc_seq

STRING   ls_path, ls_file

BLOB  lb_file

//CHOOSE CASE dwo.name
//   CASE 'p_clip'
//		ldt = Object.ymd [row]
//		ldc_seq = Object.meet_seq [row]
//      IF GetFileOpenName ("첨부파일 선택", ls_path, ls_file, '', "All Files (*.*),*.*", gicam.excel, 1)<>1 THEN RETURN
//
//      IF f_notnull (Object.fexp [row]) Then
//         IF f_messageBox ('INFO','기존 파일을 변경 하시겠습니까?')=2 THEN RETURN
//      Else
//         INSERT INTO  meet_file (
//                      ymd                              /* _1: */
//                    , meet_seq )                       /* _2: */
//         VALUES ( :ldt                                       /* _1: */
//                , :ldc_seq                                   /* _2: */
//                );
//         IF SQLCA.SQLCode<>0  Then
//            f_messageBox ('SQLCA', 'INSERT meet_file')
//            RETURN
//         End IF
//      End IF
//      Object.fexp [row] = MID (ls_file, LASTPOS (ls_file,'.'))
//
//      lo = FileOpen (ls_path, StreamMode!, Read!, Shared!)
//      FileReadEx (lo, lb_file)
//      FileClose (lo)
//
//      UPDATEBLOB  meet_file
//         SET  load_file = :lb_file
//      WHERE   ymd      = :ldt
//        AND   meet_seq = :ldc_seq;
//      IF SQLCA.SQLCode<>0  Then
//         f_messageBox ('SQLCA', 'UPDATEBLOB meet_meet')
//         RETURN
//      End IF
//      f_microhelp (ls_path + '...load')
//
//   CASE 'p_fexp'
//		ldt = Object.ymd [row]
//		ldc_seq = Object.meet_seq [row]
//      ls_file = 'c:\down\' + string (ldt,'yyyymmdd') + string (ldc_seq) + '.' + Object.fexp [row]
//
//      SELECTBLOB  load_file
//        INTO  :lb_file
//      FROM    meet_file t1
//      WHERE   t1.ymd      = :ldt
//        AND   t1.meet_seq = :ldc_seq;
//      IF SQLCA.SQLCode<>0  Then
//         f_messageBox ('SQLCA', '첨부파일을 읽을 수 없습니다.')
//         RETURN
//      End IF
//
//      lo = FileOpen (ls_file, StreamMode!, Write!, LockWrite!, Replace!)
//      FileWriteEx (lo, lb_file)
//      FileClose (lo)
//
//      ShellExecute (handle (THIS), 'open', ls_file, '', 'c:\down', 1)
//      ChangeDirectory (gnv_vari.basepath)
//END CHOOSE
end event

event dw_list::ue_deletestart;call super::ue_deletestart;DateTime ldt

DEC   ldc_seq

ldt = Object.ymd [iRow]
ldc_seq = Object.meet_seq [iRow]
//
//DELETE  meet_file
//WHERE   ymd      = :ldt
//  AND   meet_seq = :ldc_seq;
//IF SQLCA.SQLCode<>0  Then
//   f_messageBox ('SQLCA', 'DELETE meet_file')
//   RETURN 1
//End IF
RETURN 0
end event

event dw_list::ue_insertstart;call super::ue_insertstart;DEC	ldc_seq

//SELECT  MEET_SEQ.nextval
//  INTO  :ldc_seq
//FROM    dual;

// 공통사항
uf_SetColumn ('ymd', f_sysdate_str ('yyyy.mm.dd hh:mm'))
uf_SetColumn ('meet_seq', string (ldc_seq))
uf_SetColumn ('sb_cd', gnv_vari.is_user_id)
uf_SetColumn ('sb_nm', gnv_vari.is_user_nm)

POST SetColumn ('ymd')

RETURN 0
end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'sb_cd', gaa.corp_gr, '', 1, '')
F_DDDWCTL (THIS, 'conf_sb_cd', gaa.corp_gr, '', 1, '')
end event

event dw_list::ue_protect;call super::ue_protect;IF PosA ('admin,221,256',gnv_vari.is_user_id)>0 OR f_null (Object.conf_ymd [row]) Then		
	dw_List.uf_protect (row, dw_List.ia_protect [1], TRUE, FALSE, TRUE)
	dw_master.uf_protect (row, dw_master.ia_protect [1], TRUE, FALSE, TRUE)
Else
	dw_List.uf_protect (row, dw_List.ia_protect [2], TRUE, FALSE, FALSE)
	dw_master.uf_protect (row, dw_master.ia_protect [2], TRUE, FALSE, FALSE)
End IF
end event

event dw_list::itemchanged;call super::itemchanged;IF AncestorReturnVALUE=1 THEN RETURN 1
IF dwo.name='conf'	Then
   IF data='0'   Then
      Object.conf_sb_cd [row] = null_s
      Object.conf_ymd [row] = null_dt
	Else
      Object.conf_sb_cd [row] = gnv_vari.is_user_id
      Object.conf_ymd [row] = f_sysdate ('')
   End IF
End IF
end event

type dw_master from wt_vertshare`dw_master within w_ibs10k_approval
string dataobject = "d_ibs10k2"
end type

event dw_master::clicked;call super::clicked;DateTime ldt

LONG  lo

DEC   ldc_seq

STRING   ls_path, ls_file

BLOB  lb_file

//CHOOSE CASE dwo.name
//   CASE 'p_clip'
//		ldt = Object.ymd [row]
//		ldc_seq = Object.meet_seq [row]
//      IF GetFileOpenName ("첨부파일 선택", ls_path, ls_file, '', "All Files (*.*),*.*", gicam.excel, 1)<>1 THEN RETURN
//
//      IF f_notnull (Object.fexp [row]) Then
//         IF f_messageBox ('INFO',string(ldc_seq) + ' ' + '기존 파일을 변경 하시겠습니까?')=2 THEN RETURN
//      Else
//         INSERT INTO  meet_file (
//                      ymd                              /* _1: */
//                    , meet_seq )                       /* _2: */
//         VALUES ( :ldt                                       /* _1: */
//                , :ldc_seq                                   /* _2: */
//                );
//         IF SQLCA.SQLCode<>0  Then
//            f_messageBox ('SQLCA', 'INSERT meet_file')
//            RETURN
//         End IF
//      End IF
//      Object.fexp [row] = MID (ls_file, LASTPOS (ls_file,'.'))
//
//      lo = FileOpen (ls_path, StreamMode!, Read!, Shared!)
//      FileReadEx (lo, lb_file)
//      FileClose (lo)
////     messagebox ('',string(ldt))
//      UPDATEBLOB  meet_file
//         SET  load_file = :lb_file
//      WHERE   ymd      = :ldt
//        AND   meet_seq = :ldc_seq;
//      IF SQLCA.SQLCode<>0  Then
//         f_messageBox ('SQLCA', 'UPDATEBLOB meet_meet')
//         RETURN
//      End IF
//      f_microhelp (ls_path + '...load')
//
//   CASE 'p_fexp'
//		ldt = Object.ymd [row]
//		ldc_seq = Object.meet_seq [row]
//      ls_file = 'c:\down\' + string (ldt,'yyyymmdd') + string (ldc_seq) + '.' + Object.fexp [row]
//
//      SELECTBLOB  load_file
//        INTO  :lb_file
//      FROM    meet_file t1
//      WHERE   t1.ymd      = :ldt
//        AND   t1.meet_seq = :ldc_seq;
//      IF SQLCA.SQLCode<>0  Then
//         f_messageBox ('SQLCA', '첨부파일을 읽을 수 없습니다.')
//         RETURN
//      End IF
//
//      lo = FileOpen (ls_file, StreamMode!, Write!, LockWrite!, Replace!)
//      FileWriteEx (lo, lb_file)
//      FileClose (lo)
//
//      ShellExecute (handle (THIS), 'open', ls_file, '', 'c:\down', 1)
//      ChangeDirectory (gnv_vari.basepath)
//END CHOOSE
end event

event dw_master::itemchanged;call super::itemchanged;IF	AncestorReturnValue=1 THEN RETURN 1

CHOOSE CASE dwo.name
	CASE 'ymd'
		// 회의일시 등록시 첨부파일이 있다면 일자 수정 	2020.04.09
		IF	f_notnull (Object.fexp [row])	Then
			Datetime ldt_data			
			DEC   ldc_seq

			ldt_data = Datetime (data)
			ldc_seq = Object.meet_seq [row]
			
//			UPDATE  meet_file
//				SET  ymd = :ldt_data
//			WHERE   meet_seq = :ldc_seq;
//			IF SQLCA.SQLCode<>0  Then
//				f_messageBox ('SQLCA', 'UPDATEBLOB meet_meet')
//				RETURN
//			End IF
		ELSE
			RETURN 1
		End IF

END CHOOSE

end event

type st_move from wt_vertshare`st_move within w_ibs10k_approval
end type

