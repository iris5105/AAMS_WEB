forward
global type w_ibs22g_approval from wt_treelist
end type
end forward

global type w_ibs22g_approval from wt_treelist
boolean eb_direct_retrieve = true
integer ii_dddw_width = 450
end type
global w_ibs22g_approval w_ibs22g_approval

type variables
STRING   is_bs_cd
end variables

event wue_lastopen;call super::wue_lastopen;dw_c.object.ymd [1] = f_gijunga_ymd ('-')
dw_c.object.dddw [1] = gnv_vari.is_user_id
end event

on w_ibs22g_approval.create
int iCurrent
call super::create
end on

on w_ibs22g_approval.destroy
call super::destroy
end on

event ue_treeview;call super::ue_treeview;STRING	ls_check_buseo, ls_nm, ls_sqlsyntax1, ls_sqlsyntax2

DEC	ldc_count

LONG	ll_handle, lR1, lj1, lR2, lj2

Datetime	ldt, ldt_check_ymd

aDS_jTier	lds_jtier1, lds_jtier2

treeviewitem	ltvi_item

SELECT  min (check_ymd)
  INTO  :ldt
FROM    inner_check t1
WHERE   conf_sb_cd is null;

ldt = SQLCA.getitemdatetime (1)

ls_sqlsyntax1 = " SELECT  DISTINCT check_ymd " &
              + " FROM    inner_check t1 " &
              + " WHERE   t1.corp_gr = '" + gaa.corp_gr + "' " &
				  + "   AND   t1.check_ymd >= '" + string (ldt,'yyyy.mm.dd') + "'  " &
              + "   AND   conf_sb_cd is null " &
              + " ORDER BY  1 "

tv_tree.setredraw (FALSE)

ll_handle = tv_tree.finditem(roottreeitem!, 0)
DO WHILE ll_handle > 0
   tv_tree.deleteitem (ll_handle)
   ll_handle = tv_tree.finditem(roottreeitem!, ll_handle)
loop

lR1 = SQLCA.sql2ds (classname(), ls_sqlsyntax1, lds_jtier1, 'rs')

ihandle = 0
ll_handle = 0

FOR  lj1 = 1  TO  lR1
   ldt_check_ymd = lds_jtier1.getitemdatetime (lj1, 1)

   ltvi_item.data = string (ldt_check_ymd,'yyyy.mm.dd') + '~t' + ls_check_buseo
   ltvi_item.label = string (ldt_check_ymd,'yyyy.mm.dd')
   ltvi_item.PictureIndex = 1
   ltvi_item.SelectedPictureIndex = 2
   ltvi_item.children = TRUE
   ll_handle = tv_tree.InsertItemLast (0, ltvi_item)

	ls_sqlsyntax2 = "      SELECT  t1.check_buseo " &
					  + "            , t2.sebu_cd_nm " &
					  + "            , count ( *) " &
					  + "      FROM    inner_check t1 " &
					  + "            , szx1gr t2 " &
					  + "      WHERE  t1.corp_gr = '" + gaa.corp_gr + "' " &
				      + "          AND   t1.check_ymd = '" + string (ldt_check_ymd,'yyyy.mm.dd') + "'  " &
					  + "      	   AND  t2.corp_gr = t1.corp_gr " &
					  + "          AND   t2.gr_cd   = 'BS5' " &
					  + "          AND   t2.sebu_cd   = t1.check_buseo " &
					  + "          AND   conf_sb_cd is null " &
					  + "      GROUP BY  t1.check_buseo " &
					  + "              , t2.sebu_cd_nm " &
					  + "      ORDER BY  1 "
				
	lR2 = SQLCA.sql2ds (classname(), ls_sqlsyntax2, lds_jtier2, 'rs')

	FOR  lj2 = 1  TO  lR2
		ls_check_buseo = lds_jtier2.getitemstring (lj2, 1)
		ls_nm          = lds_jtier2.getitemstring (lj2, 2)
		ldc_count      = lds_jtier2.getitemnumber (lj2, 3)
		
      ltvi_item.data = string (ldt_check_ymd,'yyyy.mm.dd') + '~t' + ls_check_buseo
      ltvi_item.label = ls_check_buseo + ' ' + ls_nm + ' 미확인 건수 : ' + F_NTRIM (ldc_count, 0, 0)
      ltvi_item.PictureIndex = 1
      ltvi_item.SelectedPictureIndex = 2
      ltvi_item.children = FALSE
      tv_tree.InsertItemLast (ll_handle, ltvi_item)
	NEXT
NEXT

tv_tree.SetFirstVisible (1)

ll_handle = tv_tree.finditem(roottreeitem!, 0)
dw_list.uf_retrieveend ('', 0, FALSE)  // 자료건수가 없는경우
DO WHILE  ll_handle > 0
   tv_tree.expandall (ll_handle)
   ll_handle = tv_tree.finditem (NextTreeItem!, ll_handle)
LOOP

tv_tree.setredraw (TRUE)

tv_tree.POST selectitem (2)
end event

event wue_retrieve;call super::wue_retrieve;POST EVENT ue_treeview ()
end event

type lb_dirlist from wt_treelist`lb_dirlist within w_ibs22g_approval
end type

type ln_templeft from wt_treelist`ln_templeft within w_ibs22g_approval
end type

type ln_tempbuttom from wt_treelist`ln_tempbuttom within w_ibs22g_approval
end type

type ln_temptop from wt_treelist`ln_temptop within w_ibs22g_approval
end type

type ln_tempbutton from wt_treelist`ln_tempbutton within w_ibs22g_approval
end type

type ln_tempstart from wt_treelist`ln_tempstart within w_ibs22g_approval
end type

type ln_cond1_yline from wt_treelist`ln_cond1_yline within w_ibs22g_approval
end type

type ln_dw1_yline from wt_treelist`ln_dw1_yline within w_ibs22g_approval
end type

type ln_cond2_yline from wt_treelist`ln_cond2_yline within w_ibs22g_approval
end type

type ln_dw2_yline from wt_treelist`ln_dw2_yline within w_ibs22g_approval
end type

type ln_tempright from wt_treelist`ln_tempright within w_ibs22g_approval
integer endy = 2984
end type

type uo_navi from wt_treelist`uo_navi within w_ibs22g_approval
end type

type ln_temptop_shadow from wt_treelist`ln_temptop_shadow within w_ibs22g_approval
end type

type st_windelaytime from wt_treelist`st_windelaytime within w_ibs22g_approval
end type

type p_close from wt_treelist`p_close within w_ibs22g_approval
end type

type p_excel from wt_treelist`p_excel within w_ibs22g_approval
end type

type p_print from wt_treelist`p_print within w_ibs22g_approval
end type

type p_delete from wt_treelist`p_delete within w_ibs22g_approval
end type

type p_update from wt_treelist`p_update within w_ibs22g_approval
end type

type p_input from wt_treelist`p_input within w_ibs22g_approval
end type

type p_retrieve from wt_treelist`p_retrieve within w_ibs22g_approval
end type

type p_clear from wt_treelist`p_clear within w_ibs22g_approval
end type

type p_copy from wt_treelist`p_copy within w_ibs22g_approval
end type

type dw_c from wt_treelist`dw_c within w_ibs22g_approval
integer x = 59
string title = "확인일자@확인자"
string dataobject = "dc_ymd_dddw"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (THIS, 'dddw | sb_cd', gaa.corp_gr, '', 1, "(out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )
end event

type btn_update from wt_treelist`btn_update within w_ibs22g_approval
end type

type st_count from wt_treelist`st_count within w_ibs22g_approval
end type

type dw_list from wt_treelist`dw_list within w_ibs22g_approval
integer x = 2062
integer width = 3369
integer height = 2248
string dataobject = "d_ibs22g_approval"
boolean ibsetlist4singleselect = false
boolean ibsetlist4multiselect = true
boolean ibsetlist4tabudesign = true
boolean eb_range_delcopy = false
boolean eb_new_false = true
boolean eb_copy_false = true
boolean eb_delete_false = true
boolean eb_null_line = false
end type

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;f_dddwctl (THIS, 'inner_gr', gaa.corp_gr, '', 10, '')
end event

event dw_list::itemchanged;call super::itemchanged;IF AncestorReturnValue=1 THEN RETURN 1

IF dwo.name='conf_check'   Then
   IF data='1' Then
      Object.conf_sb_cd [row] = gnv_vari.is_user_id
      Object.conf_dt [row] = f_sysdate ('')
   Else
      Object.conf_sb_cd [row] = null_s
      Object.conf_dt [row] = null_dt
   End IF
End IF
end event

event dw_list::clicked;call super::clicked;STRING	ls_check_file

BLOB	lb_file

BOOLEAN	lb_return

str_clob	lclob

CHOOSE CASE dwo.name
   CASE 'p_open1','p_open2','p_open3','p_open4','p_open5'
      ls_check_file = getitemstring (row, 'check_file' + MID (string (dwo.name),7))

      SELECTBLOB  data
        INTO  :lb_file
      FROM    inner_file t1
      WHERE   t1.corp_gr = :gaa.corp_gr
		  AND   t1.check_file = :ls_check_file;
		
		IF	SQLCA.sqlcode ()=0	then
			SELECT  :ls_check_file || NVL(check_ext,'')
			  INTO  :ls_check_file
			FROM    inner_file  t1
			WHERE   t1.corp_gr = :gaa.corp_gr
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
   CASE 'conf_answer'
      lclob.title = '점검미비 상세내용'
      lclob.text = Object.conf_answer [row]
      OpenWithParm (w_clob, lclob)
      lclob = message.PowerObjectParm
      IF NOT ISvalid (lclob) THEN RETURN
      IF lclob.text='cancel' THEN RETURN
      Object.conf_answer [row] = lclob.text
END CHOOSE
end event

event dw_list::ue_retrieve;call super::ue_retrieve;STRING   la_data []

f_get_array (itvi_item.data, '~t', la_data)

dw_list.retrieve (datetime (date (la_data [1])), la_data [2])
end event

event dw_list::buttonclicked;call super::buttonclicked;LONG ll

FOR  ll = row  TO  rowcount ()
   IF Object.inner_gr [row]=Object.inner_gr [ll] And Object.conf_check [ll]='0' And Object.check_ok [ll]='1'   Then
      Object.conf_check [ll] = '1'
      Object.conf_sb_cd [ll] = gnv_vari.is_user_id
      Object.conf_dt [ll] = f_sysdate ('')
   End IF
NEXT
POST EVENT ue_setenabled (eb_new_false, eb_copy_false, eb_delete_false)
end event

type p_2 from wt_treelist`p_2 within w_ibs22g_approval
end type

type st_3 from wt_treelist`st_3 within w_ibs22g_approval
string text = "승인부서 목록"
end type

type tv_tree from wt_treelist`tv_tree within w_ibs22g_approval
integer width = 1989
integer height = 2248
string picturename[] = {"Tab!","..\img\controls\u_favicon\favicon_04.ico"}
end type

type st_move from wt_treelist`st_move within w_ibs22g_approval
integer x = 2043
integer height = 2248
end type

