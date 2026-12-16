forward
global type w_ibs21f_approval from wt_vertole
end type
end forward

global type w_ibs21f_approval from wt_vertole
boolean eb_direct_retrieve = true
integer ii_dddw_width = 450
integer ii_dddw_width2 = 500
end type
global w_ibs21f_approval w_ibs21f_approval

on w_ibs21f_approval.create
int iCurrent
call super::create
end on

on w_ibs21f_approval.destroy
call super::destroy
end on

event wue_retrieve;call super::wue_retrieve;dw_list.retrieve (gaa.corp_gr, dw_c.object.fr_ym [1], dw_c.object.to_ym [1], dw_c.object.dddw [1])
end event

event wue_lastopen;call super::wue_lastopen;dw_c.object.fr_ym [1] = string (f_sysdate ('yyyy'),'yyyymm')
dw_c.object.to_ym [1] = string (idt_workdate,'yyyymm')
dw_c.object.dddw [1] = '%'

dw_list.setcolumn('conf_ymd')
end event

type lb_dirlist from wt_vertole`lb_dirlist within w_ibs21f_approval
end type

type ln_templeft from wt_vertole`ln_templeft within w_ibs21f_approval
end type

type ln_tempbuttom from wt_vertole`ln_tempbuttom within w_ibs21f_approval
end type

type ln_temptop from wt_vertole`ln_temptop within w_ibs21f_approval
end type

type ln_tempbutton from wt_vertole`ln_tempbutton within w_ibs21f_approval
end type

type ln_tempstart from wt_vertole`ln_tempstart within w_ibs21f_approval
end type

type ln_cond1_yline from wt_vertole`ln_cond1_yline within w_ibs21f_approval
end type

type ln_dw1_yline from wt_vertole`ln_dw1_yline within w_ibs21f_approval
end type

type ln_cond2_yline from wt_vertole`ln_cond2_yline within w_ibs21f_approval
end type

type ln_dw2_yline from wt_vertole`ln_dw2_yline within w_ibs21f_approval
end type

type ln_tempright from wt_vertole`ln_tempright within w_ibs21f_approval
integer endy = 2984
end type

type uo_navi from wt_vertole`uo_navi within w_ibs21f_approval
end type

type ln_temptop_shadow from wt_vertole`ln_temptop_shadow within w_ibs21f_approval
end type

type st_windelaytime from wt_vertole`st_windelaytime within w_ibs21f_approval
end type

type p_close from wt_vertole`p_close within w_ibs21f_approval
end type

type p_excel from wt_vertole`p_excel within w_ibs21f_approval
end type

type p_print from wt_vertole`p_print within w_ibs21f_approval
end type

type p_delete from wt_vertole`p_delete within w_ibs21f_approval
end type

type p_update from wt_vertole`p_update within w_ibs21f_approval
end type

type p_input from wt_vertole`p_input within w_ibs21f_approval
end type

type p_retrieve from wt_vertole`p_retrieve within w_ibs21f_approval
end type

type p_clear from wt_vertole`p_clear within w_ibs21f_approval
end type

type p_copy from wt_vertole`p_copy within w_ibs21f_approval
end type

type dw_c from wt_vertole`dw_c within w_ibs21f_approval
string title = "등록구간@등록사원"
string dataobject = "dc_ftmm_dddw2"
end type

event dw_c::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL (THIS, 'dddw | sb_cd', gaa.corp_gr, '%,전체,', 9, "(out_ymd is null OR last_day (add_months (out_ymd,1))>'" + string (idt_workdate,'yyyy.mm.dd') + "')" )
end event

event dw_c::ue_valid;call super::ue_valid;// 311김범수,334심주희대리 변경 2021.10.01 (준감요청사항, 2020.4.23)
ib_managedata = (PosA ('221,256,311,334,admin',gnv_vari.is_user_id)>0)
RETURN TRUE
end event

type btn_update from wt_vertole`btn_update within w_ibs21f_approval
end type

type st_count from wt_vertole`st_count within w_ibs21f_approval
end type

type dw_list from wt_vertole`dw_list within w_ibs21f_approval
boolean visible = true
integer height = 2356
string dataobject = "d_ibs21f_approval"
boolean eb_null_line = false
end type

event dw_list::itemchanged;call super::itemchanged;IF AncestorReturnVALUE=1 THEN RETURN 1

DateTime ldt_ymd, ldt_conf_dt

STRING   ls_sb_cd, ls_tr_co_cd, ls_geajwa_no

ldt_ymd     = Object.ymd [row]
ldt_conf_dt = Object.conf_ymd [row]
ls_sb_cd    = Object.sb_cd [row]
ls_tr_co_cd = Object.tr_co_cd [row]
ls_geajwa_no = Object.geajwa_no [row]

CHOOSE CASE dwo.name
   CASE 'hsj'
      IF data='1' Then
         ldt_conf_dt = f_sysdate ('')
         UPDATE  comp4ma_sajun_tr
            SET  conf_dt = :ldt_conf_dt
         WHERE   corp_gr   = :gaa.corp_gr
			  AND   ymd       = :ldt_ymd
           AND   sb_cd     = :ls_sb_cd
           AND   tr_co_cd  = :ls_tr_co_cd
           AND   geajwa_no = :ls_geajwa_no
           AND   conf_dt is null;

         Object.conf_ymd [row] = ldt_conf_dt
         Object.conf_sb_cd [row] = gnv_vari.is_user_id
      Else
         UPDATE  comp4ma_sajun_tr
            SET  conf_dt = NULL
         WHERE   corp_gr   = :gaa.corp_gr
			  AND   ymd       = :ldt_ymd
           AND   sb_cd     = :ls_sb_cd
           AND   tr_co_cd  = :ls_tr_co_cd
           AND   geajwa_no = :ls_geajwa_no
           AND   conf_dt   = :ldt_conf_dt;

         Object.conf_ymd [row]   = null_dt
         Object.conf_sb_cd [row] = null_s
      End IF

   CASE 'conf_gb'
      IF data='2' Then        // 반려
         SetColumn ('bigo')
      Else                    // 승인
         SetColumn ('hsj')
      End IF
END CHOOSE

end event

event dw_list::ue_dddw_retrieve;call super::ue_dddw_retrieve;F_DDDWCTL  (THIS, 'jc_cd', gaa.corp_gr, '', 1, '')
F_DDDWCTL  (THIS, 'bs_cd', gaa.corp_gr, '', 1, '')
F_DDDWCTL  (THIS, 'meme_gb', gaa.corp_gr, '', 1, '')
F_DDDWCTL  (THIS, 'geajwa_gb', gaa.corp_gr, '', 1, '')
F_DDDWCTL  (THIS, 'y1_gb', gaa.corp_gr, '', 1, '')
F_DDDWCTL  (THIS, 'conf_gb', gaa.corp_gr, '', 1, '')
F_DDDWCTL  (THIS, 'sangp_gb', gaa.corp_gr, '', 1, '')
end event

type st_move from wt_vertole`st_move within w_ibs21f_approval
integer height = 2356
end type

type ole_rd from wt_vertole`ole_rd within w_ibs21f_approval
integer height = 2356
integer ii_zoomratio = 130
end type

event ole_rd::ue_retrieve;call super::ue_retrieve;IF Parent.EVENT wue_confirmupdate4close ()=0  Then
	ole_rd.uf_fileopen ('rd_ibs21f.mrd', &
										'p_sb_cd[' + dw_List.object.sb_cd [row] + '] ' + &
										'p_geajwa_no[' + dw_List.object.geajwa_no [row] + '] ' + &
										'p_ymd[' + string (dw_List.object.ymd [row], 'yyyymmdd hhmmss') + '] ' )
End IF
end event

type rb_onepage from wt_vertole`rb_onepage within w_ibs21f_approval
end type

