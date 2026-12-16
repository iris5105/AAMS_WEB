forward
global type w_ibs20f_popup from w_response1st
end type
type sle_1 from pf_u_singlelineedit within w_ibs20f_popup
end type
type cb_1 from pf_u_commandbutton within w_ibs20f_popup
end type
type cb_2 from pf_u_commandbutton within w_ibs20f_popup
end type
type dw_view from u_dw within w_ibs20f_popup
end type
end forward

global type w_ibs20f_popup from w_response1st
integer width = 2962
integer height = 1828
long backcolor = 553648127
sle_1 sle_1
cb_1 cb_1
cb_2 cb_2
dw_view dw_view
end type
global w_ibs20f_popup w_ibs20f_popup

type variables
str_parameter  sp

STRING   is_Filter = '', is_key = ''

LONG  iRow
end variables

forward prototypes
public subroutine wf_setrow (datawindow dw, integer row)
end prototypes

public subroutine wf_setrow (datawindow dw, integer row);IF row=0 Then
   iRow = 0
   dw.SelectRow (0, FALSE)
Else
   IF dw.GetRow ()=row  Then  // rowfocuschanged가 일어나지 않으므로
      dw.EVENT rowfocuschanged (row)
   Else
      dw.SetRow (row)
      dw.ScrollToRow (row)
   End IF
End IF
end subroutine

on w_ibs20f_popup.create
int iCurrent
call super::create
this.sle_1=create sle_1
this.cb_1=create cb_1
this.cb_2=create cb_2
this.dw_view=create dw_view
iCurrent=UpperBound(this.Control)
this.Control[iCurrent+1]=this.sle_1
this.Control[iCurrent+2]=this.cb_1
this.Control[iCurrent+3]=this.cb_2
this.Control[iCurrent+4]=this.dw_view
end on

on w_ibs20f_popup.destroy
call super::destroy
destroy(this.sle_1)
destroy(this.cb_1)
destroy(this.cb_2)
destroy(this.dw_view)
end on

event open;call super::open;sp = message.powerobjectparm
end event

event wue_lastopen;call super::wue_lastopen;dw_view.event ue_retrieve()
end event

event wue_postopen;call super::wue_postopen;dw_view.settransobject (SQLCA)
end event

type ln_tempbutton from w_response1st`ln_tempbutton within w_ibs20f_popup
end type

type ln_tempstart from w_response1st`ln_tempstart within w_ibs20f_popup
end type

type ln_templeft from w_response1st`ln_templeft within w_ibs20f_popup
end type

type ln_cond_start from w_response1st`ln_cond_start within w_ibs20f_popup
end type

type ln_tempright from w_response1st`ln_tempright within w_ibs20f_popup
end type

type ln_cond1_yline from w_response1st`ln_cond1_yline within w_ibs20f_popup
end type

type ln_dw1_yline from w_response1st`ln_dw1_yline within w_ibs20f_popup
end type

type sle_1 from pf_u_singlelineedit within w_ibs20f_popup
event ue_key pbm_keyup
integer x = 73
integer y = 32
integer width = 2487
integer height = 92
integer taborder = 10
boolean bringtotop = true
integer textsize = -9
fontcharset fontcharset = hangeul!
long textcolor = 33554432
boolean autohscroll = false
boolean hideselection = false
end type

event ue_key;STRING  ls

LONG  lRowCount, lSelect

lRowCount = dw_view.rowcount ()

IF key=KeyDownArrow! Then
   lSelect = dw_view.GetSelectedRow (0) + 1
   IF lRowCount>0 THEN cb_1.Default = FALSE
Else
   IF TEXT=is_Filter THEN RETURN
   IF TEXT=''  Then
      is_Filter = ''
      dw_view.SetFilter ('')
      dw_view.Filter ()
      lRowCount = dw_view.rowcount ()
      IF is_key='' THEN iRow = 1 &
      Else              iRow = dw_view.Find ("#1='" + is_key + "'", 1, lRowCount)
      wf_setrow (dw_view, iRow)
      RETURN
   End IF
   is_Filter = TEXT ; lSelect = 1
   cb_1.Default = TRUE
End IF
IF dec (dw_view.object.DataWindow.Column.Count)>2 Then
   iRow = dw_view.Find ("Match(#1, '" + TEXT + "') or Match(#2, '" + TEXT + "') or Match(#3, '" + TEXT + "')", iif (lSelect>lRowCount,1,lSelect), lRowCount)
Else
   iRow = dw_view.Find ("Match(#1, '" + TEXT + "') or Match(#2, '" + TEXT + "')", iif (lSelect>lRowCount,1,lSelect), lRowCount)
End IF
wf_setrow (dw_view, iRow)
end event

type cb_1 from pf_u_commandbutton within w_ibs20f_popup
integer x = 2574
integer y = 28
integer width = 334
integer height = 100
integer taborder = 10
boolean bringtotop = true
integer weight = 400
fontcharset fontcharset = hangeul!
string text = "필터조회"
end type

event clicked;LONG   lRowCount

IF f_null (sle_1.TEXT)  Then
   dw_view.SetFilter ('')
Else
   IF dec (dw_view.object.DataWindow.Column.Count)>2 Then
      dw_view.SetFilter ("Match(#1, '" + sle_1.TEXT + "') or Match(#2, '" + sle_1.TEXT + "') or Match(#3, '" + sle_1.TEXT + "')")
   Else
      dw_view.SetFilter ("Match(#1, '" + sle_1.TEXT + "') or Match(#2, '" + sle_1.TEXT + "')")
   End IF
End IF
dw_view.Filter ()
dw_view.SetFocus ()

Default = FALSE
end event

type cb_2 from pf_u_commandbutton within w_ibs20f_popup
integer x = 2569
integer y = 1628
integer width = 334
integer height = 100
integer taborder = 10
boolean bringtotop = true
integer weight = 400
fontcharset fontcharset = hangeul!
string text = "선택완료"
end type

event clicked;LONG   ll, ll_cnt=0, ll_col_cnt=0, lm

str_parameter  sp_result

ll_col_cnt = long (dw_view.describe ("datawindow.column.count"))

// 저장될 컬럼명을 담는다
FOR  ll = 1  TO  ll_col_cnt
   sp_result.str [upperbound (sp_result.str) + 1] = string (dw_view.describe ("#" + string (ll) + '.name'))
NEXT

// 저장될 데이터를 담는다
ll = dw_view.getselectedrow(0)
DO WHILE ll>0
   ll_cnt ++
   FOR  lm = 1  TO  ll_col_cnt
      CHOOSE CASE MID (dw_view.describe ("#" + string (lm) + '.type'), 1, 4)
         CASE 'stri', 'char'
            sp_result.str [upperbound (sp_result.str) + 1] = dw_view.getitemstring (ll, lm)     
         CASE 'numb','deci', 'doub'
            sp_result.str [upperbound (sp_result.str) + 1] = string (dw_view.getitemnumber (ll, lm))
         CASE 'date'
            sp_result.str [upperbound (sp_result.str) + 1] = string (dw_view.getitemdatetime (ll, lm))
         CASE ELSE
            sp_result.str [upperbound (sp_result.str) + 1] = dw_view.getitemstring (ll, lm)
      END CHOOSE
   NEXT
   ll = dw_view.getselectedrow(ll)
LOOP

sp_result.long [1] = ll_cnt
sp_result.long [2] = ll_col_cnt

closewithreturn (parent, sp_result)
end event

type dw_view from u_dw within w_ibs20f_popup
integer x = 55
integer y = 160
integer width = 2853
integer height = 1452
integer taborder = 20
boolean bringtotop = true
string dataobject = "d_ibs20f_popup1"
boolean ibsetlist4multiselect = true
end type

event ue_retrieve;call super::ue_retrieve;IF (sp.str [5]='ibs20f' And sp.str [4]='J1') OR (sp.str [5]='ibs21f' And MID (sp.str [4],1,1)='J') Then
   CHOOSE CASE sp.str [1]
      CASE '1'
         IF sp.str [5]='ibs20f'  Then
            dw_view.uf_dataobject ('d_ibs20f_popup1', FALSE)
         Else
            dw_view.uf_dataobject ('d_ibs21f_popup1', FALSE)
         End IF
         retrieve ()
      CASE 'B'
         dw_view.uf_dataobject ('d_ibs20f_popup2', FALSE)
         IF sp.str [5]='ibs20f'  Then
            retrieve ('[K][R][1236]')
         Else
            retrieve ('^[K][R][1236]')
         End IF
      CASE '6'
         dw_view.uf_dataobject ('d_ibs20f_popup3', FALSE)
         retrieve (sp.dt [1])
      CASE '9'
         dw_view.uf_dataobject ('d_ibs20f_popup4', FALSE)
         retrieve ()
      CASE ELSE
         dw_view.uf_dataobject ('d_ibs20f_popup5', FALSE)
         retrieve (sp.str [1])
   END CHOOSE
Else
   dw_view.uf_dataobject ('d_ibs20f_popup6', FALSE)
   retrieve (sp.dt [1], sp.str [1], sp.str [2], sp.str [3])
End IF
end event

event retrieveend;call super::retrieveend;dw_view.enabled = TRUE
IF rowcount>0  Then
   wf_setrow (dw_view, 1)
End IF
dw_view.setredraw (TRUE)
end event

event doubleclicked;call super::doubleclicked;cb_2.event clicked()
end event

