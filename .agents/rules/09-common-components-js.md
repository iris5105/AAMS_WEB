# 09. 공통 컴포넌트 및 프론트엔드 JS 개발 표준 가이드 (Common Components & JS Guide)

본 문서는 데이터윈도우(dw_c) 기반 상단 필터바 프래그먼트 연동, DDDW 드롭다운(`f_dddwctl.js`), 달력 컴포넌트(`aams_calendar.js`), 다이나믹 코드 검색(`dynamic_code_search.js`), 그리고 재사용 공통 JavaScript 함수 사용 규격을 정의합니다.

---

## 1. 상단 필터바 프래그먼트 연동 규격 (Filter Fragment Standard)

### 조회조건 안내 문구 (dw_c.tag → tag_text)

- 창의 `type dw_c`에 선언된 `string tag`를 확인한다. 공백을 제외한 값이 있으면 조회조건의 `.filter-left` 내부에서 마지막 항목 뒤에 `<span th:replace="~{fragments/filter/tag_text :: tag('원본 문구', null)}"></span>`을 둔다.
- 조회나 선택에 따라 문구가 바뀌면 두 번째 인수로 화면별 ID를 지정하고 동일 요소의 `textContent`만 갱신한다. 내부통제 화면의 `control_filter :: bar`는 이 프래그먼트를 포함하므로 별도로 추가하지 않는다. 빈 문구에는 공간을 남기지 않는다.

상단 필터바 영역을 개별 화면마다 임의로 HTML로 직접 작성하지 않고, 참조하는 파워빌더 창(`srw`)의 `dw_c` 컨트롤이 사용하는 데이터윈도우 객체(`dataobject`)를 확인하여 공통 프래그먼트를 연동합니다.

### 1.1 공통 필터 프래그먼트 매핑표 (`templates/fragments/filter/`)
| dw_c dataobject | 프래그먼트 파일 | 설명 및 파라미터 |
| :--- | :--- | :--- |
| `dc_ymd` | `dc_ymd.html` | 단일 기준일자 필터 (`filter(label='기준일자')`) |
| `dc_ymd_dddw` | `dc_ymd_dddw.html` | 일자 + DDDW 드롭다운 필터 (`filter(labelYmd='...', labelDddw='...')`) |
| `dc_xx_ymd` | `dc_xx_ymd.html` | 시작일자 ~ 종료일자 기간 필터 |
| `dc_fund_ymd` | `dc_fund_ymd.html` | 펀드코드 검색 + 기준일자 필터 |

**Exact-name rule (mandatory)**: When the PowerBuilder `dw_c` dataobject is `X`, first use the filter module with the same name, `templates/fragments/filter/X.html`, through its `filter` fragment. Do not create a screen-local filter or substitute another module when a same-named module exists. If no same-named module exists, confirm the closest compatible module against the PB column layout and add the mapping to this table before implementation.

### 1.2 동적 라벨 변경 표준
화면별로 필터 라벨을 변경해야 하는 경우 아래 세 가지 방식 중 하나를 사용합니다:
1. **타임리프 프래그먼트 파라미터 전달:**
   ```html
   <div th:replace="~{fragments/filter/dc_ymd :: filter(label='LOAD기일')}"></div>
   ```
2. **`th:with` 컨텍스트 변수 지정:**
   ```html
   <div th:replace="~{fragments/filter/dc_ymd_dddw :: filter}" th:with="labelYmd='매매일자', labelDddw='거래구분'"></div>
   ```
3. **클라이언트 자바스크립트 함수 호출:**
   ```javascript
   setFilterLabel('filterYmd', 'LOAD기일');
   ```

---

## 2. DDDW 드롭다운 컴포넌트 (`f_dddwctl.js`)

파워빌더 화면(`srw`)의 스크립트에 `f_dddwctl` 함수 호출이 있는 항목은 공통 스크립트 [f_dddwctl.js](file:///d:/work/java_aams_html_ver/src/main/resources/static/js/f_dddwctl.js)를 사용하여 일관된 2칸 드롭다운 리스트로 구성합니다.

### 2.1 핵심 규격
1. **드롭다운 리스트 2칸 분할 구성:**
   - DDDW로 표출되는 모든 선택 목록은 **2칸 (앞: 코드, 뒤: 코드명)**으로 분할 표시합니다.
2. **화면 표출 규격:**
   - 그리드 셀이나 선택 input 요소에는 사용자가 직관적으로 인지할 수 있도록 **코드명(텍스트)**이 표출되도록 처리합니다.
   - 서버 전송 시에는 코드(Value)가 매핑됩니다.

### 2.2 호출 예시 (그리드 에디터 연동)
```javascript
{
    title: "거래구분",
    field: "trGb",
    width: 120,
    hozAlign: "center",
    editor: "list",
    editorParams: {
        autocomplete: true,
        valuesLookup: function(cell, filterTerm) {
            return fDddwctl.lookup({
                corpGr: resolveCorpGr(currentPane),
                dddwName: "d_dddw_tr_gb",
                displayFormat: "name" // 화면에는 명칭 표시, 내부값은 코드
            });
        }
    },
    formatter: function(cell) {
        return fDddwctl.getName("d_dddw_tr_gb", cell.getValue()) || cell.getValue() || "";
    }
}
```

### 2.3 상단 필터바 DDDW 드롭다운 (`dc_ymd_dddw`) 초기화 및 Zero-Hardcoding 표준
상단 필터 컴포넌트 [dc_ymd_dddw.html](file:///d:/work/java_aams_html_ver/src/main/resources/templates/fragments/filter/dc_ymd_dddw.html)를 연동할 때 사용하는 표준 규칙입니다:

1. **정확한 요소 셀렉터 (`#filterDddw`) 사용**:
   - 프래그먼트에 정의된 `<select>`의 고유 ID는 **`filterDddw`**입니다.
   - 임의의 비표준 ID(`#dddwSelect` 등)를 탐색하거나 하드코딩해서는 안 됩니다.
2. **공통 헬퍼 `initFilterDddw` 필수 사용**:
   - 임의의 미정의 함수(`fDddwctl.loadSelect` 등)를 호출하지 않고, [common.js](file:///d:/work/java_aams_html_ver/src/main/resources/static/js/common.js)의 표준 유틸리티인 **`initFilterDddw(currentPane, config)`**를 호출합니다:
     ```javascript
     function initFilterBrokerDddw() {
         var corpGr = resolveCorpGr(currentPane);
         return initFilterDddw(currentPane, {
             selectId: 'filterDddw',
             dddwId: 'tr_co_cd',
             corpGr: corpGr,
             seq: 1,
             codeTitle: '코드',
             nameTitle: '매매처명',
             onSelect: function (code, name) {
                 // 규칙 준수: 필터 조건 변경 시 자동 조회는 절대 실행하지 않음
             }
         });
     }
     ```
   - `initFilterDddw`는 서버 API(`/api/common/dddw`) 조회 및 `f_dddwctl.get2ColItemFormatter`와 연동되어 **[코드 | 명칭] 2칸 분할 드롭다운**으로 자동 포맷팅되며, 화면 셀렉트박스에는 명칭이 표출됩니다.
3. **선택값 추출 시 Zero-Hardcoding 원칙 및 유효성 검증**:
   - 주문 생성이나 파라미터 전달 시 선택된 코드값을 읽을 때 삼항 연산자로 임의의 코드(예: `'00003'`)를 fallback 하드코딩하지 않습니다.
   - 값이 없는 경우 반드시 사용자에게 선택 유도 토스트를 띄우고 작업을 차단합니다:
     ```javascript
     var dddwSelect = currentPane.querySelector('#filterDddw, select[name="dddw"]');
     var trCoCd = dddwSelect ? (dddwSelect.value || '').trim() : '';
     if (!trCoCd) {
         if (typeof showToast === 'function') showToast("상단 필터에서 매매처를 선택해주세요.", "warning");
         return;
     }
     ```
4. **회사그룹 변경(`pane.onCorpGrChange`) 연동**:
   - 상단 회사그룹 변경 시 드롭다운 초기화 함수를 다시 호출하여 해당 회사그룹의 DDDW 목록으로 즉시 갱신합니다.

### 2.4 모든 DDDW 드롭다운의 2열 커스텀 컴포넌트 필수 적용 표준 (Zero-Native-Select 원칙)

> [!IMPORTANT]
> **브라우저 기본 `<select>` 방치 절대 금지 및 2열 커스텀 컴포넌트(`f_dddwctl.get2ColItemFormatter`) 필수 적용**  
> 상단 필터바의 모든 DDDW(단일 DDDW, 복수 DDDW1/2/3) 및 화면 내의 모든 드롭다운(펀드, 포트, 매매처, 거래구분 등)은 브라우저 기본 `<select>`에 `<option>`만 추가하여 밋밋한 네이티브 드롭다운으로 방치하는 것을 엄격히 금지합니다.  
> 반드시 `window.initFilterDddw` 또는 `window.f_dddwctl.get2ColItemFormatter(selectEl, options, config)`를 호출하여 파워빌더 DataWindow와 동일한 **[코드 | 명칭] 2열 테이블형 커스텀 드롭다운(`.dddw-select-custom`)으로 일관되게 변환**해야 합니다.

1. **동적 API 데이터(펀드목록, 포트목록 등) 로드 시 변환 표준 패턴**:
   ```javascript
   fetch('/api/.../fund-list?...')
       .then(res => res.json())
       .then(list => {
           var options = [];
           if (Array.isArray(list) && list.length > 0) {
               options = list.map(function (f) {
                   return {
                       code: f.fundCd,
                       name: (f.fundNm || f.xxFundCd || f.fundCd || '').toString().trim()
                   };
               });
           }

           // 반드시 f_dddwctl.get2ColItemFormatter를 호출하여 2열 커스텀 위젯으로 변환!
           if (window.f_dddwctl && typeof window.f_dddwctl.get2ColItemFormatter === 'function') {
               window.f_dddwctl.get2ColItemFormatter(fundSelect, options, {
                   codeTitle: "코드",
                   nameTitle: "펀드명",
                   defaultVal: options.length > 0 ? options[0].code : "",
                   onSelect: function (code, name) {
                       fundSelect.value = code;
                       loadPortList(code); // 하위 연동 실행
                   }
               });
           }
       });
   ```
2. **2열 드롭다운의 혜택 및 일관성**:
   - 버튼에 선택된 명칭과 드롭다운 화살표(`▼`)가 일체형으로 렌더링됩니다.
   - 드롭다운 오픈 시 상단에 고정된 `[코드 | 명칭]` 헤더 행과 함께 정렬된 2열 테이블 팝업이 표출됩니다.
   - 클릭 즉시 값이 반영되고 `change` 이벤트가 버블링되어 하위 필터나 그리드 연동이 매끄럽게 동작합니다.

### 2.5 파워빌더 `ue_dddw_retrieve` 이벤트의 웹 변환 표준 규격 (`f_dddwctl` & `dddwOptionsMap` 패턴)

> [!IMPORTANT]
> **파워빌더 DataWindow의 `ue_dddw_retrieve` 이벤트는 `f_dddwctl`과 `dddwOptionsMap`으로 표준화**
> 1. 화면 내에서 사용되는 모든 그리드 DDDW 옵션 데이터는 전역 변수나 개별 배열로 분산시키지 않고 **단일 `dddwOptionsMap` 객체**로 통합 관리합니다.  
> 2. DDDW가 여러 개이면 **`f_dddwctl.retrieveMultiple({...})`로 일괄 병렬 수신**하고, 단일 DDDW이면 `f_dddwctl(dddwId, ...)` 직접 호출을 허용합니다. 어느 경우에도 **`ue_dddw_retrieve(corpGr)` 함수에서 호출을 감싸고** 결과를 동일한 `dddwOptionsMap` 형식으로 정규화합니다.
> 3. 파워빌더 `F_DDDWCTL (THIS, dddw_id, corp_gr, add_data, iseq, swhere)`의 인자를 1:1 배열 형태로 전달합니다 (`[dddwId, corpGr, addData, seq, addWhere]`).  
> 4. 수신 완료 시 `dddwOptionsMap`에 할당하고, Tabulator의 `tableBuilt` 완료 후에만 `grid.redraw(true)`를 호출하여 그리드 셀 레이블을 갱신합니다. 아직 빌드되지 않았거나 숨겨진 탭이면 `safeRedraw`/탭 활성화 이벤트에서 처리합니다.
> 5. 그리드 컬럼 설정에서는 표준 헬퍼 함수인 **`getDddwLabel(dddwKey, codeVal)`**과 **`getDddwOptions(dddwKey)`**를 사용하여 `formatter`와 `editorParams.valuesLookup`을 일관되게 바인딩합니다.  
> 6. PB의 회사그룹 변경 이벤트가 DDDW 재조회에 해당하는 화면만 `pane.onCorpGrChange(newCorpGr)`에서 `ue_dddw_retrieve(newCorpGr)`를 호출한다. 회사그룹과 무관한 정적 옵션은 불필요하게 재조회하지 않는다.

#### 표준 구현 코드 스니펫
```javascript
// 1. DDDW 옵션 캐시 통합 맵 (화면에서 사용하는 모든 DDDW 키 선언)
let dddwOptionsMap = {
    series_g1: [],
    series_g2: [],
    bm_gr: [],
    baed_mth: [],
    baej_mth: []
};

// 2. 파워빌더 ue_dddw_retrieve 이벤트 1:1 표준 변환 함수
function ue_dddw_retrieve(corpGr) {
    const targetCorpGr = corpGr != null ? corpGr : resolveCorpGr(pane);

    if (window.f_dddwctl && typeof window.f_dddwctl.retrieveMultiple === 'function') {
        window.f_dddwctl.retrieveMultiple({
            series_g1: ['series_g1', targetCorpGr, '', 1, `corp_gr='${targetCorpGr}'`],
            series_g2: ['series_g2', targetCorpGr, '', 1, `corp_gr='${targetCorpGr}'`],
            bm_gr:     ['bm_gr', targetCorpGr, '', 1, ''],
            baed_mth:  ['baed_mth', targetCorpGr, '', 1, ''],
            baej_mth:  ['baej_mth', targetCorpGr, '', 1, '']
        }).then(results => {
            Object.keys(results).forEach(k => {
                dddwOptionsMap[k] = results[k] || [];
            });

            // tableBuilt 이후에만 그리드 셀 레이블 리프레시
            safeRedraw(gridMaster);
            safeRedraw(gridDetail);
        }).catch(err => {
            console.warn("[ue_dddw_retrieve] DDDW 로드 실패:", err);
        });
    }
}

function safeRedraw(grid) {
    if (!grid || typeof grid.redraw !== 'function') return;
    if (grid._aamsTableBuilt !== true) {
        grid._aamsRedrawPending = true;
        return;
    }
    if (grid.element && grid.element.offsetParent === null) {
        grid._aamsRedrawPending = true;
        return;
    }
    grid.redraw(true);
    grid._aamsRedrawPending = false;
}

function markTableBuilt(grid) {
    if (!grid || typeof grid.on !== 'function') return;
    grid.on('tableBuilt', function () {
        grid._aamsTableBuilt = true;
        safeRedraw(grid);
    });
}

// new Tabulator(...) 직후 각 그리드에 한 번씩 등록한다.
markTableBuilt(gridMaster);
markTableBuilt(gridDetail);

// 3. Tabulator formatter 전용 라벨 조회 헬퍼
function getDddwLabel(dddwKey, codeVal) {
    return (window.f_dddwctl && typeof window.f_dddwctl.getLabel === 'function')
        ? window.f_dddwctl.getLabel(dddwOptionsMap, dddwKey, codeVal)
        : (codeVal || '');
}

// 4. Tabulator editorParams valuesLookup 전용 옵션 조회 헬퍼
function getDddwOptions(dddwKey) {
    return (window.f_dddwctl && typeof window.f_dddwctl.getOptions === 'function')
        ? window.f_dddwctl.getOptions(dddwOptionsMap, dddwKey)
        : (dddwOptionsMap[dddwKey] || []).map(o => ({ value: o.code, label: o.name }));
}

// 5. 그리드 컬럼 바인딩 표준
{
    title: "대분류",
    field: "seriesG1",
    hozAlign: "center",
    formatter: cell => getDddwLabel('series_g1', cell.getValue()),
    editor: "list",
    editorParams: {
        valuesLookup: () => getDddwOptions('series_g1'),
        autocomplete: true,
        itemFormatter: window.f_dddwctl.get2ColItemFormatter("코드", "대분류명")
    },
    cellClick: aamsCellEdit
}

// 6. 상단 공통 툴바 회사그룹 변경 표준 연동
pane.onCorpGrChange = function (newCorpGr) {
    ue_dddw_retrieve(newCorpGr);
};
```

---

## 3. 달력 컴포넌트 표준 규격 (`aams_calendar.js` & `dc_ymd`)

> [!CAUTION]
> **날짜 입력창 수기 마크업 및 비표준 AamsCalendar 호출 엄격 금지 (Zero-Manual-Date-Markup 원칙)**  
> 1. 부트스트랩 `.input-group` 클래스나 임의의 `<input>` + `<button>` 태그를 화면에 직접 작성하면 `aams_calendar.js`의 필수 래퍼(`.aams-calendar-wrapper`)가 누락되어 달력 팝오버가 전혀 동작하지 않습니다.  
> 2. `AamsCalendar.init({ inputSelector: ..., btnSelector: ... })`와 같이 존재하지 않는 비표준 객체 단일 인자로 호출하면 인스턴스 등록이 실패합니다.

### 3.1 상단 필터바 날짜 마크업 표준 (공통 프래그먼트 연동)
상단 필터바의 기준일자는 화면마다 임의로 HTML을 작성하지 않고, 반드시 시스템 공통 타임리프 프래그먼트를 사용합니다:
```html
<!-- 단일 기준일자 필터 (dc_ymd) -->
<div th:replace="~{fragments/filter/dc_ymd :: filter(label='조회기준일')}"></div>
```
- 프래그먼트 내부에 `id="filterYmd"`, `.aams-calendar-wrapper`, `onclick="AamsCalendar.toggle('filterYmd', event)"`가 완전하게 구성되어 있습니다.

### 3.2 자바스크립트 달력 초기화 표준 (`initFilterCalendar`)
개별 화면 스크립트에서는 `common.js`에 내장된 표준 헬퍼인 **`initFilterCalendar(currentPane, options)`**를 필수로 호출합니다:
```javascript
// 달력 컴포넌트 초기화 표준 (common.js initFilterCalendar 공통 연동)
function initCalendar() {
    if (typeof window.initFilterCalendar === 'function') {
        window.initFilterCalendar(currentPane, {
            onSelect: function (selectedDate) {
                // 규칙 08 준수: 날짜 변경 시 자동 조회를 절대 실행하지 않고, 종속 필터(예: 펀드/포트) 목록만 갱신
                loadFundList();
            }
        });
    }
}
```

### 3.3 AamsCalendar 엔진 직접 호출 시 표준 시그니처 (2인자 엄수)
`AamsCalendar` 엔진을 직접 호출해야 하는 경우, 반드시 **첫 번째 인자는 `inputId`(문자열 또는 input 요소)**, **두 번째 인자는 `options`(객체)**를 전달해야 합니다:
```javascript
// 1) 순정 모드 (데이터 하이라이트 없이 표준 달력 팝오버)
AamsCalendar.initSimple('filterYmd', {
    pane: currentPane,
    initialYmd: '2026-10-19',
    onSelect: function(dateStr) { loadFundList(); }
});

// 2) 하이라이트 모드 (dw_c.ue_getdate 이벤트 존재 시 거래일/데이터 존재일 강조)
AamsCalendar.init('filterYmd', {
    pane: currentPane,
    initialYmd: '2026-10-19',
    datesApiUrl: '/api/common/calendar/dates',
    corpGr: resolveCorpGr(currentPane),
    onSelect: function(dateStr) { loadFundList(); }
});
```

### 3.4 조회 날짜 값 추출 표준 (`getFilterYmd`)
날짜 값을 읽을 때 개별 ID(`document.getElementById('filterYmd')`)를 직접 조회하지 말고, 공통 유틸리티 **`getFilterYmd(currentPane)`**를 사용합니다:
```javascript
var ymdDefault = getFilterYmd(currentPane);             // "2026-10-19" (YYYY-MM-DD)
var ymdRaw     = getFilterYmd(currentPane, 'YYYYMMDD');  // "20261019"
```

---

## 4. 다이나믹 코드 검색 컴포넌트 (`dynamic_code_search.js`)

파워빌더의 `f_find_code` 호출이나 종목/펀드/거래처 등 팝업 검색이 필요한 경우 [dynamic_code_search.js](file:///d:/work/java_aams_html_ver/src/main/resources/static/js/dynamic_code_search.js)의 `DynamicCodeSearch`를 사용합니다.

### 4.1 핵심 규격
1. **양방향 바인딩:** 코드 검색 팝업에서 특정 행을 선택하면 코드 필드와 명칭 필드가 함께 바인딩됩니다.
2. **수기 입력 후 포커스 아웃 연동:** 코드 input에 사용자가 직접 6~12자리 코드를 수기 입력한 경우 `DynamicCodeSearch.searchByCode`를 통해 서버에서 명칭을 즉시 조회하여 명칭 input/셀에 자동 채번합니다.
3. **필터 변경 시 자동 조회 금지 준수:** 코드 검색으로 특정 종목이나 계좌가 선택되었더라도 전체 그리드 데이터 조회는 자동으로 실행하지 않고 상단 [조회] 버튼 클릭 시에 실행합니다.

### 4.2 DynamicCodeSearch 공개 API, 컬럼 매핑 및 콜백 시그니처 표준
1. **공개 메서드명 준수 (`openModal` 사용, `open` 금지)**:
   - `window.DynamicCodeSearch`는 `bind`, `openModal`, `closeModal`만 외부로 노출합니다.
   - 그리드 셀 돋보기 등에서 직접 팝업을 띄울 때는 반드시 `window.DynamicCodeSearch.openModal(options)`를 호출하며, 존재하지 않는 `DynamicCodeSearch.open(...)` 호출을 금지합니다.
2. **파워빌더 `p_xx_<컬럼명>` 버튼 매핑 규격**:
   - 파워빌더 `u_dw.sru` 규칙(`MID(DWO.NAME, 6)`)에 따라 버튼명 `p_xx_<컬럼명>`의 접두사 `p_xx_`를 제외한 컬럼명(예: `p_xx_g53_yj_cd` → `g53_yj_cd`)을 `columnNm`으로 전달합니다.
   - 해당 화면의 `ue_setcodesearch` 이벤트에 대상 컬럼의 `CASE` 분기가 없으면 기본 반환값(`RETURN 1`)에 따라 **`seq: 1`**, **`addWhere: ''`**를 그대로 사용합니다.
3. **`openModal` 옵션 키 및 `onSelect` 콜백 시그니처**:
   - `openModal` 옵션에는 `row`, `corpGr`, `columnNm`, `seq`, `addWhere`, `initialKeyword`, `onSelect`를 사용합니다 (`where`, `keyword` 키 사용 금지).
   - `bind()`와 `openModal()`의 `onSelect` 콜백은 단일 객체가 아닌 **`function (code, name, rowData)`** 3개 인자로 전달되므로, 코드·명칭은 `code`, `name`으로 받고 추가 컬럼(예: `currency`)이 필요할 때 세 번째 인자 `rowData`를 참조합니다.

### 4.3 파워빌더 `ue_setcodesearch` 동적 WHERE 절(`addWhere`) 연동 표준

파워빌더 화면(`.srw`)의 `dw_c::ue_setcodesearch` 또는 `dw_list::ue_setcodesearch` 이벤트에 정의된 동적 `rs_Where` 및 return `seq` 값을 100% 반영합니다.

1. **상단 필터바 바인딩 시 `addWhere` 함수 지정**:
   - `DynamicCodeSearch.bind()` 호출 시 `addWhere` 옵션(함수 또는 문자열)을 지정하여 기준일자(`filterYmd`) 및 작업일자(`idt_workdate`) 기준으로 해지일자(`HAEJI_YMD`) 검증 등 동적 조건을 실시간 생성하여 서버로 전달합니다:
     ```javascript
     codeSearchInstance = window.DynamicCodeSearch.bind({
         inputEl: "#filterXx",
         btnEl: "#btnCodeSearchXx",
         textEl: "#textXxName",
         columnNm: "rcd",
         seq: 4, // 파워빌더 ue_setcodesearch의 RETURN seq 값 일치
         pane: currentPane,
         getCorpGr: function () {
             return window.resolveCorpGr ? window.resolveCorpGr(currentPane) : "";
         },
         addWhere: function () {
             // w_ja035b.srw dw_c::ue_setcodesearch:
             // rs_Where = "nvl(HAEJI_YMD, '" + string (dw_c.object.ymd [1],'yyyy.mm.dd') + "') >= '" + string (idt_workdate,'yyyy.mm.dd') + "'"
             var ymd = window.getFilterYmd ? window.getFilterYmd(currentPane, 'YYYY.MM.DD') : "";
             return "nvl(HAEJI_YMD, '" + ymd + "') >= '" + ymd + "'";
         },
         onSelect: function (code, name, rowData) { ... }
     });
     ```
2. **그리드 내부 돋보기 팝업(`openModal`) 및 수기 코드 검증(`cellEdited`) 시 `addWhere` 전달**:
   - 그리드 셀 돋보기 클릭 시 `DynamicCodeSearch.openModal({ columnNm: 'rcd', seq: 4, addWhere: addWhere, ... })`로 전달합니다.
   - 그리드 셀 수기 입력 시 `/api/common/code-search/get?columnNm=rcd&seq=4&corpGr=...&code=...&addWhere=...` 파라미터를 누락 없이 바인딩하여 유효성 검증에서도 동일한 조건이 적용되도록 보장합니다.

---

## 5. 공통 JS 유틸리티 함수 (개별 중복 작성 엄격 금지)

공통 스크립트 [common.js](file:///d:/work/java_aams_html_ver/src/main/resources/static/js/common.js)에 이미 정의된 유틸리티 함수들을 무조건 재사용하며, 개별 화면 스크립트 내에서 함수를 로컬로 재정의하는 행위(Zero-Garbage Code 위반)를 엄격히 금지합니다.

### 5.1 회사그룹(`corpGr`) 추출
```javascript
// 금지: function resolveCorpGr() { ... } 로컬 작성
// 표준 사용:
var corpGr = resolveCorpGr(currentPane); // 또는 getFilterCorpGr(currentPane)
```

### 5.2 조회일자(`filterYmd`) 추출
```javascript
// 금지: function getFilterYmd() { ... } 로컬 작성
// 표준 사용:
var ymdDefault = getFilterYmd(currentPane);                // "2026-10-13" (YYYY-MM-DD 기본형)
var ymdRaw     = getFilterYmd(currentPane, 'YYYYMMDD');     // "20261013"   (8자리 순수 숫자)
var ymdDot     = getFilterYmd(currentPane, 'YYYY.MM.DD');   // "2026.10.13" (점 구분자)
```

### 5.3 공통 UI 토스트 알림 및 대화상자
브라우저 기본 `window.alert`는 UI 흐름을 차단하고 심미성을 해치므로 절대 사용하지 않고 공통 모달/토스트를 호출합니다:
```javascript
// 1) 토스트 알림 (type: 'info' | 'success' | 'warning' | 'error', duration 기본 3000ms)
showToast("정상적으로 처리되었습니다.", "success");
showToast("필수 입력 항목이 누락되었습니다.", "warning", 4000);

// 2) 확인 대화상자 모달
showAlert("작업을 진행하시겠습니까?", function() {
    console.log("사용자 확인 완료");
});

// 3) 모달 백드롭 및 ESC 키 닫기 바인딩
setupModalBackdrop(modalElement, function() {
    modalElement.style.display = 'none';
});
```

### 5.4 숫자, 통화 및 백분율 포맷터
```javascript
// 1) 천단위 콤마 및 소수점 자리수 포맷팅
var formattedNum = formatNumber(1234567.89, 2); // "1,234,567.89"
var integerNum   = formatNumber(1234567, 0);    // "1,234,567"

// 2) 백분율 포맷팅
var formattedPct = formatPercent(12.3456, 2);   // "12.35%"
```

---

## 6. 클라이언트 스토리지 및 세션 기반 작업일자 관리 표준 (Zero-Stale-LocalStorage-Date 원칙)

> [!IMPORTANT]
> **영업일자(workDate) 및 전영업일자(junyongDate)의 localStorage 저장 절대 금지**  
> 1. `localStorage`는 브라우저를 닫아도 영구 유지되는 영속 스토리지입니다.  
> 2. `workDate`(영업일자)와 `junyongDate`(전영업일자)는 DB 마감 처리, 날짜 경과, 그리고 **회사그룹(`corpGr`) 변경 시마다 달라지는 동적 업무 기준일자**입니다.  
> 3. 이를 `localStorage`에 저장하면 날짜가 변경되거나 다른 회사로 전환해도 오래된 날짜(Stale Cache)가 영구 보존되어 화면의 일자가 왜곡되는 치명적 결함이 발생합니다.  
> 4. 따라서 **날짜 관련 정보는 반드시 브라우저 세션 생명주기를 따르는 `sessionStorage`에서만 관리**하며, 회사 변경 시 백엔드 API(`/api/auth/switch-company`, `/api/common/workdate`)의 최신 `SZX0AA.HYUN_YMD`를 수신하여 `sessionStorage`와 런타임 메모리에 즉시 갱신합니다.

1. **스토리지 역할 분리 규격**:
   - `localStorage`: 장기 인증 토큰(`accessToken`, `refreshToken`), 사용자 고유 식별자(`userId`, `userNm`, `corpGr`) 등 영속 데이터만 저장.
   - `sessionStorage`: 현재 탭 세션의 MDI 탭 상태(`AAMS_MDI_TABS_STATE`), 현재 작업회사의 최신 영업일자(`workDate`, `workYmd`), 전영업일자(`junyongDate`, `junyongYmd`), 화면 캐시(`aams_work_dates`) 보관.
2. **로고 클릭 및 회사 변경 시 실시간 동기화 (`selectCompany`)**:
   - 상단 헤더 로고 또는 사이드바 로고 클릭 후 회사 변경 모달에서 새 회사를 선택했을 때, 백엔드 `/api/auth/switch-company` 응답으로 반환되는 새 회사의 `corpGr`, `workDate`, `workYmd`, `junyongDate`를 `sessionStorage`에 즉시 반영하고, `localStorage`에 남아있던 오래된 날짜 키는 완전 삭제(`removeItem`)한다.
   - 전역 런타임 변수(`window.currentCorpGr`, `window.currentWorkDate`, `window.currentJunyongDate`) 및 `WorkDateSyncManager`에 즉시 반영 후 화면을 갱신한다.

---

## 7. 그리드 서브 네비게이션 버튼 (`fragments/grid/detail_nav.html`) 권한 표준

파워빌더 `fw_u_dwo.sru` 및 화면별 `.srw`/`.sru` 소스의 **`islist4subbtnauth`** 10자리 권한 마스크를 `fragments/grid/detail_nav :: detailNav(targetGrid=..., fileName=..., buttons=...)`의 `buttons` 값으로 그대로 사용한다.

1. **10자리 마스크 자리별 의미 (`fw_u_dwo.sru` 표준)**:
   - `1:save`, `2:load`, `3:excel`, `4:input(행추가)`, `5:copy(행복사)`, `6:delete(행삭제)`, `7:first(첫행)`, `8:prior(이전행)`, `9:next(다음행)`, `10:last(마지막행)`
   - `.srw`/`.sru`에 `islist4subbtnauth`가 명시되지 않은 경우 `fw_u_dwo` 기본값 **`'0011111001'`**을 사용한다.
2. **`eb_*_false` 속성 오버라이드 반영**:
   - `eb_new_false = true` → 4번째 자리를 `'0'`으로 치환
   - `eb_copy_false = true` → 5번째 자리를 `'0'`으로 치환
   - `eb_delete_false = true` → 6번째 자리를 `'0'`으로 치환
3. **임의 값 사용 금지**:
   - `'1111111111'`, `'all'`, 또는 임의 키워드(`'excel,first,last'` 등) 대신 반드시 파워빌더 소스 기준 10자리 마스크 문자열을 사용한다.

---

## 8. 그리드 셀 내 코드검색(`p_xx_`) 및 달력(`p_dd_`) 버튼 통합 표준 (`common.js`)

그리드 내 코드 검색(`p_xx_`) 및 달력 선택(`p_dd_`) 버튼은 별도의 좁은 컬럼으로 분리하지 않고, 해당 코드/날짜 컬럼 정의 내부에 공통 포매터를 직접 연결하여 셀 우측에 일체형(`.aams-code-cell`)으로 표시한다.

1. **날짜(`p_dd_`) 컬럼 표준 — `window.aamsDatePickerFormatter`**:
   - 별도 `_btn_*` / `p_dd_*` 컬럼을 만들지 않고 날짜 컬럼 정의에 다음 속성을 지정한다:
     - `formatter: window.aamsDatePickerFormatter`
     - `_calTitle`: 버튼 툴팁 문자열 (기본값 `'날짜 선택'`)
     - `_openCalendar: function(e, cell) { ... }` (달력 팝업 호출 및 `row.update(...)`)
     - `_isCalDisabled: function(cell) { ... }` (선택, 행 보호 조건 등으로 버튼 비활성화가 필요한 경우)
     - `_formatDate: function(raw, cell) { ... }` (선택, `formatDateVal` 외 커스텀 날짜 포맷이 필요한 경우)
   - 합계행(`isSummaryRow`)에서는 `aamsDatePickerFormatter`가 자동으로 빈 문자열을 반환한다.
2. **코드 검색(`p_xx_`) 컬럼 표준 — `window.aamsCodeSearchFormatter`**:
   - 코드 컬럼 정의에 `formatter: window.aamsCodeSearchFormatter`, `_openSearch: function(e, cell) { ... }`, `_searchTitle`, `_isSearchDisabled`를 지정하고, `cellEdited`에서 `DynamicCodeSearch.resolveCodeForCell`을 호출한다.
