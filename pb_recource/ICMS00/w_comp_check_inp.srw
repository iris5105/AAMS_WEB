forward
global type w_comp_check_inp from wt_vertshare
end type
end forward

global type w_comp_check_inp from wt_vertshare
boolean eb_direct_retrieve = true
end type
global w_comp_check_inp w_comp_check_inp

on w_comp_check_inp.create
int iCurrent
call super::create
end on

on w_comp_check_inp.destroy
call super::destroy
end on

event wue_lastopen;call super::wue_lastopen;dw_c.object.dddw [1] = '%'
end event

event wue_retrieve;call super::wue_retrieve;dw_List.retrieve (dw_c.object.dddw [1])
end event

type lb_dirlist from wt_vertshare`lb_dirlist within w_comp_check_inp
end type

type ln_templeft from wt_vertshare`ln_templeft within w_comp_check_inp
end type

type ln_tempbuttom from wt_vertshare`ln_tempbuttom within w_comp_check_inp
end type

type ln_temptop from wt_vertshare`ln_temptop within w_comp_check_inp
end type

type ln_tempbutton from wt_vertshare`ln_tempbutton within w_comp_check_inp
end type

type ln_tempstart from wt_vertshare`ln_tempstart within w_comp_check_inp
end type

type ln_cond1_yline from wt_vertshare`ln_cond1_yline within w_comp_check_inp
end type

type ln_dw1_yline from wt_vertshare`ln_dw1_yline within w_comp_check_inp
end type

type ln_cond2_yline from wt_vertshare`ln_cond2_yline within w_comp_check_inp
end type

type ln_dw2_yline from wt_vertshare`ln_dw2_yline within w_comp_check_inp
end type

type ln_tempright from wt_vertshare`ln_tempright within w_comp_check_inp
end type

type uo_navi from wt_vertshare`uo_navi within w_comp_check_inp
end type

type ln_temptop_shadow from wt_vertshare`ln_temptop_shadow within w_comp_check_inp
end type

type st_windelaytime from wt_vertshare`st_windelaytime within w_comp_check_inp
end type

type st_top_rect from wt_vertshare`st_top_rect within w_comp_check_inp
end type

type p_close from wt_vertshare`p_close within w_comp_check_inp
end type

type p_excel from wt_vertshare`p_excel within w_comp_check_inp
end type

type p_print from wt_vertshare`p_print within w_comp_check_inp
end type

type p_delete from wt_vertshare`p_delete within w_comp_check_inp
end type

type p_update from wt_vertshare`p_update within w_comp_check_inp
end type

type p_input from wt_vertshare`p_input within w_comp_check_inp
end type

type p_retrieve from wt_vertshare`p_retrieve within w_comp_check_inp
end type

type p_clear from wt_vertshare`p_clear within w_comp_check_inp
end type

type p_copy from wt_vertshare`p_copy within w_comp_check_inp
end type

type dw_c from wt_vertshare`dw_c within w_comp_check_inp
string dataobject = "d_comp_check_inp_c"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw | bs_cd', gaa.corp_gr, '%,전체,', 2, '')
end event

type btn_update from wt_vertshare`btn_update within w_comp_check_inp
end type

type st_count from wt_vertshare`st_count within w_comp_check_inp
end type

type dw_list from wt_vertshare`dw_list within w_comp_check_inp
string dataobject = "d_comp_check_1"
string setlist4fontpointcolor = "inp_gb=I=e;use_yn=N=c"
boolean eb_range_delcopy = false
boolean eb_always_1_insert = true
end type

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;//UF_DDDWCTL (THIS, 'bs_cd', dw_master, 'bs_cd', '', 1, '')
//UF_DDDWCTL (THIS, 'comp_ck', dw_master, 'comp_ck', '', 1, '')
//UF_DDDWCTL (THIS, 'job_sb_cd', dw_master, 'job_sb_cd', '', 1, '')
//UF_DDDWCTL (THIS, 'conf_sb_cd', dw_master, 'conf_sb_cd', '', 1, '')
//UF_DDDWCTL (THIS, 'sb_cd', dw_master, 'sb_cd', '', 1, '')
end event

event dw_list::doubleclicked;call super::doubleclicked;IF	dwo.type='column'	Then
	CHOOSE CASE dwo.name
		CASE 'bs_cd'
			IF NOT f_null (object.bs_cd [row])	THEN
				IF 	f_messageBox ('INFO2', '담당 부서 정보를 삭제하시겠습니까?')=1	THEN	
						object.bs_cd [row] = null_s
				END IF
			END IF			
		CASE 'job_sb_cd'
			IF NOT f_null (object.job_sb_cd [row])	THEN
				IF 	f_messageBox ('INFO2', '보고서 작성자(담당자) 정보를 삭제하시겠습니까?')=1	THEN	
						object.job_sb_cd [row] = null_s
				END IF
			END IF
		CASE 'conf_sb_cd'
			IF NOT f_null (object.conf_sb_cd [row])	THEN			
				IF 	f_messageBox ('INFO2', '보고서 확인자 정보를 삭제하시겠습니까?')=1	THEN	
						object.conf_sb_cd [row] = null_s
				END IF
			END IF				
	END CHOOSE
End IF

f_MicroHelp ('처리가 완료되었습니다...')
end event

event dw_list::buttonup;call super::buttonup;IF row=0	THEN RETURN

IF dwo.name = 'p_file'	Then
	str_parameter	sp
	
	STRING	ls_key
	
	IF f_null (dw_list.object.file_key [row])	Then
		ls_key = string (f_sysdate (''), 'yyyymmddhhmmss') + gaa.login
		dw_list.object.file_key [row] = ls_key
	End IF
	
	sp.str [1] = dw_list.object.file_key [row]
	IF ib_managedata	Then
		sp.str [2] = '11111'
	Else
		sp.str [2] = '00111'
	End IF
	
	openwithparm (w_file_manage, sp)
	
	IF f_notnull(message.stringparm)	Then
		dw_list.object.file_count [row] = long (message.stringparm)
	End IF
	
	post event wue_update ()
End IF
end event

type dw_master from wt_vertshare`dw_master within w_comp_check_inp
string dataobject = "d_comp_check_2"
end type

event dw_master::doubleclicked;call super::doubleclicked;IF	dwo.type='column'	Then
	CHOOSE CASE dwo.name
		CASE 'bs_cd'
			IF NOT f_null (object.bs_cd [row])	THEN
				IF 	f_messageBox ('INFO2', '담당 부서 정보를 삭제하시겠습니까?')=1	THEN	
						object.bs_cd [row] = null_s
				END IF
			END IF			
		CASE 'job_sb_cd'
			IF NOT f_null (object.job_sb_cd [row])	THEN
				IF 	f_messageBox ('INFO2', '보고서 작성자(담당자) 정보를 삭제하시겠습니까?')=1	THEN	
						object.job_sb_cd [row] = null_s
				END IF
			END IF
		CASE 'conf_sb_cd'
			IF NOT f_null (object.conf_sb_cd [row])	THEN			
				IF 	f_messageBox ('INFO2', '보고서 확인자 정보를 삭제하시겠습니까?')=1	THEN	
						object.conf_sb_cd [row] = null_s
				END IF
			END IF				
	END CHOOSE
End IF

f_MicroHelp ('처리가 완료되었습니다...')
end event

event dw_master::buttonup;call super::buttonup;IF row=0	THEN RETURN

IF dwo.name = 'p_file'	Then
	str_parameter	sp
	
	STRING	ls_key
	
	IF f_null (dw_list.object.file_key [row])	Then
		ls_key = string (f_sysdate (''), 'yyyymmddhhmmss') + gaa.login
		dw_list.object.file_key [row] = ls_key
	End IF
	
	sp.str [1] = dw_list.object.file_key [row]
	IF ib_managedata	Then
		sp.str [2] = '11111'
	Else
		sp.str [2] = '00111'
	End IF
	
	openwithparm (w_file_manage, sp)
	
	IF f_notnull(message.stringparm)	Then
		dw_list.object.file_count [row] = long (message.stringparm)
	End IF
	
	post event wue_update ()
End IF
end event

type st_move from wt_vertshare`st_move within w_comp_check_inp
end type

