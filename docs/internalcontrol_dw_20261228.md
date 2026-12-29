# 내부통제 DataWindow 점검 기록

2026-12-28에 `C:\AAMS\kernel`의 SYIBS20, SYIBS21, SYIBS22, SYIBS23, ICMS00에서 Window 70개와 DataWindow 91개를 추출했다. 직전 추출본과 비교한 결과 PB 파일 자체의 추가 변경은 없었다. 웹에 남아 있던 차이를 다음과 같이 반영했다.

## DDDW와 회의록

- `w_ibs21b`, `w_ibs21d`, `w_ibs21f`는 사원 목록을 DDDW 8번으로 조회한다. 3번은 계좌관리그룹이다.
- `w_ibs20f`, `w_ibs21f`는 PowerBuilder에서 사용한 상품·거래구분 조건을 DDDW 조회에 전달한다.
- `w_ibs10k`, `w_ibs10k_approval`은 회사그룹별 MEET 자료를 조회하고 FW_USER_MST의 USER_ID와 DEPT_CD로 등록부서를 필터링한다. 저장과 승인도 회사그룹을 확인한다. PB의 DDDW 2번은 현재 Oracle에서 거래처 코드가 반환되므로 등록부서 선택에는 BS_CD 1번을 사용한다.
- `w_ibs20a`의 내부준감필 유형은 PB가 요청하는 AD_JA 1번이 현재 WDDDWCTL에 없다. 기존 값은 코드로 표시할 수 있지만 목록을 통한 선택은 DB 정의가 필요하다.

## 제목 클릭 정렬

표의 데이터 열을 클릭하면 오름차순과 내림차순으로 전환한다. 사원·부서 등 DDDW 열은 표시명 기준이며 숫자 열은 숫자로 비교한다. 행번호와 첨부·검색 버튼 및 전체 선택 기능은 기존 동작을 유지한다. 연간·누적·월별 소계가 있는 표는 원래 그룹 내에서 정렬하고 합계 행의 위치를 유지한다.

Chrome에서 모의 데이터를 사용해 `w_ibs20g`, `w_ibs21a`, `w_ibs21d`, `w_ibs21g`의 렌더링된 화면을 검사했다. 정렬과 DDDW 설정 회귀 테스트는 `node --test src/test/js/internalcontrol_sort.test.cjs`로 실행할 수 있다.

## Oracle 조회 오류

ControlWindow.xml의 정적 조회 SQL 74건에 업무 데이터가 반환되지 않는 조건을 적용했다. 60건은 통과했고 다음 14건은 현재 연결에서 ORA-00942가 발생했다. 동적 SQL, 프로시저 실행, 실제 데이터 저장은 이 검사에 포함하지 않았다.

| DataWindow | 건수 | 확인한 내용 |
|---|---:|---|
| d_ibs20f_popup1~4, d_ibs21f_popup1 | 5 | 종목_주식, 종목_채권, 펀드_펀드정보가 현재 계정의 ALL_OBJECTS에서 확인되지 않았다. |
| d_ibs20g, d_ibs20g_l, d_ibs21a, d_ibs21a_l, d_ibs21g, d_ibs21g_l | 6 | ZZX0RT와 ZZX1RT는 AFMS와 IAMS에 있다. KFP의 SR_IBS20G, SR_IBS21A, SR_IBS21G가 INVALID 상태다. AFMS의 동명 프로시저는 AFMS 테이블을 참조한다. |
| d_batch, d_batch_run, d_batch_run_approval | 3 | WPROCJOB은 AAMS에 있다. 현재 연결에서 스키마를 생략한 이름으로는 조회되지 않는다. |

타 스키마의 동명 객체가 동일 업무 데이터를 제공하는지 확인되지 않아 연결 대상과 DB 권한은 변경하지 않았다.
