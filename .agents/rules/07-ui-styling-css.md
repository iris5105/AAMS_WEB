# 07. UI 스타일링 및 그리드 CSS 개발 표준 가이드 (Zero-Inline-Style 원칙)

본 문서는 AAMS 웹 프론트엔드 스타일링, Tabulator 그리드 색상 시스템, 호가/시세 동기화, 상태 배지 적용 시 반드시 준수해야 하는 공통 CSS 표준 규격입니다.

---

## 1. 전역 스타일링 대원칙

1. **그리드 인라인 스타일 작성 절대 금지 (Zero-Inline-Style)**:
   - Tabulator 그리드의 컬럼 헤더(`title`)나 셀 포매터(`formatter`) 내부에 `style="color:..."` 등의 인라인 HTML 스타일을 직접 작성하지 않는다.
   - 모든 색상, 배지, 정렬, 강조 표시는 [tabulator-custom.css](file:///d:/work/java_aams_html_ver/src/main/resources/static/css/tabulator-custom.css)의 **AAMS Tabulator Grid Standard Color System** 클래스를 사용한다.
2. **화면 전용 스타일은 화면 HTML 안에 작성**:
   - 하나의 화면에서만 사용하는 레이아웃·크기·여백·색상 선택자(예: `.filter-d-ja030a`)는 해당 화면 템플릿의 `<style>` 블록에 둔다. 선택자는 반드시 화면 최상위 컨테이너 클래스(예: `.ja030a-container`)로 범위를 제한한다.
   - 공통 컴포넌트의 기본 동작 또는 다른 화면에도 영향을 줄 수 있는 선택자를 화면 `<style>` 블록에서 재정의하지 않는다.
3. **`style.css`는 공통 스타일 전용**:
   - `style.css`에는 둘 이상의 화면·공통 프래그먼트·공통 JavaScript 컴포넌트에서 재사용될 가능성이 있는 스타일만 추가하거나 수정한다.
   - 특정 화면의 DataWindow 배치, 화면 고유 ID·클래스, 단일 화면의 임시 보정 스타일은 `style.css`에 추가하지 않는다.
4. **결과 표시용 input 잠금 표준**:
   - 필터와 Tabulator 그리드 외부에서 조회·선택 결과만 표시하고 사용자가 수정하면 안 되는 input은 기본 클래스 `result-info-value`와 `readonly aria-readonly="true"`를 함께 사용한다. `disabled`는 값 전송·포커스·접근성 동작이 달라질 수 있으므로 이 용도로 기본 사용하지 않는다.
   - 숫자 표시는 `result-info-value result-info-value-number`, 넓은 코드·명칭 표시는 `result-info-value result-info-value-wide`를 추가로 사용한다.
   - 예시는 다음과 같다:
     ```html
     <input type="text" id="resultValue" class="result-info-value result-info-value-number"
            readonly aria-readonly="true" />
     ```
   - 해당 값은 화면 스크립트가 `.value`로 설정할 수 있으며, 사용자의 키보드 입력·붙여넣기 등 직접 편집은 차단된다. 필터와 그리드 input의 편집 가능 여부는 각 컴포넌트 규격과 파워빌더 원본을 따른다.

---

## 2. 컬럼 헤더 타이틀 색상 클래스 (`headerCssClass`)

Tabulator 컬럼 정의 시 `title: "<span style='color:...'>..."`와 같이 인라인 HTML 태그를 넣지 않고, `headerCssClass` 속성을 부여한다:

```javascript
// 올바른 예:
{ title: "매수가격(BID)", field: "bid", headerCssClass: "col-hdr-red", ... }
{ title: "매도가격(ASK)", field: "ask", headerCssClass: "col-hdr-blue", ... }
{ title: "상환일", field: "payYmd", headerCssClass: "col-hdr-red", ... }
{ title: "전략베타", field: "yearBeta", headerCssClass: "col-hdr-green", ... }
{ title: "발행정보", field: "balhInfo", headerCssClass: "col-hdr-balh", ... }
```

### 파워빌더 DataWindow(.srd) 색상 매핑 표

| 파워빌더 color 값 | 의미 및 용도 | AAMS 공통 headerCssClass |
|---|---|---|
| **PB `16711680` (파랑)** | 매도호가/매도가격(ASK), 주문가격, 주문수량 등 | `col-hdr-blue` |
| **PB `128` / `255` (빨강)** | 매수호가/매수가격(BID), 만기/상환일, 계약종료일, 펀드위험값 등 | `col-hdr-red` |
| **PB `32768` (초록)** | 고유 전략/관리/세팅가능금액: 관리번호, 전략베타, 세팅가능금액 등 | `col-hdr-green` |
| **PB 주황색** | 발행정보: 발행기관, 발행일 등 | `col-hdr-balh` |

### 기본 식별자 컬럼(펀드코드, 펀드명, 종목명, 옵션종목) 검은색 유지 원칙
- 파워빌더 DataWindow(.srd)에서 시스템 기본 폰트 색상(`color="19737901"` 또는 `color="0"`)으로 지정된 기본 식별 컬럼(**펀드코드, 펀드명, 종목코드, 종목명, 옵션종목 등**)은 임의로 헤더 색상 클래스(`col-hdr-blue`, `col-hdr-green` 등)를 주지 않고 **기본 텍스트 색상(검은색 `#1e293b`)**을 유지한다.

---

## 3. 데이터 셀 텍스트 색상 클래스 (`formatter` 반환 span)

데이터 셀 포매터에서 특정 텍스트를 강조할 때는 인라인 스타일 대신 공통 클래스를 부여한 `<span>` 태그를 반환한다:

- **파란색 텍스트**: `<span class="cell-text-blue">`
- **빨간색 텍스트**: `<span class="cell-text-red">`
- **초록색 텍스트**: `<span class="cell-text-green">`
- **회색 비활성 텍스트**: `<span class="cell-text-muted">`

```javascript
formatter: function (cell) {
    var val = cell.getValue();
    if (val == null || val === '') return '';
    var str = window.formatNumber ? window.formatNumber(val, 0) : Number(val).toLocaleString();
    return '<span class="cell-text-blue">' + str + '</span>';
}
```

---

### 3.1 PB 목록의 조건부 글자색과 행 배경색

화면을 신규 생성하거나 수정할 때 각 DataWindow의 `setlist4fontpointcolor`와 `setlist4rowpointcolor` 선언을 검색합니다. 조건 컬럼이 정의되어 있으면 아래 절차에 따라 웹의 데이터 전달 경로와 색상 처리 코드를 찾아 누락이나 불일치를 수정합니다.

1. **선언 위치 확인** — Window(`.srw`), 상속된 부모, 탭과 사용자 객체(`.sru`), 이벤트에서 실행 중 대입하는 값까지 확인합니다. 해당 선언이 적용되는 마스터·상세·하위 그리드를 구분합니다. PB 처리 기준은 `fw_u_dwo.sru`와 `fw_n_style.sru`의 `of_setlist4fontpointcolor`, `of_setlist4rowpointcolor`입니다.
2. **조건 컬럼 추적** — `.srd`의 컬럼명, SQL 별칭과 계산식부터 조회 결과, DTO·매퍼, JSON, Tabulator 행 데이터까지 원본 값이 전달되는지 확인합니다. 숨김 컬럼도 비교에 필요하면 행 데이터에 포함하되 화면에 표시하지 않습니다. DDDW 표시명이나 포맷된 문자열 대신 원본 코드로 비교하고 선행 0을 보존합니다.
3. **공통 처리 연결** — 해당 그리드의 생성 옵션에 PB 조건식을 선언 순서대로 전달합니다. [common.js](../../src/main/resources/static/js/common.js)의 `pointRules`와 `pointFormatter`를 사용하고, 기존 `rowFormatter`는 유지합니다. 여러 화면에 공통된 해석 오류는 공통 함수에서 수정하고 화면별 색상 하드코딩은 피합니다.

| Tabulator 옵션 | 조건이 일치한 행에 적용할 대상 | 공통 색상 키 |
|---|---|---|
| `setlist4fontpointcolor` | 행의 글자색 | `pointcolor4objfont_a` ~ `pointcolor4objfont_e` |
| `setlist4rowpointcolor` | 행의 배경색 | `pointcolor4row_a` ~ `pointcolor4row_e` |

조건식 형식은 `컬럼명=비교값=색상코드`이며 여러 조건은 세미콜론으로 구분합니다. 글자색과 배경색은 서로 독립적으로 각각 **처음 일치하는 조건**을 적용합니다. 색상은 `window.aamsPointColors` 설정과 공통 기본색을 사용합니다.

```javascript
// W_JA032C의 해당 그리드 옵션. line_color가 a이면 글자색 a와 배경색 c를 함께 적용합니다.
setlist4fontpointcolor: 'line_color=a=a',
setlist4rowpointcolor: 'line_color=a=c',
```

**검증** — 조회·편집·재조회 시 일치, 불일치, 여러 조건 동시 일치, NULL을 확인합니다. 예를 들어 `inp_gb=I=e;use_yn=N=c`에서 두 조건이 모두 맞으면 글자색은 `e`입니다. 조건이 해제되거나 가상 스크롤로 행이 재사용되면 이전 강조색을 제거합니다. 합계행은 조건부 강조에서 제외하고 선택행 표시와 기본 교차 배경색이 정상인지 확인합니다. 공통 로직을 수정하면 [조건부 색상 테스트](../../src/test/js/pb_point_insert.test.cjs)도 실행합니다.

---

## 4. 호가(Quote) 및 시세 가격 색상 표준 (헤더와 데이터 셀 색상 일치 보장: Zero-Color-Omission)

> [!IMPORTANT]
> **헤더 클래스는 데이터 셀로 자동 상속되지 않으므로 formatter에서 반드시 셀 색상 span 적용**  
> Tabulator 그리드는 헤더 전용 클래스(`col-hdr-*`)가 데이터 셀로 상속되어 스타일이 오염되는 것을 방지하기 위해 CSS에서 `.tabulator .tabulator-cell.col-hdr-*:not(.cell-text-*) { color: inherit; }`로 차단되어 있습니다.  
> 따라서 파워빌더 원본(.srd)에서 색상이 지정된 호가/시세 컬럼은 **헤더(`headerCssClass`)뿐만 아니라 데이터 셀(`formatter`)에서도 동일한 색상 클래스를 반드시 반환**해야 데이터 셀에 온전한 색상이 표출됩니다.

1. **매수호가 / 매수가격 (`BID`)**:
   - 원본: 파워빌더 `color="255"` (빨강)
   - 헤더: `headerCssClass: "col-hdr-red"`
   - 데이터 셀: `formatter`에서 `<span class="cell-text-red">`로 감싸서 반환:
     ```javascript
     {
         title: "매수가격<br>(BID)",
         field: "bid",
         hozAlign: "right",
         headerCssClass: "col-hdr-red",
         formatter: function (cell) {
             var val = cell.getValue();
             if (val == null || val === '') return '';
             var str = window.formatNumber ? window.formatNumber(val, 2) : Number(val).toFixed(2);
             return '<span class="cell-text-red">' + str + '</span>';
         }
     }
     ```
2. **매도호가 / 매도가격 (`ASK`)**:
   - 원본: 파워빌더 `color="16711680"` (파랑)
   - 헤더: `headerCssClass: "col-hdr-blue"`
   - 데이터 셀: `formatter`에서 `<span class="cell-text-blue">`로 감싸서 반환:
     ```javascript
     {
         title: "매도가격<br>(ASK)",
         field: "ask",
         hozAlign: "right",
         headerCssClass: "col-hdr-blue",
         formatter: function (cell) {
             var val = cell.getValue();
             if (val == null || val === '') return '';
             var str = window.formatNumber ? window.formatNumber(val, 2) : Number(val).toFixed(2);
             return '<span class="cell-text-blue">' + str + '</span>';
         }
     }
     ```

---

## 5. 가격 및 등락률 표준 클래스 (`formatter`)

주가, 등락률, 수익률 변동 시 다음과 같이 표준 클래스를 부여한다:

- **상승 / 플러스 변동 (빨간색, `▲`)**: `<span class="cell-price-up">`
- **하락 / 마이너스 변동 (파란색, `▼`)**: `<span class="cell-price-down">`
- **보합 (회색, `-`)**: `<span class="cell-text-muted">`

---

## 6. 거래구분 및 상태 / 파일 배지 클래스

1. **거래구분 배지**:
   - 매수: `.cell-tr-buy`
   - 매도: `.cell-tr-sell`
   - 입고: `.cell-tr-in`
   - 출고: `.cell-tr-out`
   - 인수: `.cell-tr-acquire`
2. **상태 알약 배지**:
   - 정상 / 성공: `.badge-status-success` (초록 배경)
   - 오류 / 실패: `.badge-status-error` (빨강 배경)
3. **첨부파일 배지**:
   - 첨부파일 클립: `.file-badge`
4. **완료/해지 행 시각적 잠금**:
   - 완료 또는 해지된 행: `row.getElement().classList.add('row-completed');`
5. **파워빌더 DataWindow Summary 합계 행 표준**:
   - 합계 행: `row.getElement().classList.add('aams-summary-row');` (파워빌더 표준 연노랑 배경 `#fbf2c4`, 테두리, `font-weight: 600`, 행 선택 및 텍스트 선택 방지 `pointer-events: none`, `user-select: none` 적용)
6. **테이블 조회 건수(Row Count) 배지 표시 절대 금지 (Zero-Count-Badge)**:
   - 테이블 패널 헤더나 주변에 `0건`, `조회 0건` 등의 건수 배지(`<span class="badge ...">`)를 작성하지 않고 순수한 타이틀과 액션 버튼만 유지한다.

---

## 7. 그리드 셀 하이라이트 및 행 아웃라인 배제 (Zero-Row-Outline)

1. **공통 CSS 배경색으로만 선택 표현**:
   - 그리드 행 선택 하이라이트는 `.tabulator-selected .tabulator-cell`의 배경색(`#bae6fd`) 및 셀 경계선(`border-bottom: 1px solid #7dd3fc`, `border-right: 1px solid #cbd5e1`)으로만 구성된다.
2. **커스텀 outline 금지**:
   - `layout: "fitDataFill"` 모드에서 컨테이너 우측 여백이나 마지막 셀 우측에 돌출선이 생기지 않도록 행이나 셀에 임의의 `outline`을 주지 않는다.
