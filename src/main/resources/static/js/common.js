/**
 * AAMS Common Utility & Module Script
 */

/**
 * Safe fetch JSON with 401 & session expiry error handling
 */
function safeFetchJson(url, options) {
    return fetch(url, options)
        .then(res => {
            if (res.status === 401) {
                window.location.href = '/login?expired=true';
                return null;
            }
            return res.json();
        })
        .then(data => {
            if (data && data.status === 'EXPIRED') {
                window.location.href = '/login?expired=true';
                return null;
            }
            return data;
        })
        .catch(err => {
            console.error('Fetch error for ' + url + ':', err);
            return null;
        });
}
window.safeFetchJson = safeFetchJson;

/**
 * Common HTML Escape Helper
 */
function escapeHtml(str) {
    if (!str) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#039;');
}
window.escapeHtml = escapeHtml;

/**
 * Security Access Verification for corpGr Cookie
 * If corpGr/savedCorpGr cookie is missing during authenticated access, prompt error and force logout on OK click.
 */
function verifyCorpGrCookie() {
    const path = window.location.pathname;
    if (path.includes('/login') || path.includes('/w_login_aams')) {
        return true;
    }

    const corpGrCookie = (typeof getCookie === 'function') ? (getCookie('savedCorpGr') || getCookie('corpGr')) : null;
    if (!corpGrCookie || !corpGrCookie.trim()) {
        alert('비정상적인 접근입니다.');
        handleLogout();
        return false;
    }
    return true;
}

/**
/**
 * Safe Resolution for Current corpGr / filterCorpGr
 * 1. 현재 화면/탭 pane 내 필터에 corpGr 관련 dddw/선택 요소(#filterCorpGr, select[name='corpGr'])가 직접 존재하는 경우:
 *    -> 해당 화면 필터의 선택값을 최우선으로 반환
 * 2. 현재 화면/탭 pane 내 필터에 corpGr 관련 dddw가 없는 경우 (예: w_ja010f 등):
 *    -> 다른 화면에서 바꾼 쿠키(savedCorpGr)나 전역 상태로 오염되지 않도록,
 *       "엑세스 토큰에 저장된 로그인 사용자의 corpGr"을 최우선으로 반환!
 *       (window.tokenCorpGr, meta[name='token-corp-gr'], userCorpGr 불변 쿠키)
 */
function resolveCorpGr(pane) {
    if (!pane && window.currentPane) pane = window.currentPane;

    // 1. 현재 화면/탭 pane의 필터 영역에 corpGr 관련 dddw/선택 요소가 직접 존재하는지 확인
    const paneSelectEl = pane ? (pane.querySelector("#filterCorpGr") || pane.querySelector("select[name='corpGr']")) : null;
    if (paneSelectEl && paneSelectEl.value && String(paneSelectEl.value).trim()) {
        return String(paneSelectEl.value).trim();
    }

    // 2. filter에 corpGr 관련 dddw가 없는 경우 -> 엑세스토큰에 저장된 corpGr을 최우선 반환
    // 2-1) MDI 메인 프레임워크 전역 변수 (UserPrincipal에서 추출 주입)
    if (window.tokenCorpGr && String(window.tokenCorpGr).trim()) {
        return String(window.tokenCorpGr).trim();
    }
    // 2-2) 메타 태그 (w_home5.html)
    const metaTokenEl = document.querySelector('meta[name="token-corp-gr"]');
    if (metaTokenEl && metaTokenEl.content && String(metaTokenEl.content).trim()) {
        return String(metaTokenEl.content).trim();
    }
    // 2-3) 불변 사용자 소속 토큰 쿠키 (userCorpGr)
    const mUser = document.cookie.match(/(?:^|;\s*)userCorpGr=([^;]*)/);
    if (mUser && mUser[1]) {
        const val = decodeURIComponent(mUser[1]).trim();
        if (val) return val;
    }
    // 2-4) 현재 화면/탭 pane에 서버가 주입한 data-token-corp-gr 속성
    if (pane && typeof pane.getAttribute === 'function') {
        const paneTokenCorp = pane.getAttribute('data-token-corp-gr');
        if (paneTokenCorp && paneTokenCorp.trim()) return paneTokenCorp.trim();
    }

    // 3. 글로벌 상단 헤더 셀렉트박스(#corpGrSelect) 확인 (전사 관리자 모달 등)
    const globalCorpEl = document.getElementById("corpGrSelect");
    if (globalCorpEl && globalCorpEl.value && String(globalCorpEl.value).trim()) {
        return String(globalCorpEl.value).trim();
    }

    // 4. 최후의 폴백 (비로그인 환경 등)
    if (window.currentCorpGr && String(window.currentCorpGr).trim()) return String(window.currentCorpGr).trim();
    if (typeof g_corp_gr !== 'undefined' && g_corp_gr && String(g_corp_gr).trim()) return String(g_corp_gr).trim();

    const m = document.cookie.match(/(?:^|;\s*)savedCorpGr=([^;]*)/) 
           || document.cookie.match(/(?:^|;\s*)corpGr=([^;]*)/);
    if (m && m[1]) return decodeURIComponent(m[1]).trim();

    return "";
}

/**
 * 활성 화면/세션의 운용사명(corpNm, companyName) 추출 공통 헬퍼
 */
function resolveCorpNm(pane) {
    if (!pane && window.currentPane) pane = window.currentPane;

    // 1. 현재 화면/탭 pane에 서버가 주입한 data-corp-nm 또는 data-company-name 속성
    if (pane && typeof pane.getAttribute === 'function') {
        const paneCorpNm = pane.getAttribute('data-corp-nm') || pane.getAttribute('data-company-name');
        if (paneCorpNm && paneCorpNm.trim() && paneCorpNm.trim() !== '자사적용') {
            return paneCorpNm.trim();
        }
    }

    // 2. MDI 전역 변수
    if (window.currentCompanyName && String(window.currentCompanyName).trim()) {
        return String(window.currentCompanyName).trim();
    }
    if (window.currentCorpNm && String(window.currentCorpNm).trim()) {
        return String(window.currentCorpNm).trim();
    }

    // 3. sessionStorage
    try {
        const sCorpNm = sessionStorage.getItem('corpNm') || sessionStorage.getItem('companyName');
        if (sCorpNm && sCorpNm.trim()) return sCorpNm.trim();
    } catch(e) {}

    // 4. localStorage
    try {
        const lCorpNm = localStorage.getItem('corpNm') || localStorage.getItem('companyName');
        if (lCorpNm && lCorpNm.trim()) return lCorpNm.trim();
    } catch(e) {}

    // 5. 쿠키 (corpNm, companyName)
    const mCorpNm = document.cookie.match(/(?:^|;\s*)corpNm=([^;]*)/)
                 || document.cookie.match(/(?:^|;\s*)companyName=([^;]*)/);
    if (mCorpNm && mCorpNm[1]) {
        try {
            return decodeURIComponent(mCorpNm[1]).trim();
        } catch(e) {
            return mCorpNm[1].trim();
        }
    }

    return "";
}

function getFilterCorpNm(pane) {
    return resolveCorpNm(pane);
}
window.resolveCorpGr = resolveCorpGr;
window.getFilterCorpGr = resolveCorpGr;

/**
 * Safe Resolution for Current Filter Date (filterYmd)
 * 화면 상단 필터바의 기준일자(filterYmd 또는 ymd input)를 추출하여 지정한 포맷으로 안전하게 반환합니다.
 * 
 * @param {HTMLElement|string} [pane] - 현재 화면/탭 컨테이너 요소 (생략 시 document 전체에서 탐색, 포맷 문자열일 경우 format으로 간주)
 * @param {string} [format='YYYY-MM-DD'] - 반환 포맷:
 *      'YYYY-MM-DD' (기본값: "2026-10-06")
 *      'YYYYMMDD'   (숫자만 8자리: "20261006")
 *      'YYYY.MM.DD' (점 구분자: "2026.10.06")
 * @returns {string} 포맷팅된 날짜 문자열
 * 
 * 사용 예:
 *   resolveFilterYmd(pane)               // "2026-10-06" (기본 yyyy-MM-dd)
 *   resolveFilterYmd(pane, 'YYYYMMDD')   // "20261006"
 *   resolveFilterYmd(pane, 'YYYY.MM.DD') // "2026.10.06"
 *   getFilterYmd(pane)                   // resolveFilterYmd 별칭
 *   getFilterYmd('YYYYMMDD')             // pane 생략 축약 호출
 *   getFilterYmd()                       // 기본 오늘/선택일자 "2026-10-06"
 */
function resolveFilterYmd(pane, format) {
    let targetFormat = format;
    let targetPane = pane;

    if (typeof pane === 'string' && !format) {
        var upper = pane.toUpperCase();
        if (upper === 'YYYY-MM-DD' || upper === 'YYYYMMDD' || upper === 'YYYY.MM.DD' || upper === 'RAW') {
            targetFormat = upper;
            targetPane = null;
        }
    }
    if (!targetFormat) targetFormat = 'YYYY-MM-DD';
    targetFormat = targetFormat.toUpperCase();

    const root = (targetPane && typeof targetPane.querySelector === 'function') ? targetPane : document;
    const input = root.querySelector('#filterYmd')
               || root.querySelector('input[name="ymd"]')
               || root.querySelector('.aams-calendar-input');

    let rawVal = '';
    if (input && input.value) {
        rawVal = String(input.value).trim();
    } else if (input && input.getAttribute('value')) {
        rawVal = String(input.getAttribute('value')).trim();
    }

    if (!rawVal) {
        if (window.currentWorkDate) {
            rawVal = String(window.currentWorkDate).trim();
        } else {
            const today = new Date();
            const y = today.getFullYear();
            const m = String(today.getMonth() + 1).padStart(2, '0');
            const d = String(today.getDate()).padStart(2, '0');
            rawVal = `${y}-${m}-${d}`;
        }
    }

    const clean = rawVal.replace(/[^0-9]/g, '');
    if (clean.length === 8) {
        const y = clean.substring(0, 4);
        const m = clean.substring(4, 6);
        const d = clean.substring(6, 8);
        if (targetFormat === 'YYYYMMDD') {
            return clean;
        } else if (targetFormat === 'YYYY.MM.DD') {
            return `${y}.${m}.${d}`;
        } else {
            return `${y}-${m}-${d}`;
        }
    }

    if (targetFormat === 'YYYYMMDD') {
        return rawVal.replace(/[^0-9]/g, '');
    }
    return rawVal;
}
window.resolveFilterYmd = resolveFilterYmd;
window.getFilterYmd = resolveFilterYmd;

/**
 * 기준일자로부터 N개월 전 날짜 계산 유틸리티 (오버플로우 방지)
 * @param {string} dateStr - 'YYYY-MM-DD', 'YYYY.MM.DD', 'YYYYMMDD'
 * @param {number} [months=3] - 감산할 개월 수 (기본 3)
 * @param {string} [delimiter] - 구분자 (미지정 시 입력값 구분자 유지)
 * @returns {string} N개월 전 날짜
 */
function calcMonthsBeforeDate(dateStr, months, delimiter) {
    months = (typeof months === 'number') ? months : 3;
    if (!dateStr) return '';
    const clean = String(dateStr).replace(/[^0-9]/g, '');
    if (clean.length < 8) return dateStr;
    const y = parseInt(clean.substring(0, 4), 10);
    const m = parseInt(clean.substring(4, 6), 10);
    const d = parseInt(clean.substring(6, 8), 10);

    let targetM = m - months;
    let targetY = y;
    while (targetM <= 0) {
        targetM += 12;
        targetY -= 1;
    }
    const maxDays = new Date(targetY, targetM, 0).getDate();
    const targetD = Math.min(d, maxDays);

    const mm = String(targetM).padStart(2, '0');
    const dd = String(targetD).padStart(2, '0');
    const delim = delimiter !== undefined ? delimiter : (String(dateStr).includes('.') ? '.' : (String(dateStr).includes('-') ? '-' : ''));
    if (!delim) return `${targetY}${mm}${dd}`;
    return `${targetY}${delim}${mm}${delim}${dd}`;
}
window.calcMonthsBeforeDate = calcMonthsBeforeDate;

/**
 * 기준월로부터 N개월 전 월 계산 유틸리티
 * @param {string} monthStr - 'YYYY-MM', 'YYYY.MM', 'YYYYMM'
 * @param {number} [months=3] - 감산할 개월 수 (기본 3)
 * @param {string} [delimiter] - 구분자 (미지정 시 입력값 구분자 유지)
 * @returns {string} N개월 전 월
 */
function calcMonthsBeforeMonth(monthStr, months, delimiter) {
    months = (typeof months === 'number') ? months : 3;
    if (!monthStr) return '';
    const clean = String(monthStr).replace(/[^0-9]/g, '');
    if (clean.length < 6) return monthStr;
    const y = parseInt(clean.substring(0, 4), 10);
    const m = parseInt(clean.substring(4, 6), 10);

    let targetM = m - months;
    let targetY = y;
    while (targetM <= 0) {
        targetM += 12;
        targetY -= 1;
    }
    const mm = String(targetM).padStart(2, '0');
    const delim = delimiter !== undefined ? delimiter : (String(monthStr).includes('.') ? '.' : (String(monthStr).includes('-') ? '-' : ''));
    if (!delim) return `${targetY}${mm}`;
    return `${targetY}${delim}${mm}`;
}
window.calcMonthsBeforeMonth = calcMonthsBeforeMonth;

/**
 * Safe Resolution for Current Filter Start Date (filterFYmd / filterFymd)
 * 화면 상단 기간 필터바의 시작일자를 추출하여 지정한 포맷으로 안전하게 반환합니다.
 * @param {HTMLElement|string} [pane] - 현재 화면/탭 컨테이너 요소
 * @param {string} [format='YYYY-MM-DD'] - 반환 포맷 ('YYYY-MM-DD', 'YYYYMMDD', 'YYYY.MM.DD')
 * @returns {string} 포맷팅된 날짜 문자열
 */
function resolveFilterFymd(pane, format) {
    if (!pane && window.currentPane) pane = window.currentPane;
    let targetFormat = format;
    let targetPane = pane;
    if (typeof pane === 'string' && !format) {
        var upper = pane.toUpperCase();
        if (upper === 'YYYY-MM-DD' || upper === 'YYYYMMDD' || upper === 'YYYY.MM.DD' || upper === 'RAW') {
            targetFormat = upper;
            targetPane = null;
        }
    }
    if (!targetFormat) targetFormat = 'YYYY-MM-DD';
    targetFormat = targetFormat.toUpperCase();

    const root = (targetPane && typeof targetPane.querySelector === 'function') ? targetPane : document;
    const input = root.querySelector('#filterFYmd')
               || root.querySelector('#filterFymd')
               || root.querySelector('input[name="fYmd"]')
               || root.querySelector('input[name="fymd"]')
               || root.querySelector('input.range-calendar-input:first-of-type');

    let rawVal = '';
    if (input && input.value) rawVal = String(input.value).trim();
    else if (input && input.getAttribute('value')) rawVal = String(input.getAttribute('value')).trim();

    if (!rawVal) {
        var baseTymd = resolveFilterTymd(targetPane, 'YYYY-MM-DD');
        if (baseTymd) {
            var fymd3m = calcMonthsBeforeDate(baseTymd, 3, '-');
            const clean = fymd3m.replace(/[^0-9]/g, '');
            if (targetFormat === 'YYYYMMDD') return clean;
            if (targetFormat === 'YYYY.MM.DD') return fymd3m.replace(/-/g, '.');
            return fymd3m;
        }
        return resolveFilterYmd(targetPane, targetFormat);
    }

    const clean = rawVal.replace(/[^0-9]/g, '');
    if (clean.length === 8) {
        const y = clean.substring(0, 4);
        const m = clean.substring(4, 6);
        const d = clean.substring(6, 8);
        if (targetFormat === 'YYYYMMDD') return clean;
        if (targetFormat === 'YYYY.MM.DD') return `${y}.${m}.${d}`;
        return `${y}-${m}-${d}`;
    }
    if (targetFormat === 'YYYYMMDD') return clean;
    return rawVal;
}
window.resolveFilterFymd = resolveFilterFymd;
window.getFilterFymd = resolveFilterFymd;
window.getFilterFYmd = resolveFilterFymd;

/**
 * Safe Resolution for Current Filter End Date (filterTYmd / filterTymd)
 * 화면 상단 기간 필터바의 종료일자를 추출하여 지정한 포맷으로 안전하게 반환합니다.
 * @param {HTMLElement|string} [pane] - 현재 화면/탭 컨테이너 요소
 * @param {string} [format='YYYY-MM-DD'] - 반환 포맷 ('YYYY-MM-DD', 'YYYYMMDD', 'YYYY.MM.DD')
 * @returns {string} 포맷팅된 날짜 문자열
 */
function resolveFilterTymd(pane, format) {
    if (!pane && window.currentPane) pane = window.currentPane;
    let targetFormat = format;
    let targetPane = pane;
    if (typeof pane === 'string' && !format) {
        var upper = pane.toUpperCase();
        if (upper === 'YYYY-MM-DD' || upper === 'YYYYMMDD' || upper === 'YYYY.MM.DD' || upper === 'RAW') {
            targetFormat = upper;
            targetPane = null;
        }
    }
    if (!targetFormat) targetFormat = 'YYYY-MM-DD';
    targetFormat = targetFormat.toUpperCase();

    const root = (targetPane && typeof targetPane.querySelector === 'function') ? targetPane : document;
    const input = root.querySelector('#filterTYmd')
               || root.querySelector('#filterTymd')
               || root.querySelector('input[name="tYmd"]')
               || root.querySelector('input[name="tymd"]')
               || root.querySelector('input.range-calendar-input:last-of-type');

    let rawVal = '';
    if (input && input.value) rawVal = String(input.value).trim();
    else if (input && input.getAttribute('value')) rawVal = String(input.getAttribute('value')).trim();

    if (!rawVal) {
        return resolveFilterYmd(targetPane, targetFormat);
    }

    const clean = rawVal.replace(/[^0-9]/g, '');
    if (clean.length === 8) {
        const y = clean.substring(0, 4);
        const m = clean.substring(4, 6);
        const d = clean.substring(6, 8);
        if (targetFormat === 'YYYYMMDD') return clean;
        if (targetFormat === 'YYYY.MM.DD') return `${y}.${m}.${d}`;
        return `${y}-${m}-${d}`;
    }
    if (targetFormat === 'YYYYMMDD') return clean;
    return rawVal;
}
window.resolveFilterTymd = resolveFilterTymd;
window.getFilterTymd = resolveFilterTymd;
window.getFilterTYmd = resolveFilterTymd;

/**
 * Safe Resolution for Current Filter Start Month (filterFMm / filterFmm)
 * 화면 상단 기간 월 필터바의 시작월을 추출하여 지정한 포맷으로 안전하게 반환합니다.
 */
function resolveFilterFmm(pane, format) {
    if (!pane && window.currentPane) pane = window.currentPane;
    let targetFormat = format;
    let targetPane = pane;
    if (typeof pane === 'string' && !format) {
        var upper = pane.toUpperCase();
        if (upper === 'YYYY-MM' || upper === 'YYYYMM' || upper === 'YYYY.MM') {
            targetFormat = upper;
            targetPane = null;
        }
    }
    if (!targetFormat) targetFormat = 'YYYY-MM';
    targetFormat = targetFormat.toUpperCase();

    const root = (targetPane && typeof targetPane.querySelector === 'function') ? targetPane : document;
    const input = root.querySelector('#filterFMm')
               || root.querySelector('#filterFmm')
               || root.querySelector('input[name="fMm"]')
               || root.querySelector('input[name="fmm"]');

    let rawVal = '';
    if (input && input.value) rawVal = String(input.value).trim();
    else if (input && input.getAttribute('value')) rawVal = String(input.getAttribute('value')).trim();

    if (!rawVal) {
        var baseTmm = resolveFilterTmm(targetPane, 'YYYY-MM');
        if (baseTmm) {
            rawVal = calcMonthsBeforeMonth(baseTmm, 3, '-');
        }
    }

    const clean = rawVal.replace(/[^0-9]/g, '');
    if (clean.length === 6) {
        const y = clean.substring(0, 4);
        const m = clean.substring(4, 6);
        if (targetFormat === 'YYYYMM') return clean;
        if (targetFormat === 'YYYY.MM') return `${y}.${m}`;
        return `${y}-${m}`;
    }
    return rawVal;
}
window.resolveFilterFmm = resolveFilterFmm;
window.getFilterFmm = resolveFilterFmm;
window.getFilterFMm = resolveFilterFmm;

/**
 * Safe Resolution for Current Filter End Month (filterTMm / filterTmm)
 * 화면 상단 기간 월 필터바의 종료월을 추출하여 지정한 포맷으로 안전하게 반환합니다.
 */
function resolveFilterTmm(pane, format) {
    if (!pane && window.currentPane) pane = window.currentPane;
    let targetFormat = format;
    let targetPane = pane;
    if (typeof pane === 'string' && !format) {
        var upper = pane.toUpperCase();
        if (upper === 'YYYY-MM' || upper === 'YYYYMM' || upper === 'YYYY.MM') {
            targetFormat = upper;
            targetPane = null;
        }
    }
    if (!targetFormat) targetFormat = 'YYYY-MM';
    targetFormat = targetFormat.toUpperCase();

    const root = (targetPane && typeof targetPane.querySelector === 'function') ? targetPane : document;
    const input = root.querySelector('#filterTMm')
               || root.querySelector('#filterTmm')
               || root.querySelector('input[name="tMm"]')
               || root.querySelector('input[name="tmm"]');

    let rawVal = '';
    if (input && input.value) rawVal = String(input.value).trim();
    else if (input && input.getAttribute('value')) rawVal = String(input.getAttribute('value')).trim();

    if (!rawVal) {
        var detectedCorpGr = (typeof resolveCorpGr === 'function') ? resolveCorpGr(targetPane) : '';
        var syncYmd = (window.WorkDateSyncManager && typeof window.WorkDateSyncManager.getWorkDate === 'function')
            ? window.WorkDateSyncManager.getWorkDate(detectedCorpGr)
            : '';
        if (syncYmd && syncYmd.length >= 7) {
            rawVal = syncYmd.substring(0, 7);
        }
    }

    const clean = rawVal.replace(/[^0-9]/g, '');
    if (clean.length === 6) {
        const y = clean.substring(0, 4);
        const m = clean.substring(4, 6);
        if (targetFormat === 'YYYYMM') return clean;
        if (targetFormat === 'YYYY.MM') return `${y}.${m}`;
        return `${y}-${m}`;
    }
    return rawVal;
}
window.resolveFilterTmm = resolveFilterTmm;
window.getFilterTmm = resolveFilterTmm;
window.getFilterTMm = resolveFilterTmm;

/**
 * Filter Calendar 자동 초기화 헬퍼 (initCalendar 보일러플레이트 제거용)
 * @param {HTMLElement} [pane] - 화면 탭 컨테이너
 * @param {object|string} [options] - 초기 옵션 또는 initialYmd
 */
function initFilterCalendar(pane, options) {
    if (!pane && window.currentPane) pane = window.currentPane;
    options = options || {};
    if (typeof options === 'string') options = { initialYmd: options };

    const root = (pane && typeof pane.querySelector === 'function') ? pane : document;

    var detectedCorpGr = (typeof resolveCorpGr === 'function') ? resolveCorpGr(pane) : '';
    var syncYmd = (window.WorkDateSyncManager && typeof window.WorkDateSyncManager.getWorkDate === 'function')
        ? window.WorkDateSyncManager.getWorkDate(detectedCorpGr)
        : '';

    // 1) 기간 일자 달력 체크 (filterFYmd & filterTYmd)
    const fymdInput = root.querySelector(options.fymdId ? '#' + options.fymdId : '#filterFYmd, #filterFymd');
    const tymdInput = root.querySelector(options.tymdId ? '#' + options.tymdId : '#filterTYmd, #filterTymd');
    if (fymdInput && tymdInput && window.AamsCalendar && typeof window.AamsCalendar.initRange === 'function') {
        var curTYmd = options.initialTYmd || options.initialYmd || tymdInput.value || syncYmd || '';
        if (curTYmd && (!tymdInput.value || tymdInput.value.trim() === '')) {
            tymdInput.value = curTYmd;
        }
        var curFYmd = options.initialFYmd || options.initialFymd || fymdInput.value || '';
        // ftymd 표준: 시작일자가 없거나 종료일자와 같은 경우 3달 전 날짜로 자동 지정
        if (!curFYmd || curFYmd === curTYmd) {
            curFYmd = calcMonthsBeforeDate(curTYmd || syncYmd, 3, (curTYmd.includes('-') ? '-' : '.'));
            fymdInput.value = curFYmd;
        }

        window.AamsCalendar.initRange(fymdInput.id || 'filterFYmd', tymdInput.id || 'filterTYmd', {
            pane: pane,
            initialFYmd: curFYmd,
            initialTYmd: curTYmd,
            onSelect: options.onSelect
        });
        return;
    }

    // 2) 기간 월(From-To Month) 체크 (filterFMm & filterTMm)
    const fMmInput = root.querySelector(options.fmmId ? '#' + options.fmmId : '#filterFMm, #filterFmm, input[name="fMm"], input[name="fmm"]');
    const tMmInput = root.querySelector(options.tmmId ? '#' + options.tmmId : '#filterTMm, #filterTmm, input[name="tMm"], input[name="tmm"]');
    if (fMmInput && tMmInput) {
        var curTMm = options.initialTMm || tMmInput.value || (syncYmd && syncYmd.length >= 7 ? syncYmd.substring(0, 7) : '');
        if (curTMm && (!tMmInput.value || tMmInput.value.trim() === '')) {
            tMmInput.value = curTMm;
        }
        var curFMm = options.initialFMm || fMmInput.value || '';
        // ftmm 표준: 시작월이 없거나 종료월과 같은 경우 3달 전 월로 자동 지정
        if (!curFMm || curFMm === curTMm) {
            curFMm = calcMonthsBeforeMonth(curTMm, 3, (curTMm.includes('.') ? '.' : '-'));
            fMmInput.value = curFMm;
        }
        return;
    }

    // 3) 단일 달력 및 연월(Month) 달력 체크
    const isMonthMode = (options.mode === 'month' || options.type === 'month' || options.inputId === 'filterYm' || (options.inputId && options.inputId.includes('Ym') && !options.inputId.includes('Ymd')));
    const inputId = options.inputId || (isMonthMode ? 'filterYm' : 'filterYmd');
    const input = root.querySelector('#' + inputId)
               || (isMonthMode ? root.querySelector('input[name="ym"]') : root.querySelector('input[name="ymd"]'))
               || root.querySelector('.aams-calendar-input');
    if (!input) return;

    let defaultVal = syncYmd;
    if (isMonthMode && syncYmd && syncYmd.length >= 7) {
        defaultVal = syncYmd.substring(0, 7);
    }
    const initialVal = isMonthMode
        ? (options.initialYm || options.initialYmd || input.value || (input.getAttribute ? input.getAttribute('value') : '') || defaultVal || '')
        : (syncYmd || options.initialYmd || input.value || (input.getAttribute ? input.getAttribute('value') : '') || '');

    if (initialVal) {
        input.value = (!isMonthMode && window.AamsCalendar && typeof window.AamsCalendar.normalizeDateInput === 'function')
            ? window.AamsCalendar.normalizeDateInput(initialVal)
            : initialVal;
    }

    if (window.AamsCalendar) {
        if (isMonthMode && typeof window.AamsCalendar.initMonth === 'function') {
            window.AamsCalendar.initMonth(input.id || inputId, {
                pane: pane,
                initialYmd: input.value || initialVal,
                onSelect: options.onSelect
            });
        } else if ((options.datesApiUrl || (Array.isArray(options.highlightDates) && options.highlightDates.length > 0) || options.highlight === true)
                && typeof window.AamsCalendar.init === 'function') {
            window.AamsCalendar.init(input.id || inputId, {
                pane: pane,
                initialYmd: input.value || initialVal,
                highlightDates: Array.isArray(options.highlightDates) ? options.highlightDates : [],
                datesApiUrl: options.datesApiUrl || null,
                corpGr: options.corpGr || detectedCorpGr,
                historyTitle: options.historyTitle || '데이터 존재',
                onSelect: options.onSelect
            });
        } else if (typeof window.AamsCalendar.initSimple === 'function') {
            window.AamsCalendar.initSimple(input.id || inputId, {
                pane: pane,
                initialYmd: input.value || initialVal,
                onSelect: options.onSelect
            });
        }
    }
}
window.initFilterCalendar = initFilterCalendar;

/**
 * Filter DDDW 2칸 분할 셀렉트박스 자동 초기화 헬퍼 (initDddw 보일러플레이트 제거용)
 * @param {HTMLElement} [pane] - 화면 탭 컨테이너
 * @param {object} config - 설정 객체:
 *      selectId: 셀렉트박스 ID (기본: 'filterDddw')
 *      dddwId: f_dddwctl dddw ID (e.g. 'dddw', 'tr_co_cd', 'sec_cd')
 *      corpGr: 회사코드 (생략 시 resolveCorpGr(pane) 자동 적용)
 *      seq: f_dddwctl seq 번호 (기본: 1)
 *      addWhere: f_dddwctl 추가 조건식
 *      defaultOptions: API 실패 시 대체 기본 옵션 목록
 *      defaultVal: 초기 선택값 (생략 시 첫 번째 항목 또는 기존 값)
 *      codeTitle: 2칸 헤더 코드명 (기본: '코드')
 *      nameTitle: 2칸 헤더 명칭 (기본: '코드명')
 *      onSelect: 선택 시 콜백 function(code, name)
 * @returns {Promise<Array>}
 */
function initFilterDddw(pane, config) {
    if (!pane && window.currentPane) pane = window.currentPane;
    config = config || {};
    const selectId = config.selectId || 'filterDddw';
    const root = (pane && typeof pane.querySelector === 'function') ? pane : document;
    const selectEl = root.querySelector('#' + selectId) || root.querySelector('select[name="dddw"]');
    if (!selectEl) return Promise.resolve([]);

    const corpGr = config.corpGr || resolveCorpGr(pane);
    const dddwId = config.dddwId;
    const seq = config.seq || 1;
    const addWhere = config.addWhere || '';
    const addData = config.addData || '';
    const defaultOptions = config.defaultOptions || [];

    if (dddwId && typeof window.f_dddwctl === 'function') {
        const fullConfig = Object.assign({
            codeTitle: config.codeTitle || "코드",
            nameTitle: config.nameTitle || "코드명",
            defaultVal: config.defaultVal || selectEl.value,
            onSelect: config.onSelect
        }, config);

        return window.f_dddwctl(selectEl, dddwId, corpGr, addData, seq, addWhere, fullConfig).catch(function (e) {
            console.warn('[common.initFilterDddw] f_dddwctl load error, using default options:', e);
            if (defaultOptions && defaultOptions.length > 0 && window.f_dddwctl.get2ColItemFormatter) {
                window.f_dddwctl.get2ColItemFormatter(selectEl, defaultOptions, fullConfig);
            }
            return defaultOptions;
        });
    } else {
        if (defaultOptions && defaultOptions.length > 0 && window.f_dddwctl && window.f_dddwctl.get2ColItemFormatter) {
            window.f_dddwctl.get2ColItemFormatter(selectEl, defaultOptions, config);
        }
        return Promise.resolve(defaultOptions);
    }
}
window.initFilterDddw = initFilterDddw;

// Session security verification and token monitor on DOMContentLoaded
document.addEventListener("DOMContentLoaded", function() {
    if (!window.location.pathname.includes('/login') && !window.location.pathname.includes('/w_login_aams')) {
        if (!verifyCorpGrCookie()) return;
        startTokenMonitor();
    }
});

/**
 * Common Date Formatter (YYYYMMDD -> YYYY-MM-DD or ISO datetime)
 */
function formatDate(val, isDateTime = false) {
    if (!val || val === '-') return '-';
    let s = String(val).trim();
    if (!s) return '-';

    // 8-digit YYYYMMDD
    if (s.length === 8 && /^\d{8}$/.test(s)) {
        return `${s.substring(0, 4)}-${s.substring(4, 6)}-${s.substring(6, 8)}`;
    }

    // ISO / Timestamp / Standard formats
    if (s.includes('-') || s.includes('/')) {
        const parts = s.split(/[ T]/);
        const datePart = parts[0].replace(/\//g, '-');
        const timePart = parts[1] ? parts[1].substring(0, 5) : '';
        if (isDateTime && timePart) {
            return `${datePart} ${timePart}`;
        }
        return datePart;
    }

    return s;
}
window.formatDate = formatDate;
window.formatDateVal = formatDate;
window.formatDateHyphen = formatDate;
window.formatDateTimeVal = function(val) { return formatDate(val, true); };

/**
 * Common Currency / Money Formatter
 */
function formatMoney(val) {
    if (val == null || val === "" || isNaN(val)) return "";
    return Number(val).toLocaleString("ko-KR");
}
window.formatMoney = formatMoney;
window.numFmt = function(val) { return formatMoney(val) || "0"; };

/**
 * Common Business Registration Number Formatter (10-digit: 000-00-00000)
 */
function formatBizNo(val) {
    if (!val) return "";
    var clean = String(val).replace(/\D/g, "");
    if (clean.length === 10) {
        return clean.substring(0, 3) + "-" + clean.substring(3, 5) + "-" + clean.substring(5, 10);
    }
    return val;
}
window.formatBizNo = formatBizNo;
window.formatIdno = formatBizNo;

/**
 * Common Date Add Months (PowerBuilder f_add_months compatibility)
 * @param {string} ymdStr - YYYYMMDD, YYYY-MM-DD, or YYYY.MM.DD
 * @param {number} months - Months to add/subtract
 * @param {string} [separator='.'] - Output separator ('.' or '-')
 * @returns {string}
 */
function addMonthsToYmd(ymdStr, months, separator = '.') {
    if (!ymdStr) return "";
    var clean = String(ymdStr).replace(/\D/g, "");
    if (clean.length < 8) return ymdStr;
    var year = parseInt(clean.substring(0, 4), 10);
    var month = parseInt(clean.substring(4, 6), 10) - 1;
    var day = parseInt(clean.substring(6, 8), 10);

    var dt = new Date(year, month, day);
    dt.setMonth(dt.getMonth() + Number(months || 0));

    var y = dt.getFullYear();
    var m = String(dt.getMonth() + 1).padStart(2, '0');
    var d = String(dt.getDate()).padStart(2, '0');
    return separator ? `${y}${separator}${m}${separator}${d}` : `${y}${m}${d}`;
}
window.addMonthsToYmd = addMonthsToYmd;
window.f_add_months = addMonthsToYmd;

/**
 * Common Date Dot Formatter (YYYYMMDD / YYYY-MM-DD -> YYYY.MM.DD)
 */
function formatDateDot(val) {
    if (!val || val === '-') return '-';
    let s = String(val).trim();
    if (!s) return '-';
    const clean = s.replace(/[^0-9]/g, '');
    if (clean.length === 8) {
        return `${clean.substring(0, 4)}.${clean.substring(4, 6)}.${clean.substring(6, 8)}`;
    }
    return formatDate(val).replace(/-/g, '.');
}
window.formatDateDot = formatDateDot;

/**
 * ============================================================================
 * AAMS Common Date Validator & Tabulator Date Editor Engine
 * ============================================================================
 * 날짜 수기 입력 시 형식 및 실제 달력 일자(윤년, 월별 말일) 유효성을 정밀 검증하고,
 * 유효하지 않은 날짜 입력을 원천 차단하며 표준 포맷으로 정규화합니다.
 */

/**
 * Common Date Validator & Normalizer
 * @param {string|number|Date} val - 입력 날짜값 (예: "2026-10-12", "20261012", "2026.10.12")
 * @param {string} [separator='-'] - 반환 포맷 구분자 ('-' 또는 '.')
 * @returns {string|null} 유효하면 'YYYY-MM-DD' (또는 지정 구분자), 빈 값이면 '', 유효하지 않으면 null
 */
function parseValidDate(val, separator = '-') {
    if (val === null || val === undefined) return '';
    let s = String(val).trim();
    if (!s || s === '-') return '';

    let year = 0, month = 0, day = 0;

    // 1) 구분자가 포함된 경우 (예: 2026-10-12, 2026.10.12, 2026/10/12, 2026-1-5)
    if (s.includes('-') || s.includes('.') || s.includes('/')) {
        let parts = s.split(/[-./]/);
        if (parts.length === 3) {
            year = parseInt(parts[0], 10);
            month = parseInt(parts[1], 10);
            day = parseInt(parts[2], 10);
        } else {
            return null;
        }
    } else {
        // 2) 숫자만 있는 경우 (예: 20261012)
        let clean = s.replace(/[^0-9]/g, '');
        if (clean.length === 8) {
            year = parseInt(clean.substring(0, 4), 10);
            month = parseInt(clean.substring(4, 6), 10);
            day = parseInt(clean.substring(6, 8), 10);
        } else {
            return null;
        }
    }

    if (isNaN(year) || isNaN(month) || isNaN(day)) return null;

    // 3) 연도 범위 체크 (1900 ~ 2100)
    if (year < 1900 || year > 2100) return null;

    // 4) 월 범위 체크 (1 ~ 12)
    if (month < 1 || month > 12) return null;

    // 5) 일자 범위 체크 (윤년 및 각 월별 실제 일수)
    let maxDays = new Date(year, month, 0).getDate();
    if (day < 1 || day > maxDays) return null;

    let yStr = String(year);
    let mStr = String(month).padStart(2, '0');
    let dStr = String(day).padStart(2, '0');

    return separator ? `${yStr}${separator}${mStr}${separator}${dStr}` : `${yStr}${mStr}${dStr}`;
}
window.parseValidDate = parseValidDate;

/**
 * Common Date Validity Checker
 * @param {string|number|Date} val
 * @returns {boolean} 유효한 날짜이면 true, 아니면 false
 */
function isValidDate(val) {
    if (!val || val === '-') return false;
    let parsed = parseValidDate(val);
    return parsed !== null && parsed !== '';
}
window.isValidDate = isValidDate;

/**
 * Tabulator Common Date Cell Editor (aamsDateEditor)
 * 그리드 셀에 수기로 날짜 입력 시 실시간 유효성 검증을 수행하고,
 * 유효하지 않은 날짜(예: 2026-99-99) 입력 시 경고 알림과 함께 원래 값으로 복원합니다.
 * 유효한 날짜 입력 시 표준 'YYYY-MM-DD'로 자동 정규화합니다.
 */
function aamsDateEditor(cell, onRendered, success, cancel, editorParams) {
    if (typeof aamsCellEdit === 'function') {
        try { aamsCellEdit(null, cell); } catch(e) {}
    }

    const input = document.createElement("input");
    input.type = "text";
    input.className = "tabulator-date-editor";
    input.style.width = "100%";
    input.style.height = "100%";
    input.style.textAlign = "center";
    input.style.padding = "2px 4px";
    input.style.boxSizing = "border-box";
    input.maxLength = 10;
    input.placeholder = (editorParams && editorParams.placeholder) || "YYYY-MM-DD";

    const curVal = cell.getValue();
    const formattedCur = parseValidDate(curVal) || (curVal ? String(curVal) : "");
    input.value = formattedCur;

    onRendered(function() {
        input.focus();
        input.select();
    });

    let isCommitted = false;
    function commitValue() {
        if (isCommitted) return;
        isCommitted = true;

        const val = input.value.trim();
        if (!val || val === "-") {
            if (editorParams && editorParams.required) {
                if (typeof showToast === "function") showToast("날짜를 입력해주세요.", "warning");
                else alert("날짜를 입력해주세요.");
                cancel();
                return;
            }
            success("");
            return;
        }

        const sep = (editorParams && editorParams.separator) || "-";
        const validDate = parseValidDate(val, sep);
        if (!validDate) {
            const msg = (editorParams && editorParams.invalidMessage) || "올바른 날짜(YYYY-MM-DD)를 입력해주세요.";
            if (typeof showToast === "function") showToast(msg, "warning");
            else alert(msg);
            cancel();
            return;
        }

        success(validDate);
    }

    input.addEventListener("keydown", function(e) {
        if (e.key === "Enter") {
            commitValue();
        } else if (e.key === "Escape") {
            isCommitted = true;
            cancel();
        }
    });

    input.addEventListener("blur", function() {
        commitValue();
    });

    return input;
}
window.aamsDateEditor = aamsDateEditor;

/**
 * Tabulator Cell Edit Date Validator Helper (aamsValidateDateCell)
 * cellEdited 이벤트 핸들러에서 셀 값을 검증할 때 사용
 * @param {CellComponent} cell - Tabulator 셀 객체
 * @param {Function} [onValid] - 유효할 경우 실행할 콜백 (cell, validDate)
 * @returns {boolean} 유효 여부
 */
function aamsValidateDateCell(cell, onValid) {
    if (!cell) return false;
    const val = cell.getValue();
    if (!val || val === "-") {
        if (typeof onValid === 'function') onValid(cell, "");
        return true;
    }
    const valid = parseValidDate(val);
    if (!valid) {
        if (typeof showToast === "function") {
            showToast("올바른 날짜(YYYY-MM-DD)를 입력해주세요.", "warning");
        } else {
            alert("올바른 날짜(YYYY-MM-DD)를 입력해주세요.");
        }
        const oldVal = cell.getOldValue() || "";
        cell.setValue(oldVal, true);
        return false;
    }
    if (val !== valid) {
        cell.setValue(valid, true);
    }
    if (typeof onValid === 'function') {
        onValid(cell, valid);
    }
    return true;
}
window.aamsValidateDateCell = aamsValidateDateCell;

/**
 * Grid-wide Date Columns Validator (저장 전 일괄 날짜 유효성 검증기)
 * @param {Tabulator} grid - 대상 그리드 인스턴스
 * @param {string[]} dateFields - 검증할 날짜 컬럼 field 명 목록 (예: ['collStart', 'collEnd'])
 * @returns {boolean} 모든 행의 날짜가 유효하면 true, 아니면 false
 */
function aamsValidateGridDates(grid, dateFields) {
    if (!grid || !Array.isArray(dateFields) || dateFields.length === 0) return true;
    const rows = grid.getRows();
    for (let i = 0; i < rows.length; i++) {
        const d = rows[i].getData();
        if (d.isSummaryRow) continue;
        for (let j = 0; j < dateFields.length; j++) {
            const field = dateFields[j];
            const val = d[field];
            if (val && val !== "-" && !isValidDate(val)) {
                if (typeof rows[i].select === 'function') rows[i].select();
                const col = grid.getColumn(field);
                const colTitle = col ? col.getDefinition().title.replace(/<[^>]*>/g, '').trim() : field;
                const msg = `${i + 1}번째 행의 ${colTitle}에 올바르지 않은 날짜(${val})가 입력되어 있습니다.`;
                if (typeof showToast === "function") showToast(msg, "warning");
                else alert(msg);
                return false;
            }
        }
    }
    return true;
}
window.aamsValidateGridDates = aamsValidateGridDates;

/**
 * AAMS Tabulator Standard Cell Formatters (그리드 표준 포매터)
 */
function aamsNumberFormatter(cell, formatterParams) {
    const val = cell.getValue();
    if (val === null || val === undefined || val === '') return '';
    const num = Number(val);
    if (isNaN(num)) return val;
    const decimals = (formatterParams && typeof formatterParams.decimals === 'number') ? formatterParams.decimals : undefined;
    return formatNumber(num, decimals, '');
}
window.aamsNumberFormatter = aamsNumberFormatter;

function aamsIntFormatter(cell) {
    const val = cell.getValue();
    if (val === null || val === undefined || val === '') return '';
    const num = Number(val);
    if (isNaN(num)) return val;
    return Math.round(num).toLocaleString('ko-KR');
}
window.aamsIntFormatter = aamsIntFormatter;

function aamsChangeFormatter(cell) {
    const val = cell.getValue();
    if (val === null || val === undefined || val === '') return '';
    const num = Number(val);
    if (isNaN(num)) return val;
    if (num > 0) return `<span class="cell-price-up">▲ ${num.toLocaleString('ko-KR')}</span>`;
    if (num < 0) return `<span class="cell-price-down">▼ ${Math.abs(num).toLocaleString('ko-KR')}</span>`;
    return `<span class="cell-text-muted">- ${num.toLocaleString('ko-KR')}</span>`;
}
window.aamsChangeFormatter = aamsChangeFormatter;

function aamsDateFormatter(cell, formatterParams) {
    const val = cell.getValue();
    if (!val) return '';
    const isDot = formatterParams && (formatterParams.dot || formatterParams.format === 'YYYY.MM.DD');
    return isDot ? formatDateDot(val) : formatDate(val);
}
window.aamsDateFormatter = aamsDateFormatter;

/**
 * Common Number Formatter (1234567.89 -> 1,234,567.89)
 */
function formatNumber(val, decimals, fallback = '-') {
    if (val === null || val === undefined || val === '') return fallback;
    const num = Number(val);
    if (isNaN(num)) return fallback;
    if (typeof decimals === 'number') {
        return num.toLocaleString('ko-KR', { minimumFractionDigits: decimals, maximumFractionDigits: decimals });
    }
    return num.toLocaleString('ko-KR');
}
window.formatNumber = formatNumber;

/**
 * Common Percent Formatter (0.1234 -> 12.34%)
 */
function formatPercent(val, decimals = 2, fallback = '-') {
    if (val === null || val === undefined || val === '') return fallback;
    const num = Number(val);
    if (isNaN(num)) return fallback;
    return num.toLocaleString('ko-KR', { minimumFractionDigits: decimals, maximumFractionDigits: decimals }) + '%';
}
window.formatPercent = formatPercent;

/**
 * Global Toast Notification Engine (AAMS Standard)
 * @param {string} message - Display message
 * @param {string} [type='info'] - 'info' | 'success' | 'warning' | 'error'
 * @param {number} [duration=3000] - Duration in milliseconds
 */
const AAMS_ERROR_TOAST_KEY = 'aams_toast_error_logs';
const AAMS_ERROR_TOAST_UNREAD_KEY = 'aams_toast_error_unread';
const AAMS_ERROR_TOAST_LIMIT = 100;

(function initAamsActionTracker() {
    if (window._aamsActionTrackerInitialized) return;
    window._aamsActionTrackerInitialized = true;

    document.addEventListener('click', function (e) {
        const btn = e.target && e.target.closest ? e.target.closest('button, .t-btn') : null;
        if (!btn) return;
        if (btn.id === 'aamsErrorBellBtn' || btn.closest('#aamsErrorBellDropdown')) return;
        const textEl = btn.querySelector('.btn-text');
        const label = (textEl ? textEl.textContent : btn.textContent || btn.getAttribute('title') || btn.getAttribute('aria-label') || '').trim();
        if (label) {
            window._aamsLastAction = { name: label.slice(0, 40), at: Date.now() };
        }
    }, true);

    document.addEventListener('keydown', function (e) {
        if (e.key === 'Enter' && e.target && e.target.closest && e.target.closest('.filter-bar')) {
            window._aamsLastAction = { name: '조회', at: Date.now() };
        }
    }, true);

    document.addEventListener('click', function (e) {
        const dropdown = document.getElementById('aamsErrorBellDropdown');
        const btn = document.getElementById('aamsErrorBellBtn');
        if (!dropdown || dropdown.style.display === 'none') return;
        if (dropdown.contains(e.target) || (btn && btn.contains(e.target))) return;
        dropdown.style.display = 'none';
    });

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', updateErrorBellBadge);
    } else {
        setTimeout(updateErrorBellBadge, 0);
    }
})();

function getErrorToastLogs() {
    try {
        const raw = window.sessionStorage.getItem(AAMS_ERROR_TOAST_KEY);
        const parsed = raw ? JSON.parse(raw) : [];
        return Array.isArray(parsed) ? parsed : [];
    } catch (e) {
        return [];
    }
}

function saveErrorToastLogs(logs) {
    try {
        window.sessionStorage.setItem(AAMS_ERROR_TOAST_KEY, JSON.stringify(logs));
    } catch (e) {
        // sessionStorage quota/access errors are ignored
    }
}

function getUnreadErrorCount() {
    try {
        const raw = window.sessionStorage.getItem(AAMS_ERROR_TOAST_UNREAD_KEY);
        const n = parseInt(raw || '0', 10);
        return Number.isFinite(n) && n > 0 ? n : 0;
    } catch (e) {
        return 0;
    }
}

function setUnreadErrorCount(count) {
    try {
        window.sessionStorage.setItem(AAMS_ERROR_TOAST_UNREAD_KEY, String(Math.max(0, Number(count) || 0)));
    } catch (e) {
        // ignore
    }
}

function resolveCurrentPgmGo() {
    try {
        const activePane = document.querySelector('.tab-pane.active') || document.querySelector('.view-container');
        const tabKey = activePane ? (activePane.getAttribute('data-tab-key') || activePane.getAttribute('data-pgm-no') || '') : '';
        const tm = window.AamsTabManager || window.tabManager;
        let activeTab = null;

        if (tm && Array.isArray(tm.openTabs)) {
            if (tabKey) {
                activeTab = tm.openTabs.find(t => t.tabKey === tabKey || t.pgmNo === tabKey) || null;
            }
            if (!activeTab && tm.activeTabKey) {
                activeTab = tm.openTabs.find(t => t.tabKey === tm.activeTabKey) || null;
            }
        } else if (tm && typeof tm.getActiveTab === 'function') {
            activeTab = tm.getActiveTab();
        }

        if (activeTab) {
            if (typeof extractPgmGoFromTab === 'function') {
                const extracted = extractPgmGoFromTab(activeTab);
                if (extracted) return String(extracted).trim();
            }
            if (activeTab.pgmGo) return String(activeTab.pgmGo).trim();
            if (activeTab.url) {
                const um = String(activeTab.url).match(/[?&]pgmGo=(\d+)/i);
                if (um) return um[1];
            }
            if (activeTab.title) {
                const tmMatch = String(activeTab.title).match(/^\s*(\d{1,4})\b/);
                if (tmMatch) return tmMatch[1];
            }
            if (activeTab.tabKey && /^\d{1,4}$/.test(String(activeTab.tabKey).trim())) {
                return String(activeTab.tabKey).trim();
            }
        }

        const activeTabEl = document.querySelector('.tab-bar .tab-item.active, .mdi-tab.active');
        if (activeTabEl) {
            const titleMatch = String(activeTabEl.textContent || '').match(/^\s*(\d{1,4})\b/);
            if (titleMatch) return titleMatch[1];
        }

        if (activePane) {
            return activePane.getAttribute('data-pgm-go')
                || activePane.getAttribute('data-pgm-no')
                || activePane.getAttribute('data-pgm-id')
                || '공통';
        }
    } catch (e) {
        // ignore
    }
    return '공통';
}

function resolveCurrentActionName() {
    const last = window._aamsLastAction;
    if (last && last.name && (Date.now() - last.at) <= 15000) {
        return last.name;
    }
    return '시스템 알림';
}

function recordErrorToastLog(message, type) {
    if (type !== 'error' && type !== 'warning') return;
    const now = new Date();
    const pad = n => String(n).padStart(2, '0');
    const timeStr = now.getFullYear() + '-' + pad(now.getMonth() + 1) + '-' + pad(now.getDate())
        + ' ' + pad(now.getHours()) + ':' + pad(now.getMinutes()) + ':' + pad(now.getSeconds());

    const entry = {
        pgmGo: resolveCurrentPgmGo(),
        action: resolveCurrentActionName(),
        reason: String(message),
        type: type,
        time: timeStr
    };

    const logs = getErrorToastLogs();
    logs.unshift(entry);
    if (logs.length > AAMS_ERROR_TOAST_LIMIT) {
        logs.length = AAMS_ERROR_TOAST_LIMIT;
    }
    saveErrorToastLogs(logs);
    setUnreadErrorCount(getUnreadErrorCount() + 1);
    updateErrorBellBadge();
}

function updateErrorBellBadge() {
    const badge = document.getElementById('aamsErrorBellBadge');
    if (!badge) return;
    const count = getUnreadErrorCount();
    if (count > 0) {
        badge.textContent = count > 99 ? '99+' : String(count);
        badge.style.display = 'inline-block';
    } else {
        badge.style.display = 'none';
    }
}

function renderErrorToastHistory() {
    const listEl = document.getElementById('aamsErrorBellList');
    if (!listEl) return;
    const logs = getErrorToastLogs();
    if (logs.length === 0) {
        listEl.innerHTML = '<div class="aams-bell-empty">현재 세션에 기록된 오류/실패 알림이 없습니다.</div>';
        return;
    }
    const rowsHtml = logs.map(item => `
        <tr>
            <td class="aams-bell-pgm">${escapeHtml(item.pgmGo || '-')}</td>
            <td class="aams-bell-action">${escapeHtml(item.action || '-')}</td>
            <td class="aams-bell-reason">
                <div>${escapeHtml(item.reason || '')}</div>
                <div class="aams-bell-time">${escapeHtml(item.time || '')}</div>
            </td>
        </tr>
    `).join('');

    listEl.innerHTML = `
        <table class="aams-bell-table">
            <thead>
                <tr>
                    <th style="width: 68px;">화면 번호</th>
                    <th style="width: 96px;">작동한 기능</th>
                    <th>실패 원인</th>
                </tr>
            </thead>
            <tbody>${rowsHtml}</tbody>
        </table>
    `;
}

function toggleErrorToastHistory(event) {
    if (event) event.stopPropagation();
    const dropdown = document.getElementById('aamsErrorBellDropdown');
    const btn = document.getElementById('aamsErrorBellBtn');
    if (!dropdown) return;
    const isOpen = dropdown.style.display !== 'none';
    if (isOpen) {
        dropdown.style.display = 'none';
    } else {
        if (dropdown.parentNode !== document.body) {
            document.body.appendChild(dropdown);
        }
        if (btn && typeof btn.getBoundingClientRect === 'function') {
            const rect = btn.getBoundingClientRect();
            dropdown.style.top = Math.round(rect.bottom + 6) + 'px';
            dropdown.style.right = '12px';
        }
        renderErrorToastHistory();
        dropdown.style.display = 'flex';
        setUnreadErrorCount(0);
        updateErrorBellBadge();
    }
}
window.toggleErrorToastHistory = toggleErrorToastHistory;

function clearErrorToastHistory() {
    saveErrorToastLogs([]);
    setUnreadErrorCount(0);
    updateErrorBellBadge();
    renderErrorToastHistory();
}
window.clearErrorToastHistory = clearErrorToastHistory;

function showToast(message, type = 'info', duration = 5000) {
    if (!message) return;
    recordErrorToastLog(message, type);

    let container = document.getElementById('aamsToastContainer');
    if (!container) {
        container = document.createElement('div');
        container.id = 'aamsToastContainer';
        document.body.appendChild(container);
    }

    const toast = document.createElement('div');
    toast.className = `aams-toast ${type}`;

    let iconHtml = '<i class="fa-solid fa-circle-info aams-toast-icon"></i>';
    if (type === 'success') {
        iconHtml = '<i class="fa-solid fa-circle-check aams-toast-icon"></i>';
    } else if (type === 'warning') {
        iconHtml = '<i class="fa-solid fa-triangle-exclamation aams-toast-icon"></i>';
    } else if (type === 'error') {
        iconHtml = '<i class="fa-solid fa-circle-xmark aams-toast-icon"></i>';
    }

    toast.innerHTML = `
        ${iconHtml}
        <span class="aams-toast-message">${escapeHtml(message)}</span>
        <button type="button" class="aams-toast-close" title="닫기">&times;</button>
    `;

    container.appendChild(toast);

    // Force layout reflow before adding .show for smooth CSS transition
    void toast.offsetWidth;
    toast.classList.add('show');

    let timer = null;
    function dismiss() {
        if (timer) clearTimeout(timer);
        toast.classList.remove('show');
        setTimeout(() => {
            if (toast.parentNode) {
                toast.parentNode.removeChild(toast);
            }
        }, 300);
    }

    const closeBtn = toast.querySelector('.aams-toast-close');
    if (closeBtn) {
        closeBtn.addEventListener('click', dismiss);
    }

    const resolvedDuration = (typeof duration === 'number' && Number.isFinite(duration)) ? duration : 5000;
    if (resolvedDuration > 0) {
        timer = setTimeout(dismiss, resolvedDuration);
    }

    return toast;
}
window.showToast = showToast;

/**
 * Global Alert Helper
 */
function showAlert(message, callback) {
    showToast(message, 'warning', 5000);
    if (typeof callback === 'function') {
        setTimeout(callback, 200);
    }
}
window.showAlert = showAlert;

/**
 * Common selectable error dialog.
 * The dialog copies its complete message when the user presses Ctrl+C (or Cmd+C).
 * @param {string} message Error message to display and copy
 * @param {{title?: string}} [options] Dialog display options
 * @returns {Promise<void>} Resolves when the dialog is closed
 */
function showErrorDialog(message, options) {
    const errorText = String(message || '알 수 없는 오류가 발생했습니다.');
    const dialog = getErrorDialogElements();
    const title = options && options.title ? String(options.title) : '오류';

    if (!dialog) {
        window.alert(errorText);
        return Promise.resolve();
    }

    if (typeof dialog.closeActive === 'function') {
        dialog.closeActive();
    }

    dialog.title.textContent = title;
    dialog.message.textContent = errorText;
    dialog.root.hidden = false;

    return new Promise(function(resolve) {
        const previouslyFocused = document.activeElement;

        function closeDialog() {
            dialog.root.hidden = true;
            dialog.close.removeEventListener('click', closeDialog);
            document.removeEventListener('copy', copyAllErrorText, true);
            document.removeEventListener('keydown', handleDialogKeydown, true);
            dialog.closeActive = null;

            if (previouslyFocused && typeof previouslyFocused.focus === 'function') {
                previouslyFocused.focus();
            }
            resolve();
        }

        function copyAllErrorText(event) {
            if (!event.clipboardData) return;
            event.preventDefault();
            event.clipboardData.setData('text/plain', errorText);
        }

        function handleDialogKeydown(event) {
            if (event.key === 'Escape') {
                event.preventDefault();
                closeDialog();
            }
        }

        dialog.closeActive = closeDialog;
        dialog.close.addEventListener('click', closeDialog);
        document.addEventListener('copy', copyAllErrorText, true);
        document.addEventListener('keydown', handleDialogKeydown, true);
        dialog.message.focus();
    });
}
window.showErrorDialog = showErrorDialog;

function getErrorDialogElements() {
    let root = document.getElementById('aamsErrorDialog');
    if (root) {
        return {
            root: root,
            title: root.querySelector('.aams-error-dialog-title'),
            message: root.querySelector('.aams-error-dialog-message'),
            close: root.querySelector('.aams-error-dialog-close'),
            get closeActive() { return root._aamsCloseActive || null; },
            set closeActive(callback) { root._aamsCloseActive = callback; }
        };
    }

    if (!document.body) return null;

    root = document.createElement('div');
    root.id = 'aamsErrorDialog';
    root.className = 'aams-error-dialog';
    root.hidden = true;
    root.setAttribute('role', 'alertdialog');
    root.setAttribute('aria-modal', 'true');
    root.setAttribute('aria-labelledby', 'aamsErrorDialogTitle');
    root.setAttribute('aria-describedby', 'aamsErrorDialogHint');

    const windowEl = document.createElement('div');
    windowEl.className = 'aams-error-dialog-window';
    const header = document.createElement('div');
    header.className = 'aams-error-dialog-header';
    const title = document.createElement('span');
    title.id = 'aamsErrorDialogTitle';
    title.className = 'aams-error-dialog-title';
    header.appendChild(title);

    const body = document.createElement('div');
    body.className = 'aams-error-dialog-body';
    const hint = document.createElement('p');
    hint.id = 'aamsErrorDialogHint';
    hint.className = 'aams-error-dialog-hint';
    hint.textContent = '오류 내용을 마우스로 선택할 수 있으며, Ctrl+C를 누르면 전체 오류 내용이 복사됩니다.';
    const message = document.createElement('pre');
    message.className = 'aams-error-dialog-message';
    message.tabIndex = 0;
    body.appendChild(hint);
    body.appendChild(message);

    const footer = document.createElement('div');
    footer.className = 'aams-error-dialog-footer';
    const close = document.createElement('button');
    close.type = 'button';
    close.className = 'aams-error-dialog-close';
    close.textContent = '확인';
    footer.appendChild(close);

    windowEl.appendChild(header);
    windowEl.appendChild(body);
    windowEl.appendChild(footer);
    root.appendChild(windowEl);
    document.body.appendChild(root);

    return {
        root: root,
        title: title,
        message: message,
        close: close,
        get closeActive() { return root._aamsCloseActive || null; },
        set closeActive(callback) { root._aamsCloseActive = callback; }
    };
}

/**
 * Common Modal Backdrop & ESC Dismissal Setup Helper
 */
function setupModalBackdrop(modalEl, closeCallback) {
    if (!modalEl) return;
    modalEl.addEventListener('click', function(e) {
        if (e.target === modalEl) {
            if (typeof closeCallback === 'function') closeCallback();
        }
    });

    document.addEventListener('keydown', function(e) {
        if (e.key === 'Escape' && modalEl.style.display !== 'none' && modalEl.classList.contains('show')) {
            if (typeof closeCallback === 'function') closeCallback();
        }
    });
}
window.setupModalBackdrop = setupModalBackdrop;

/**
 * Logout Handler
 */
let isLogoutInProgress = false;

function handleLogout(redirectUrl) {
    if (isLogoutInProgress) return;
    isLogoutInProgress = true;
    showSessionVerificationOverlay();

    if (headerTimerInterval) {
        clearInterval(headerTimerInterval);
        headerTimerInterval = null;
    }
    if (tokenCountdownInterval) {
        clearInterval(tokenCountdownInterval);
        tokenCountdownInterval = null;
    }

    const targetUrl = redirectUrl || '/login';
    const finalizeLogout = () => {
        try {
            localStorage.clear();
            sessionStorage.clear();
        } finally {
            // 로그아웃 API 응답 지연/네트워크 오류와 관계없이 로그인 화면으로 이동한다.
            window.location.replace(targetUrl);
        }
    };

    fetch('/api/auth/logout', {
        method: 'POST',
        credentials: 'same-origin',
        keepalive: true
    })
        .catch(err => {
            console.warn('Logout request failed; continuing with local logout:', err);
        })
        .finally(finalizeLogout);
}

/**
 * Company Switch Modal Module
 */
let allCompanies = [];

function openCompanyModal() {
    console.log('[DEBUG] openCompanyModal() called');
    const modal = document.getElementById('companyModal');
    if (!modal) {
        console.warn('[DEBUG] #companyModal element not found in DOM! Check if company_modal fragment is included.');
        return;
    }
    modal.style.display = 'flex';
    console.log('[DEBUG] #companyModal displayed. Cached allCompanies count:', allCompanies.length);

    if (allCompanies.length === 0) {
        console.log('[DEBUG] allCompanies is empty. Triggering fetchCompanies()...');
        fetchCompanies();
    } else {
        console.log('[DEBUG] Using cached allCompanies. Calling renderCompanies()...');
        renderCompanies(allCompanies);
    }
}

function closeCompanyModal() {
    console.log('[DEBUG] closeCompanyModal() called');
    const modal = document.getElementById('companyModal');
    if (modal) modal.style.display = 'none';
}

function fetchCompanies() {
    console.log('[DEBUG] fetchCompanies() started - Requesting /api/home/companies');
    safeFetchJson('/api/home/companies')
        .then(data => {
            console.log('[DEBUG] /api/home/companies API response received:', data);
            if (!data) {
                console.warn('[DEBUG] /api/home/companies returned null or undefined!');
                return;
            }
            allCompanies = data || [];
            console.log('[DEBUG] allCompanies updated. Total count:', allCompanies.length);
            renderCompanies(allCompanies);
        })
        .catch(err => {
            console.error('[DEBUG] fetchCompanies() error during API call:', err);
        });
}

function renderCompanies(list) {
    console.log('[DEBUG] renderCompanies() called. List count:', list ? list.length : 0, list);
    const grid = document.getElementById('companyGrid');
    if (!grid) {
        console.warn('[DEBUG] #companyGrid element not found in DOM! Check company_modal.html structure.');
        return;
    }
    if (!list || list.length === 0) {
        console.warn('[DEBUG] Company list is empty. Displaying no data message.');
        grid.innerHTML = '<div style="grid-column: span 2; text-align: center; color: #94a3b8; padding: 20px;">등록된 회사가 없습니다.</div>';
        return;
    }

    const activeCorpGr = window.currentCorpGr || '';
    console.log('[DEBUG] Current active corpGr:', activeCorpGr);

    grid.innerHTML = list.map(c => {
        const isActive = c.corpGr === activeCorpGr ? 'active' : '';
        const logoUrl = `/img/right_logo/fw_top_logo_right_${c.corpGr}.jpg`;
        const companyName = c.companyName || c.corpGr;
        const safeCompanyName = (companyName || '').replace(/'/g, "\\'");

        return `
            <div class="company-card ${isActive}" onclick="selectCompany('${c.corpGr}', '${safeCompanyName}')">
                <img src="${logoUrl}" alt="${companyName}" 
                     onerror="this.style.display='none'; this.nextElementSibling.style.display='flex';">
                <div class="company-card-fallback" style="display: none;">
                    <span class="company-card-name">${companyName}</span>
                    <span class="company-card-code">(${c.corpGr})</span>
                </div>
            </div>
        `;
    }).join('');
    console.log('[DEBUG] renderCompanies() successfully rendered cards.');
}

function filterCompanies() {
    const searchInput = document.getElementById('companySearchInput');
    if (!searchInput) return;
    const query = searchInput.value.trim().toLowerCase();
    if (!query) {
        renderCompanies(allCompanies);
        return;
    }
    const filtered = allCompanies.filter(c => 
        (c.companyName && c.companyName.toLowerCase().includes(query)) ||
        (c.corpGr && c.corpGr.toLowerCase().includes(query))
    );
    renderCompanies(filtered);
}

function selectCompany(corpGr, companyName) {
    const activeCorpGr = window.currentCorpGr || '';
    if (corpGr === activeCorpGr) {
        closeCompanyModal();
        return;
    }

    if (!companyName && window.allCompanies) {
        const found = window.allCompanies.find(c => c.corpGr === corpGr);
        if (found) companyName = found.companyName;
    }

    // Company switching is an authenticated state-changing request. Add the CSRF
    // token explicitly so this request remains valid even before/without a shared
    // fetch interceptor update being loaded from the browser cache.
    const switchHeaders = { 'Content-Type': 'application/json' };
    const csrfToken = (typeof getCookie === 'function') ? getCookie('XSRF-TOKEN') : '';
    if (csrfToken) {
        switchHeaders['X-XSRF-TOKEN'] = csrfToken;
    }

    fetch('/api/auth/switch-company', {
        method: 'POST',
        headers: switchHeaders,
        credentials: 'same-origin',
        body: JSON.stringify({ corpGr: corpGr, corpNm: companyName, companyName: companyName })
    })
    .then(res => res.json())
    .then(data => {
        if (data.success) {
            const finalCorpNm = (data.corpNm || data.companyName || companyName || '').trim();

            // 1. 세션 스토리지에 변경된 회사의 회사코드, 회사명 및 최신 영업일자/전영업일자 즉시 반영
            try {
                if (data.corpGr) sessionStorage.setItem('corpGr', data.corpGr);
                if (finalCorpNm) {
                    sessionStorage.setItem('corpNm', finalCorpNm);
                    sessionStorage.setItem('companyName', finalCorpNm);
                    localStorage.setItem('corpNm', finalCorpNm);
                    localStorage.setItem('companyName', finalCorpNm);
                    document.cookie = "corpNm=" + encodeURIComponent(finalCorpNm) + "; path=/; max-age=2592000";
                    document.cookie = "companyName=" + encodeURIComponent(finalCorpNm) + "; path=/; max-age=2592000";
                }
                if (data.workDate) {
                    sessionStorage.setItem('workDate', data.workDate);
                    sessionStorage.setItem('workYmd', data.workDate);
                }
                if (data.junyongDate) {
                    sessionStorage.setItem('junyongDate', data.junyongDate);
                    sessionStorage.setItem('junyongYmd', data.junyongDate);
                }
                // 2. localStorage의 stale 날짜 캐시 완전 제거 및 corpGr 갱신
                localStorage.removeItem('workDate');
                localStorage.removeItem('workYmd');
                localStorage.removeItem('junyongDate');
                localStorage.removeItem('junyongYmd');
                if (data.corpGr) localStorage.setItem('corpGr', data.corpGr);
            } catch(e) {
                console.warn('[selectCompany] storage sync warning:', e);
            }

            // 3. 전역 변수 및 WorkDateSyncManager 동기화
            if (data.corpGr) window.currentCorpGr = data.corpGr;
            if (finalCorpNm) window.currentCompanyName = finalCorpNm;
            if (data.workDate) window.currentWorkDate = data.workDate;
            if (data.junyongDate) window.currentJunyongDate = data.junyongDate;
            if (window.WorkDateSyncManager && typeof window.WorkDateSyncManager.saveWorkDateMap === 'function' && data.corpGr && data.workDate) {
                var map = {};
                map[data.corpGr] = data.workDate;
                window.WorkDateSyncManager.saveWorkDateMap(map);
            }

            // 4. 페이지 새로고침으로 변경된 회사 및 영업일자 즉시 반영
            // Keep a stale company query parameter from overriding the newly issued
            // company cookies and access token after the full-page refresh.
            const switchedCorpGr = String(data.corpGr || corpGr || '').trim();
            if (switchedCorpGr) {
                try {
                    const storedTabs = sessionStorage.getItem('AAMS_MDI_TABS_STATE');
                    if (storedTabs) {
                        const tabState = JSON.parse(storedTabs);
                        if (tabState && Array.isArray(tabState.openTabs)) {
                            tabState.openTabs.forEach(function(tab) {
                                if (!tab || !tab.url) return;

                                const tabUrl = new URL(tab.url, window.location.origin);
                                const hasCorpGrParam = ['corpGr', 'corp_gr', 'savedCorpGr', 'userCorpGr']
                                    .some(function(name) { return tabUrl.searchParams.has(name); });
                                if (!hasCorpGrParam) return;

                                ['corpGr', 'corp_gr', 'savedCorpGr', 'userCorpGr']
                                    .forEach(function(name) { tabUrl.searchParams.delete(name); });
                                tabUrl.searchParams.set('corpGr', switchedCorpGr);
                                tab.url = tabUrl.pathname + tabUrl.search + tabUrl.hash;
                            });
                            sessionStorage.setItem('AAMS_MDI_TABS_STATE', JSON.stringify(tabState));
                        }
                    }
                } catch (e) {
                    console.warn('[selectCompany] MDI tab corpGr sync warning:', e);
                }

                const refreshUrl = new URL(window.location.href);
                ['corpGr', 'corp_gr', 'savedCorpGr', 'userCorpGr']
                    .forEach(function(name) { refreshUrl.searchParams.delete(name); });
                refreshUrl.searchParams.set('corpGr', switchedCorpGr);
                window.location.replace(refreshUrl.toString());
                return;
            }

            // Fallback when the server does not return a company code.
            window.location.reload();
        } else {
            alert(data.message || '회사 변경에 실패했습니다.');
        }
    })
    .catch(err => {
        console.error('Error switching company:', err);
        alert('회사 변경 요청 중 오류가 발생했습니다.');
    });
}

/**
 * Access Token Expiration Monitor & Extension Module
 */
let tokenCountdownInterval = null;
let currentRemainingSeconds = 0;
let isExtendModalOpen = false;
let hasChecked5MinWarning = false;
let isResumeTokenCheckInProgress = false;
let sessionVerificationRequired = false;

function isLoginScreen() {
    const path = window.location.pathname;
    return path.includes('/login') || path.includes('/w_login_aams');
}

function showSessionVerificationOverlay() {
    if (isLoginScreen() || !document.body) return;

    let overlay = document.getElementById('aamsSessionVerificationOverlay');
    if (!overlay) {
        overlay = document.createElement('div');
        overlay.id = 'aamsSessionVerificationOverlay';
        overlay.setAttribute('role', 'status');
        overlay.setAttribute('aria-live', 'assertive');
        overlay.textContent = '세션을 확인하고 있습니다.';
        Object.assign(overlay.style, {
            position: 'fixed',
            inset: '0',
            zIndex: '2147483647',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            background: '#0f172a',
            color: '#ffffff',
            fontSize: '16px',
            fontWeight: '600'
        });
        document.body.appendChild(overlay);
    } else {
        overlay.style.display = 'flex';
    }
}

function hideSessionVerificationOverlay() {
    const overlay = document.getElementById('aamsSessionVerificationOverlay');
    if (overlay) overlay.style.display = 'none';
}

function requireSessionVerification() {
    if (isLoginScreen()) return;
    sessionVerificationRequired = true;
    showSessionVerificationOverlay();
}

function formatMMSS(sec) {
    if (sec <= 0) return '00:00';
    const m = Math.floor(sec / 60);
    const s = Math.floor(sec % 60);
    return String(m).padStart(2, '0') + ':' + String(s).padStart(2, '0');
}

let headerTimerInterval = null;

function updateHeaderTimerDisplay() {
    const timerElem = document.getElementById('headerSessionTimer');
    if (!timerElem) return;

    if (currentRemainingSeconds <= 0) {
        timerElem.innerText = '00:00';
        timerElem.classList.add('warning');
        return;
    }

    timerElem.innerText = formatMMSS(currentRemainingSeconds);
    if (currentRemainingSeconds <= 300) {
        timerElem.classList.add('warning');
    } else {
        timerElem.classList.remove('warning');
    }
}

function startTokenMonitor() {
    hasChecked5MinWarning = false;
    checkTokenStatus();

    // 1초마다 헤더 타이머 실시간 카운트다운 (15초 무한 폴링 제거, 브라우저 로컬 타이머 동작)
    if (headerTimerInterval) clearInterval(headerTimerInterval);
    headerTimerInterval = setInterval(() => {
        if (currentRemainingSeconds > 0) {
            currentRemainingSeconds--;
        }

        updateHeaderTimerDisplay();
        if (isExtendModalOpen) updateCountdownDisplay();

        // 만료 5분(300초) 이하 도달 시 서버의 실제 토큰 상태를 최종 검증한다.
        if (currentRemainingSeconds > 0 && currentRemainingSeconds <= 300 && !hasChecked5MinWarning) {
            hasChecked5MinWarning = true;
            checkTokenStatus();
        }

        // currentRemainingSeconds가 이미 0인 상태로 시작하거나, 마지막 tick에서 0이 된 경우 모두 처리한다.
        if (currentRemainingSeconds <= 0) {
            currentRemainingSeconds = 0;
            clearInterval(headerTimerInterval);
            headerTimerInterval = null;
            closeTokenExtendModal();
            handleLogout('/login?expired=true');
        }
    }, 1000);
}

function checkTokenStatus(options) {
    const config = options || {};
    return safeFetchJson('/api/auth/token-status')
        .then(data => {
            if (!data || !data.success || data.expired) {
                if (isExtendModalOpen) {
                    closeTokenExtendModal();
                }
                handleLogout('/login?expired=true');
                return false;
            }

            currentRemainingSeconds = data.remainingSeconds || 0;
            updateHeaderTimerDisplay();

            if (config.releaseView) {
                sessionVerificationRequired = false;
                hideSessionVerificationOverlay();
            }

            // Warning threshold: 5 minutes (300 seconds) before expiration
            if (currentRemainingSeconds <= 300 && currentRemainingSeconds > 0) {
                if (!isExtendModalOpen) {
                    openTokenExtendModal();
                }
            } else if (currentRemainingSeconds > 300) {
                if (isExtendModalOpen) {
                    closeTokenExtendModal();
                }
            }
            return true;
        });
}

function verifySessionAfterResume() {
    if (isLoginScreen() || isLogoutInProgress || isResumeTokenCheckInProgress) return;

    isResumeTokenCheckInProgress = true;
    requireSessionVerification();
    checkTokenStatus({ releaseView: true })
        .finally(() => {
            isResumeTokenCheckInProgress = false;
        });
}

// Timers can be suspended while the workstation is locked. Hide the previous
// screen before resuming and validate the server-side token on every return.
document.addEventListener('visibilitychange', function() {
    if (isLoginScreen()) return;
    if (document.hidden) {
        requireSessionVerification();
    } else if (sessionVerificationRequired) {
        verifySessionAfterResume();
    }
});

window.addEventListener('focus', function() {
    if (sessionVerificationRequired) verifySessionAfterResume();
});
window.addEventListener('pageshow', function(event) {
    if (event.persisted) {
        requireSessionVerification();
        verifySessionAfterResume();
    }
});

function openTokenExtendModal() {
    const modal = document.getElementById('tokenExtendModal');
    if (!modal) return;

    modal.style.display = 'flex';
    isExtendModalOpen = true;

    // Reset password input and error message
    const pwInput = document.getElementById('extendTokenPassword');
    if (pwInput) {
        pwInput.value = '';
        setTimeout(() => pwInput.focus(), 100);
    }
    const errBox = document.getElementById('extendTokenError');
    if (errBox) errBox.style.display = 'none';

    updateCountdownDisplay();
    updateHeaderTimerDisplay();
    // 남은 시간은 headerTimerInterval 하나만 감소시킨다. 모달에서 별도 타이머를 두면 시간이 이중 차감된다.
    if (tokenCountdownInterval) {
        clearInterval(tokenCountdownInterval);
        tokenCountdownInterval = null;
    }
}

function updateCountdownDisplay() {
    const elem = document.getElementById('tokenCountdown');
    if (elem) {
        elem.innerText = formatMMSS(currentRemainingSeconds);
    }
}

function closeTokenExtendModal() {
    const modal = document.getElementById('tokenExtendModal');
    if (modal) modal.style.display = 'none';
    isExtendModalOpen = false;

    const pwInput = document.getElementById('extendTokenPassword');
    if (pwInput) pwInput.value = '';
    const errBox = document.getElementById('extendTokenError');
    if (errBox) errBox.style.display = 'none';

    if (tokenCountdownInterval) {
        clearInterval(tokenCountdownInterval);
        tokenCountdownInterval = null;
    }
}

function showExtendTokenError(msg) {
    const errBox = document.getElementById('extendTokenError');
    const errText = document.getElementById('extendTokenErrorText');
    if (errBox && errText) {
        errText.textContent = msg;
        errBox.style.display = 'block';
    } else {
        alert(msg);
    }
    const pwInput = document.getElementById('extendTokenPassword');
    if (pwInput) {
        pwInput.focus();
        pwInput.select();
    }
}

function extendAccessToken() {
    const pwInput = document.getElementById('extendTokenPassword');
    const password = pwInput ? pwInput.value.trim() : '';

    if (!password) {
        showExtendTokenError('비밀번호를 입력해주세요.');
        return;
    }

    const btn = document.getElementById('btnExtendToken');
    if (btn) {
        btn.disabled = true;
        btn.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> 확인 중...';
    }

    fetch('/api/auth/extend-token', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        credentials: 'same-origin',
        body: JSON.stringify({ password: password })
    })
    .then(res => {
        if (res.status === 401) {
            forceSessionLogout();
            return null;
        }
        return res.json();
    })
    .then(data => {
        if (!data) return;
        if (btn) {
            btn.disabled = false;
            btn.innerHTML = '<i class="fa-solid fa-hourglass-half"></i> 1시간 연장하기';
        }
        if (data.status === 'EXPIRED' || data.expired) {
            forceSessionLogout();
        } else if (data && data.success) {
            closeTokenExtendModal();
            currentRemainingSeconds = data.remainingSeconds || 3600;
            startTokenMonitor();
            alert('로그인 시간이 1시간 연장되었습니다.');
        } else {
            showExtendTokenError(data.message || '비밀번호가 올바르지 않습니다.');
        }
    })
    .catch(err => {
        if (btn) {
            btn.disabled = false;
            btn.innerHTML = '<i class="fa-solid fa-hourglass-half"></i> 1시간 연장하기';
        }
        console.error('Token extension error:', err);
        showExtendTokenError('토큰 연장 요청 중 오류가 발생했습니다.');
    });
}

function forceSessionLogout() {
    closeTokenExtendModal();
    handleLogout('/login?expired=true');
}

// Window resize listener to automatically redraw Tabulator instances and update sidebar menu mode (Debounced)
var _globalResizeDebounceTimer = null;
window._aamsIsResizing = false;
window.addEventListener('resize', function() {
    window._aamsIsResizing = true;
    clearTimeout(_globalResizeDebounceTimer);
    _globalResizeDebounceTimer = setTimeout(function() {
        if (typeof checkHeaderCollision === 'function') {
            checkHeaderCollision();
        }

        if (typeof Tabulator !== 'undefined') {
            const isMobileViewport = !!(window.matchMedia && window.matchMedia('(max-width: 876px)').matches);
            Tabulator.findTable(".tabulator").forEach(table => {
                try {
                    if (table._aamsPreserveEditorFocusOnMobile || isMobileViewport) {
                        const el = table.element;
                        const activeEl = document.activeElement;
                        const isEditing = el && (
                            el.querySelector('.tabulator-editing') ||
                            (activeEl && el.contains(activeEl) && /^(INPUT|TEXTAREA|SELECT)$/i.test(activeEl.tagName))
                        );
                        if (isEditing) {
                            return;
                        }
                    }
                    table.redraw();
                } catch(e) {}
            });
        }
        window._aamsIsResizing = false;
    }, 120);
});

// AES-128-CBC Cookie Decryptor for ENC_ prefixed cookies
const CookieCrypto = (function() {
    const KEY_STR = "AamsCookieKey16!";
    const IV_STR  = "AamsCookieIv16!!";
    const S = [
        0x63,0x7c,0x77,0x7b,0xf2,0x6b,0x6f,0xc5,0x30,0x01,0x67,0x2b,0xfe,0xd7,0xab,0x76,
        0xca,0x82,0xc9,0x7d,0xfa,0x59,0x47,0xf0,0xad,0xd4,0xa2,0xaf,0x9c,0xa4,0x72,0xc0,
        0xb7,0xfd,0x93,0x26,0x36,0x3f,0xf7,0xcc,0x34,0xa5,0xe5,0xf1,0x71,0xd8,0x31,0x15,
        0x04,0xc7,0x23,0xc3,0x18,0x96,0x05,0x9a,0x07,0x12,0x80,0xe2,0xeb,0x27,0xb2,0x75,
        0x09,0x83,0x2c,0x1a,0x1b,0x6e,0x5a,0xa0,0x52,0x3b,0xd6,0xb3,0x29,0xe3,0x2f,0x84,
        0x53,0xd1,0x00,0xed,0x20,0xfc,0xb1,0x5b,0x6a,0xcb,0xbe,0x39,0x4a,0x4c,0x58,0xcf,
        0xd0,0xef,0xaa,0xfb,0x43,0x4d,0x33,0x85,0x45,0xf9,0x02,0x7f,0x50,0x3c,0x9f,0xa8,
        0x51,0xa3,0x40,0x8f,0x92,0x9d,0x38,0xf5,0xbc,0xb6,0xda,0x21,0x10,0xff,0xf3,0xd2,
        0xcd,0x0c,0x13,0xec,0x5f,0x97,0x44,0x17,0xc4,0xa7,0x7e,0x3d,0x64,0x5d,0x19,0x73,
        0x60,0x81,0x4f,0xdc,0x22,0x2a,0x90,0x88,0x46,0xee,0xb8,0x14,0xde,0x5e,0x0b,0xdb,
        0xe0,0x32,0x3a,0x0a,0x49,0x06,0x24,0x5c,0xc2,0xd3,0xac,0x62,0x91,0x95,0xe4,0x79,
        0xe7,0xc8,0x37,0x6d,0x8d,0xd5,0x4e,0xa9,0x6c,0x56,0xf4,0xea,0x65,0x7a,0xae,0x08,
        0xba,0x78,0x25,0x2e,0x1c,0xa6,0xb4,0xc6,0xe8,0xdd,0x74,0x1f,0x4b,0xbd,0x8b,0x8a,
        0x70,0x3e,0xb5,0x66,0x48,0x03,0xf6,0x0e,0x61,0x35,0x57,0xb9,0x86,0xc1,0x1d,0x9e,
        0xe1,0xf8,0x98,0x11,0x69,0xd9,0x8e,0x94,0x9b,0x1e,0x87,0xe9,0xce,0x55,0x28,0xdf,
        0x8c,0xa1,0x89,0x0d,0xbf,0xe6,0x42,0x68,0x41,0x99,0x2d,0x0f,0xb0,0x54,0xbb,0x16
    ];
    const Si = [];
    for (let i = 0; i < 256; i++) Si[S[i]] = i;
    const Rcon = [0x00,0x01,0x02,0x04,0x08,0x10,0x20,0x40,0x80,0x1b,0x36];

    function strToBytes(str) {
        const b = [];
        for (let i = 0; i < str.length; i++) b.push(str.charCodeAt(i) & 0xff);
        return b;
    }
    function keyExpansion(key) {
        const w = [];
        for (let i = 0; i < 4; i++) w[i] = (key[4*i] << 24) | (key[4*i+1] << 16) | (key[4*i+2] << 8) | key[4*i+3];
        for (let i = 4; i < 44; i++) {
            let temp = w[i - 1];
            if (i % 4 === 0) {
                temp = ((temp << 8) | (temp >>> 24)) & 0xffffffff;
                temp = (S[(temp >>> 24) & 0xff] << 24) | (S[(temp >>> 16) & 0xff] << 16) | (S[(temp >>> 8) & 0xff] << 8) | S[temp & 0xff];
                temp ^= (Rcon[i / 4] << 24);
            }
            w[i] = (w[i - 4] ^ temp) >>> 0;
        }
        return w;
    }
    function gmul(a, b) {
        let p = 0;
        for (let counter = 0; counter < 8; counter++) {
            if ((b & 1) !== 0) p ^= a;
            const hi = (a & 0x80) !== 0;
            a = (a << 1) & 0xff;
            if (hi) a ^= 0x1b;
            b >>= 1;
        }
        return p;
    }
    function invCipher(input, w) {
        let state = [...input];
        for (let c = 0; c < 4; c++) {
            const word = w[40 + c];
            state[c*4] ^= (word >>> 24) & 0xff; state[c*4+1] ^= (word >>> 16) & 0xff; state[c*4+2] ^= (word >>> 8) & 0xff; state[c*4+3] ^= word & 0xff;
        }
        for (let round = 9; round >= 1; round--) {
            const temp = [...state];
            state[1] = temp[13]; state[5] = temp[1]; state[9] = temp[5]; state[13] = temp[9];
            state[2] = temp[10]; state[6] = temp[14]; state[10] = temp[2]; state[14] = temp[6];
            state[3] = temp[7]; state[7] = temp[11]; state[11] = temp[15]; state[15] = temp[3];
            for (let i = 0; i < 16; i++) state[i] = Si[state[i]];
            for (let c = 0; c < 4; c++) {
                const word = w[round * 4 + c];
                state[c*4] ^= (word >>> 24) & 0xff; state[c*4+1] ^= (word >>> 16) & 0xff; state[c*4+2] ^= (word >>> 8) & 0xff; state[c*4+3] ^= word & 0xff;
            }
            for (let c = 0; c < 4; c++) {
                const a0 = state[c*4], a1 = state[c*4+1], a2 = state[c*4+2], a3 = state[c*4+3];
                state[c*4] = gmul(a0, 0x0e) ^ gmul(a1, 0x0b) ^ gmul(a2, 0x0d) ^ gmul(a3, 0x09);
                state[c*4+1] = gmul(a0, 0x09) ^ gmul(a1, 0x0e) ^ gmul(a2, 0x0b) ^ gmul(a3, 0x0d);
                state[c*4+2] = gmul(a0, 0x0d) ^ gmul(a1, 0x09) ^ gmul(a2, 0x0e) ^ gmul(a3, 0x0b);
                state[c*4+3] = gmul(a0, 0x0b) ^ gmul(a1, 0x0d) ^ gmul(a2, 0x09) ^ gmul(a3, 0x0e);
            }
        }
        const temp = [...state];
        state[1] = temp[13]; state[5] = temp[1]; state[9] = temp[5]; state[13] = temp[9];
        state[2] = temp[10]; state[6] = temp[14]; state[10] = temp[2]; state[14] = temp[6];
        state[3] = temp[7]; state[7] = temp[11]; state[11] = temp[15]; state[15] = temp[3];
        for (let i = 0; i < 16; i++) state[i] = Si[state[i]];
        for (let c = 0; c < 4; c++) {
            const word = w[c];
            state[c*4] ^= (word >>> 24) & 0xff; state[c*4+1] ^= (word >>> 16) & 0xff; state[c*4+2] ^= (word >>> 8) & 0xff; state[c*4+3] ^= word & 0xff;
        }
        return state;
    }
    const keyBytes = strToBytes(KEY_STR);
    const ivBytes = strToBytes(IV_STR);
    const expandedKey = keyExpansion(keyBytes);

    function base64UrlDecode(str) {
        let b64 = str.replace(/-/g, '+').replace(/_/g, '/');
        while (b64.length % 4) b64 += '=';
        const binStr = (typeof atob === 'function') ? atob(b64) : '';
        const bytes = [];
        for (let i = 0; i < binStr.length; i++) bytes.push(binStr.charCodeAt(i) & 0xff);
        return bytes;
    }

    return {
        decrypt: function(encryptedText) {
            if (!encryptedText || typeof encryptedText !== 'string') return encryptedText;
            if (!encryptedText.startsWith('ENC_')) return encryptedText;
            try {
                const cipherBytes = base64UrlDecode(encryptedText.substring(4));
                if (!cipherBytes || cipherBytes.length === 0 || cipherBytes.length % 16 !== 0) return encryptedText;
                let prevBlock = [...ivBytes];
                const plainBytes = [];
                for (let i = 0; i < cipherBytes.length; i += 16) {
                    const block = cipherBytes.slice(i, i + 16);
                    const decryptedBlock = invCipher(block, expandedKey);
                    for (let b = 0; b < 16; b++) plainBytes.push(decryptedBlock[b] ^ prevBlock[b]);
                    prevBlock = block;
                }
                const padLen = plainBytes[plainBytes.length - 1];
                if (padLen < 1 || padLen > 16) return encryptedText;
                const unpadded = plainBytes.slice(0, plainBytes.length - padLen);
                if (typeof TextDecoder !== 'undefined') {
                    return new TextDecoder().decode(new Uint8Array(unpadded));
                }
                let res = '';
                for (let i = 0; i < unpadded.length; i++) res += String.fromCharCode(unpadded[i]);
                return res;
            } catch (e) {
                return encryptedText;
            }
        }
    };
})();
window.CookieCrypto = CookieCrypto;

// Automatically expire legacy obsolete cookies on script load
(function() {
    try {
        document.cookie = "admin=; path=/; max-age=0";
        document.cookie = "corp_gr=; path=/; max-age=0";
        document.cookie = "user_id=; path=/; max-age=0";
    } catch (e) {}
})();

/**
 * Global Cookie Getter Helper
 * Automatically decrypts ENC_ encrypted cookies (e.g. userId, savedEmail)
 */
function getCookie(name) {
    if (!document.cookie) return null;
    const cookies = document.cookie.split(';');
    for (let i = 0; i < cookies.length; i++) {
        const c = cookies[i].trim();
        if (c.startsWith(name + '=')) {
            const raw = decodeURIComponent(c.substring(name.length + 1));
            return (name === 'userId' || name === 'savedEmail' || raw.startsWith('ENC_'))
                ? CookieCrypto.decrypt(raw)
                : raw;
        }
    }
    return null;
}
window.getCookie = getCookie;
window.getCookieVal = getCookie;

/**
 * Global Session/Cookie WorkDate Helper
 * 1순위: sessionStorage (현재 세션의 최신 영업일자)
 * 2순위: window.currentWorkDate (런타임 메모리)
 * 3순위: Cookie (서버 발급 쿠키)
 */
function getCookieWorkDate() {
    try {
        var s = sessionStorage.getItem('workDate') || sessionStorage.getItem('workYmd');
        if (s) return s;
    } catch(e) {}
    return window.currentWorkDate || getCookie('workDate') || getCookie('workYmd') || getCookie('hyunYmd') || '';
}
function getCookieJunyongDate() {
    try {
        var s = sessionStorage.getItem('junyongDate') || sessionStorage.getItem('junyongYmd');
        if (s) return s;
    } catch(e) {}
    return window.currentJunyongDate || getCookie('junyongDate') || getCookie('junyongYmd') || '';
}
window.getCookieWorkDate = getCookieWorkDate;
window.getCookieJunyongDate = getCookieJunyongDate;
window.getSessionWorkDate = getCookieWorkDate;
window.getSessionJunyongDate = getCookieJunyongDate;
window.getCookieCorpGr = function() { return resolveCorpGr(); };

/**
 * Global Common WorkDate Helper (공통 기준 작업일자 및 전영업일 조회)
 * - /api/common/workdate API 호출을 통해 최신 작업일자 및 전영업일자 동기화
 * - sessionStorage에 최신화하고 localStorage의 stale 날짜 캐시 제거
 */
function fetchCommonWorkDate(corpGr, callback) {
    var url = '/api/common/workdate' + (corpGr ? ('?corpGr=' + encodeURIComponent(corpGr)) : '');
    return fetch(url)
        .then(function(res) { return res.json(); })
        .then(function(data) {
            var date = (data && data.workDate) ? data.workDate : null;
            if (data && data.workDate) {
                window.currentWorkDate = data.workDate;
                try {
                    sessionStorage.setItem('workDate', data.workDate);
                    sessionStorage.setItem('workYmd', data.workDate);
                    localStorage.removeItem('workDate');
                    localStorage.removeItem('workYmd');
                } catch(e) {}
            }
            if (data && data.junyongDate) {
                window.currentJunyongDate = data.junyongDate;
                try {
                    sessionStorage.setItem('junyongDate', data.junyongDate);
                    sessionStorage.setItem('junyongYmd', data.junyongDate);
                    localStorage.removeItem('junyongDate');
                    localStorage.removeItem('junyongYmd');
                } catch(e) {}
            }
            if (typeof callback === 'function') callback(date, data);
            return date;
        })
        .catch(function(err) {
            console.warn('[common] fetchCommonWorkDate error:', err);
            if (typeof callback === 'function') callback(null, null);
            return null;
        });
}
window.fetchCommonWorkDate = fetchCommonWorkDate;

/**
 * AAMS WorkDate Synchronization Manager
 * 새로 열리는 탭이나 회사그룹 변경 시 해당 화면의 날짜 인풋(#filterYmd)에 최신 작업일자를 안전하게 동기화
 */
window.WorkDateSyncManager = {
    syncPane: function(pane, corpGr) {
        if (!pane) return;
        var innerView = pane.querySelector ? pane.querySelector('.view-container') : null;
        if ((pane.getAttribute && pane.getAttribute('data-skip-workdate-sync') === 'true')
            || (innerView && innerView.getAttribute('data-skip-workdate-sync') === 'true')) {
            return;
        }
        var pgmId = (pane.getAttribute('data-pgm-id') || (innerView && innerView.getAttribute('data-pgm-id')) || pane.id || '').toUpperCase();
        if (pgmId.includes('W_JA031H') || pgmId.includes('JA031H') || pgmId.includes('W_HISTORY')) return;
        var ymdInput = pane.querySelector('#filterYmd') || pane.querySelector('input[name="ymd"]');
        var fymdInput = pane.querySelector('#filterFYmd, #filterFymd, input[name="fYmd"], input[name="fymd"]');
        var tymdInput = pane.querySelector('#filterTYmd, #filterTymd, input[name="tYmd"], input[name="tymd"]');
        var fmmInput = pane.querySelector('#filterFMm, #filterFmm, input[name="fMm"], input[name="fmm"]');
        var tmmInput = pane.querySelector('#filterTMm, #filterTmm, input[name="tMm"], input[name="tmm"]');
        if (!ymdInput && !fymdInput && !tymdInput && !fmmInput && !tmmInput) return;

        var cachedDate = getCookieWorkDate();
        if (cachedDate) {
            if (ymdInput && (!ymdInput.value || ymdInput.value.trim() === '')) ymdInput.value = cachedDate;
            var cachedDot = cachedDate.replace(/-/g, '.');
            if (tymdInput && (!tymdInput.value || tymdInput.value.trim() === '')) tymdInput.value = cachedDot;
            if (fymdInput && (!fymdInput.value || fymdInput.value.trim() === '')) {
                fymdInput.value = calcMonthsBeforeDate(cachedDot, 3, '.');
            }
            if (tmmInput && (!tmmInput.value || tmmInput.value.trim() === '')) tmmInput.value = cachedDate.substring(0, 7);
            if (fmmInput && (!fmmInput.value || fmmInput.value.trim() === '')) {
                fmmInput.value = calcMonthsBeforeMonth(cachedDate.substring(0, 7), 3, '-');
            }
        }

        var targetCorp = corpGr || (typeof resolveCorpGr === 'function' ? resolveCorpGr(pane) : '');
        if (targetCorp && typeof fetchCommonWorkDate === 'function') {
            fetchCommonWorkDate(targetCorp, function(workDate) {
                if (workDate) {
                    if (ymdInput) ymdInput.value = workDate;
                    var dateDot = workDate.replace(/-/g, '.');
                    if (tymdInput) tymdInput.value = dateDot;
                    if (fymdInput) fymdInput.value = calcMonthsBeforeDate(dateDot, 3, '.');
                    if (tmmInput) tmmInput.value = workDate.substring(0, 7);
                    if (fmmInput) fmmInput.value = calcMonthsBeforeMonth(workDate.substring(0, 7), 3, '-');
                }
            });
        }
    }
};

/**
 * Global Common Breadcrumb Builder Helper
 */
function buildBreadcrumbText(fullpgm2, title, pgmId) {
    return formatBreadcrumb(fullpgm2, title, pgmId);
}

/**
 * Dynamic DDDW Dropdown Options Loader Helper (Delegated to f_dddwctl.js)
 */
function loadDddwOptions(selectId, dddwId, seq, addWhere, addOrderBy, defaultVal) {
    if (typeof window.f_dddwctl === 'function' && typeof window.f_dddwctl.loadOptions === 'function') {
        return window.f_dddwctl.loadOptions(selectId, dddwId, seq, addWhere, addOrderBy, defaultVal);
    }
}

/**
/**
 * AAMS Master-Detail Focus Preservation & Multi-Grid Coordination Manager
 *
 * [핵심 해결 과제: 마스터-디테일 연동 시 서브 그리드의 마스터 셀/컬럼 포커스 탈취 원천 차단]
 * 1. 마스터 그리드에서 사용자가 특정 컬럼 셀을 클릭하면 해당 셀/컬럼을 전역 활성 타겟으로 기억하고 시각적 포커스 링(.aams-focused-cell)을 부여.
 * 2. 디테일/서브 그리드가 비동기 조회되어 데이터가 로드되고 행 선택이 일어나더라도,
 *    마스터 그리드의 활성 셀이나 에디터(<input>)의 포커스를 서브 그리드가 빼앗지 못하도록(shouldBlockFocusSteal) 원천 방어.
 * 3. 비동기 렌더링에 의해 마스터 그리드 셀의 포커스가 일시적으로 blur되더라도 즉각 복원(restoreFocus).
 */
const AamsFocusManager = {
    activeGrid: null,
    activeCellEl: null,
    activeField: null,
    activeRow: null,
    activeInputEl: null,
    lastInteractionTime: 0,

    markActive: function(grid, cellEl, field, row, inputEl) {
        if (!grid) return;
        this.activeGrid = grid;
        this.activeCellEl = cellEl || null;
        this.activeField = field || (cellEl && cellEl.getAttribute ? cellEl.getAttribute("tabulator-field") : null);
        this.activeRow = row || null;
        this.activeInputEl = inputEl || (cellEl && cellEl.querySelector ? cellEl.querySelector("input, textarea, select") : null);
        this.lastInteractionTime = Date.now();
    },

    shouldBlockFocusSteal: function(requestingGrid) {
        // 1. 사용자가 최근(8초 이내) 다른 그리드(예: 마스터 그리드)를 클릭/편집 중이었다면,
        // 서브 그리드가 포커스를 가져가지 못하도록 완전 차단
        if (this.activeGrid && this.activeGrid !== requestingGrid) {
            if (this.activeGrid.element && document.body.contains(this.activeGrid.element)) {
                if (Date.now() - this.lastInteractionTime < 8000) {
                    return true;
                }
            }
        }

        // 2. 현재 활성 엘리먼트가 INPUT, TEXTAREA, SELECT 이거나 .tabulator-cell 이면 탈취 차단
        const active = document.activeElement;
        if (active && active !== document.body && active !== document.documentElement) {
            if (active.tagName === 'INPUT' || active.tagName === 'TEXTAREA' || active.tagName === 'SELECT') {
                return true;
            }
            const activeTable = active.closest('.tabulator');
            if (activeTable && activeTable !== requestingGrid.element) {
                return true;
            }
            if (active.classList && (active.classList.contains('tabulator-cell') || active.classList.contains('tabulator-editing'))) {
                return true;
            }
        }
        return false;
    },

    restoreFocus: function(grid) {
        const targetGrid = grid || this.activeGrid;
        if (!targetGrid || !targetGrid.element || !document.body.contains(targetGrid.element)) return;

        if (Date.now() - this.lastInteractionTime > 8000) return;

        try {
            if (this.activeInputEl && document.body.contains(this.activeInputEl)) {
                if (document.activeElement !== this.activeInputEl) {
                    this.activeInputEl.focus({ preventScroll: true });
                }
            }
        } catch(e) {}
    }
};
window.AamsFocusManager = AamsFocusManager;

/**
 * AAMS Global Fund Code (fundCd) Selection & Cross-Tab Synchronization Engine
 *
 * [Core Requirements]
 * 1. Maintains `fundCd` in sessionStorage with an in-memory fallback when browser storage is blocked.
 * 2. When entering a screen or loading masterGrid data with a `fundCd` column,
 *    selects the first row matching stored `fundCd` (or first row if none matches).
 * 3. Only user selections in a PB is_find master list update the shared code.
 * 4. Tab activation restores the first match, preserving the selection if there is no match.
 */
const AamsFundSync = (function() {
    // PB windows with a non-empty is_find expression.
    const findWindows = new Set([
        'w_fw_user_mst', 'w_ja010a', 'w_ja010b', 'w_ja010d', 'w_ja010e', 'w_ja010f',
        'w_ja010g', 'w_ja010h', 'w_ja010h1', 'w_ja010j', 'w_ja010k', 'w_ja010m1',
        'w_ja010m2', 'w_ja010m3', 'w_ja010p', 'w_ja010p1', 'w_ja010q', 'w_ja015d',
        'w_ja020k1', 'w_ja020q', 'w_ja021b', 'w_ja030b1', 'w_ja032a', 'w_ja032b',
        'w_ja032b_dd', 'w_ja032b_fund', 'w_ja032b_opt', 'w_ja032c', 'w_ja032d', 'w_ja032e_call',
        'w_ja032e_put', 'w_ja032f', 'w_ja032g', 'w_ja032k', 'w_ja032m', 'w_ja032n',
        'w_ja032o', 'w_ja032p', 'w_ja033e', 'w_ja036e', 'w_ja036i', 'w_ja040a',
        'w_ja040c', 'w_ja040d', 'w_ja050a', 'w_ja050c', 'w_ja050e', 'w_ja051c',
        'w_ja051d', 'w_ja051e', 'w_ja060c', 'w_skkr040', 'w_skkr056_mc', 'w_skkr057',
        'w_sonik_flow', 'w_sqlrun', 'w_szze170', 'w_uzm0hy', 'w_uznr041', 'w_weekly'
    ]);
    const STORAGE_KEY = 'fundCd';
    const registeredTables = new Set();
    let memoryFundCd = '';
    let version = 0;
    let syncDepth = 0;

    function normalizeFundCd(val) {
        if (val === undefined || val === null) return '';
        return String(val).trim();
    }

    function ensureStorageKey() {
        // Remove legacy localStorage residue if present (security hygiene)
        try {
            if (typeof localStorage !== 'undefined' && localStorage.getItem(STORAGE_KEY) !== null) {
                localStorage.removeItem(STORAGE_KEY);
            }
        } catch (e) {}

        try {
            if (typeof sessionStorage !== 'undefined') {
                const existing = sessionStorage.getItem(STORAGE_KEY);
                if (existing === null) {
                    sessionStorage.setItem(STORAGE_KEY, memoryFundCd);
                } else {
                    memoryFundCd = normalizeFundCd(existing);
                }
            }
        } catch (e) {
            // Storage blocked by browser policy -> seamlessly rely on memoryFundCd
        }
    }

    function getFundCd() {
        try {
            if (typeof sessionStorage !== 'undefined') {
                const raw = sessionStorage.getItem(STORAGE_KEY);
                if (raw === null) {
                    sessionStorage.setItem(STORAGE_KEY, memoryFundCd);
                    return memoryFundCd;
                }
                const normalized = normalizeFundCd(raw);
                memoryFundCd = normalized;
                return normalized;
            }
        } catch (e) {
            // Storage blocked -> return in-memory fallback
        }
        return memoryFundCd;
    }

    function setFundCd(fundCd, sourceTable) {
        const val = normalizeFundCd(fundCd);
        if (!val) return false;

        const prev = getFundCd();
        memoryFundCd = val;

        try {
            if (typeof sessionStorage !== 'undefined') {
                sessionStorage.setItem(STORAGE_KEY, val);
            }
        } catch (e) {
            // Storage blocked -> memoryFundCd already updated above
        }

        if (prev !== val) {
            version++;
            try {
                if (typeof window !== 'undefined' && typeof CustomEvent === 'function') {
                    window.dispatchEvent(new CustomEvent('aams:fundCdChanged', {
                        detail: {
                            fundCd: val,
                            prevFundCd: prev,
                            version: version,
                            sourceTable: sourceTable || null
                        }
                    }));
                }
            } catch (e) {}
        }

        if (sourceTable) {
            sourceTable._aamsLastSyncedFundCd = val;
            sourceTable._aamsLastSyncedVersion = version;
        }
        return prev !== val;
    }

    function runWithoutWrite(fn) {
        syncDepth++;
        try {
            return fn();
        } finally {
            syncDepth = Math.max(0, syncDepth - 1);
        }
    }

    function isSyncing() {
        return syncDepth > 0;
    }

    function getVersion() {
        return version;
    }

    function pruneDetachedTables() {
        if (typeof document === 'undefined' || !document.body) return;
        registeredTables.forEach(t => {
            if (!t || !t.element || !document.body.contains(t.element)) {
                registeredTables.delete(t);
            }
        });
    }

    function isModalOrPopupElement(el) {
        if (!el) return true;
        const idLower = (el.id || '').toLowerCase();
        const clsLower = (typeof el.className === 'string' ? el.className.toLowerCase() : '');
        if (idLower.includes('modal') || idLower.includes('popup') || idLower.includes('above') ||
            clsLower.includes('modal') || clsLower.includes('popup')) {
            return true;
        }
        if (typeof el.closest === 'function') {
            if (el.closest('.modal, .popup, .tabulator-popup, .aams-modal, .js-code-modal, [role="dialog"], [id*="Modal"], [id*="modal"], [id*="Popup"], [id*="popup"]')) {
                return true;
            }
        }
        return false;
    }

    function hasFieldInColumnDefs(defs) {
        if (!Array.isArray(defs)) return false;
        for (let i = 0; i < defs.length; i++) {
            const col = defs[i];
            if (!col) continue;
            if (isFundField(col.field)) return true;
            if (Array.isArray(col.columns) && hasFieldInColumnDefs(col.columns)) return true;
        }
        return false;
    }

    function isFundField(field) {
        return field === 'fundCd' || field === 'fund_cd' || field === 'FUND_CD';
    }

    function hasFundCdColumn(table) {
        if (!table) return false;
        try {
            if (typeof table.getColumnDefinitions === 'function') {
                const defs = table.getColumnDefinitions();
                if (hasFieldInColumnDefs(defs)) return true;
            }
            if (typeof table.getColumns === 'function') {
                const cols = table.getColumns();
                if (Array.isArray(cols)) {
                    for (let i = 0; i < cols.length; i++) {
                        const field = (typeof cols[i].getField === 'function') ? cols[i].getField() : null;
                        if (isFundField(field)) return true;
                    }
                }
            }
            // PB dw_list may carry an undisplayed fund_cd in the row data.
            const first = table.getRows?.('active')?.[0]?.getData?.();
            if (first && Object.keys(first).some(isFundField)) return true;
        } catch (e) {}
        return false;
    }

    function isFindWindow(table) {
        const el = table?.element;
        const id = el?.closest?.('.tab-pane')?.dataset?.pgmId ||
            el?.closest?.('.view-container')?.dataset?.pgmId || '';
        return findWindows.has(id.trim().toLowerCase()) && !isModalOrPopupElement(el);
    }

    function isFundSyncMasterGrid(table) {
        if (!table || !table.element) return false;
        const el = table.element;
        if (typeof document !== 'undefined' && document.body && !document.body.contains(el)) {
            return false;
        }
        if (table._aamsFundSyncEnabled === false) return false;
        if (!isFindWindow(table)) return false;
        if (table._aamsExplicitMasterGrid === false) return false;
        if (table._aamsExplicitMasterGrid === true) return true;

        // Exclude detail / sub / bottom / right panes in split layouts (also handles nested splits inside pane-bottom)
        if (typeof el.closest === 'function') {
            if (el.closest('.pane-bottom, .split-bottom, .pane-right, .split-right, .detail-section, .sub-grid-section, .detail-grid-section, .sub-grid-wrapper, .detail-grid-wrapper')) {
                return false;
            }
        }

        const idLower = (el.id || '').toLowerCase();
        const clsLower = (typeof el.className === 'string' ? el.className.toLowerCase() : '');
        const pane = (typeof el.closest === 'function') ? (el.closest('.tab-pane') || el.closest('.view-container')) : null;

        // Collect sibling non-modal grids within the same pane
        const siblingTables = [];
        if (pane) {
            registeredTables.forEach(t => {
                if (t && t.element && pane.contains(t.element) && !isModalOrPopupElement(t.element)) {
                    siblingTables.push(t);
                }
            });
        }

        const isNamedDetailOrSub = idLower.includes('detail') || idLower.includes('sub') ||
            idLower.includes('prepan') || clsLower.includes('detail-grid') || clsLower.includes('sub-grid');

        if (isNamedDetailOrSub) {
            // Single-grid screen (e.g. w_ja030d with #detail-grid inside .layout-single) has no other non-modal grid
            const hasOtherNonDetailGrid = siblingTables.some(t => t !== table);
            if (hasOtherNonDetailGrid) {
                return false;
            }
        }

        // Explicit master areas or identifiers
        if (typeof el.closest === 'function' && el.closest('.master-section, .master-grid-section, .master-grid-wrapper, .pane-left, .split-left, .pane-top, .split-top')) {
            return true;
        }
        if (idLower.includes('master') || idLower.includes('list') || idLower.includes('main') ||
            clsLower.includes('master') || clsLower.includes('main')) {
            return true;
        }
        if (typeof el.closest === 'function' && el.closest('.layout-single')) {
            return true;
        }

        // Fallback: first non-modal, non-detail grid in the pane
        if (siblingTables.length === 0 || siblingTables[0] === table) {
            return true;
        }

        return false;
    }

    function extractRowFundCd(row) {
        if (!row) return '';
        const d = (typeof row.getData === 'function') ? row.getData() : row;
        if (!d || typeof d !== 'object') return '';
        const raw = d.fundCd ?? d.fund_cd ?? d.FUND_CD;
        return normalizeFundCd(raw);
    }

    function getSelectableDataRows(table) {
        if (!table || typeof table.getRows !== 'function') return [];
        let rows = [];
        try {
            rows = table.getRows('active');
        } catch (e) {
            rows = [];
        }
        if (!rows || rows.length === 0) {
            try {
                rows = table.getRows();
            } catch (e) {
                rows = [];
            }
        }
        if (!Array.isArray(rows) || rows.length === 0) return [];
        const normalRows = rows.filter(r => !(window.isAamsSummaryRow && window.isAamsSummaryRow(r)));
        return normalRows;
    }

    function findFirstMatchingFundRow(table, targetFundCd) {
        const target = normalizeFundCd(targetFundCd);
        if (!target) return null;
        const rows = getSelectableDataRows(table);
        for (let i = 0; i < rows.length; i++) {
            if (extractRowFundCd(rows[i]) === target) {
                return rows[i];
            }
        }
        return null;
    }

    function resolveAutoSelectRow(table) {
        const rows = getSelectableDataRows(table);
        if (!rows || rows.length === 0) {
            return { row: null, matched: false, savedFundCd: '', isFundMaster: false };
        }
        const isFundMaster = isFundSyncMasterGrid(table) && hasFundCdColumn(table);
        if (!isFundMaster) {
            return { row: rows[0], matched: false, savedFundCd: '', isFundMaster: false };
        }
        const savedFundCd = getFundCd();
        const matchedRow = savedFundCd ? findFirstMatchingFundRow(table, savedFundCd) : null;
        return {
            row: matchedRow || rows[0],
            matched: !!matchedRow,
            savedFundCd: savedFundCd,
            isFundMaster: true
        };
    }

    function initialRow(table) {
        const result = resolveAutoSelectRow(table);
        if (result.matched) result.row.scrollTo?.('nearest')?.catch?.(() => {});
        return result.row || table.getRows()[0];
    }

    function markUserInteraction(table) {
        if (table) {
            table._aamsLastUserInputAt = Date.now();
        }
    }

    function handleRowSelected(table, row, isExplicitUserEvent) {
        if (!table || !row || isSyncing()) return;
        if (window.isAamsSummaryRow && window.isAamsSummaryRow(row)) return;
        if (!isFundSyncMasterGrid(table) || !hasFundCdColumn(table)) return;

        const rowFundCd = extractRowFundCd(row);
        if (!rowFundCd) return;

        const now = Date.now();
        const userInteractedRecently = !!isExplicitUserEvent || ((now - (table._aamsLastUserInputAt || 0)) < 500);
        if (userInteractedRecently) setFundCd(rowFundCd, table);
    }

    function syncTable(table, syncOptions = {}) {
        if (!table || !isFundSyncMasterGrid(table) || !hasFundCdColumn(table)) return false;

        const rows = getSelectableDataRows(table);
        if (!rows || rows.length === 0) return false;

        const savedFundCd = getFundCd();
        const force = !!syncOptions.force;

        if (!force && table._aamsLastSyncedVersion === version && table._aamsLastSyncedFundCd === savedFundCd) {
            return false;
        }

        const matchedRow = savedFundCd ? findFirstMatchingFundRow(table, savedFundCd) : null;
        const selected = table.getSelectedRows?.()[0];
        if (!matchedRow && selected) return false;
        const targetRow = matchedRow || rows[0];

        table._aamsLastSyncedVersion = version;
        table._aamsLastSyncedFundCd = savedFundCd;

        if (!targetRow) return false;

        if (selected === targetRow) {
            if (force && matchedRow) targetRow.scrollTo?.('nearest')?.catch?.(() => {});
            return false;
        }

        const helper = table._aamsRowSelectionHelper;
        const hasReport = helper && typeof helper.hasReportViewer === 'function' ? helper.hasReportViewer() : false;
        const isMobile = typeof window !== 'undefined' && (
            (window.matchMedia && window.matchMedia('(max-width: 876px)').matches) ||
            window.innerWidth <= 876
        );
        if (hasReport && isMobile) {
            return false;
        }

        runWithoutWrite(() => {
            if (helper && typeof helper.selectRow === 'function') {
                helper.selectRow(targetRow, true);
                if (typeof helper.focusRow === 'function') {
                    helper.focusRow(targetRow);
                }
            } else {
                if (typeof table.deselectRow === 'function') table.deselectRow();
                if (typeof targetRow.select === 'function') targetRow.select();
                if (typeof targetRow.scrollTo === 'function') {
                    try { targetRow.scrollTo("nearest"); } catch (e) {}
                }
            }
        });

        return true;
    }

    function syncPane(pane, syncOptions = {}) {
        if (!pane) return false;
        pruneDetachedTables();
        let syncedAny = false;
        registeredTables.forEach(table => {
            if (!table || !table.element || !pane.contains(table.element)) return;
            if (syncTable(table, syncOptions)) {
                syncedAny = true;
            }
        });
        return syncedAny;
    }

    function registerTable(table, originalOptions = {}) {
        if (!table) return;
        pruneDetachedTables();
        registeredTables.add(table);

        if (originalOptions) {
            if (typeof originalOptions.isMasterGrid === 'boolean') {
                table._aamsExplicitMasterGrid = originalOptions.isMasterGrid;
            } else if (typeof originalOptions.isMaster === 'boolean') {
                table._aamsExplicitMasterGrid = originalOptions.isMaster;
            }
            if (typeof originalOptions.fundSync === 'boolean') {
                table._aamsFundSyncEnabled = originalOptions.fundSync;
            }
        }

        const attachDomUserTracker = function() {
            const el = table.element;
            if (!el || el._aamsFundUserTracked) return;
            el._aamsFundUserTracked = true;
            el.addEventListener('pointerdown', function() { markUserInteraction(table); }, true);
            el.addEventListener('keydown', function() { markUserInteraction(table); }, true);
        };

        if (table.element) {
            attachDomUserTracker();
        } else if (typeof table.on === 'function') {
            table.on('tableBuilt', attachDomUserTracker);
        }

        if (typeof table.on === 'function' && !table._aamsFundSyncListenersAttached) {
            table._aamsFundSyncListenersAttached = true;

            table.on('dataLoaded', function() {
                table._aamsDataLoadedAt = Date.now();
                table._aamsLastUserInputAt = 0;
                table._aamsLastSyncedVersion = -1;
            });

            table.on('rowSelected', function(row) {
                handleRowSelected(table, row, false);
            });

            table.on('cellEdited', function(cell) {
                if (!cell || isSyncing()) return;
                const field = (typeof cell.getField === 'function') ? cell.getField() : '';
                if (!isFundField(field)) return;
                const row = (typeof cell.getRow === 'function') ? cell.getRow() : null;
                if (!row) return;
                const isSelected = (typeof row.isSelected === 'function') ? row.isSelected() : true;
                if (isSelected) {
                    markUserInteraction(table);
                    handleRowSelected(table, row, true);
                }
            });
        }
    }

    ensureStorageKey();

    return {
        STORAGE_KEY,
        ensureStorageKey,
        getFundCd,
        setFundCd,
        getVersion,
        isSyncing,
        runWithoutWrite,
        hasFundCdColumn,
        isFindWindow,
        isFundSyncMasterGrid,
        extractRowFundCd,
        getSelectableDataRows,
        findFirstMatchingFundRow,
        resolveAutoSelectRow,
        initialRow,
        markUserInteraction,
        handleRowSelected,
        syncTable,
        syncPane,
        registerTable
    };
})();
window.AamsFundSync = AamsFundSync;

/**
 * Tabulator Grid Row Selection & Change Synchronization Engine (AAMS Standard)
 * 
 * [Solves 4 Core Interaction Issues]
 * 1. Non-editable cells (No., readonly) not triggering row change
 * 2. Editable cell -> other row's editable cell not changing selected row (due to stopPropagation in editors)
 * 3. Dropdown list (list/dddw) editor opening without row selection
 * 4. Keyboard Tab navigation between rows not synchronizing selected row
 * 
 * @param {Tabulator} table Tabulator grid instance
 * @param {Function} [onRowChange] Callback function (row, data) when selected row changes
 * @param {Object} [options] Options: { keyField: string, autoSelectFirst: boolean }
 */
window.isAamsSummaryRow = function(rowOrData) {
    if (!rowOrData) return false;
    const data = (typeof rowOrData.getData === 'function') ? rowOrData.getData() : rowOrData;
    if (data && (data.isSummaryRow || data.isGroupSummaryRow || data.isSubTotal || data.isTotalRow)) {
        return true;
    }
    const el = (typeof rowOrData.getElement === 'function') ? rowOrData.getElement() : null;
    if (el && (
        (el.classList && (
            el.classList.contains('aams-summary-row') ||
            el.classList.contains('aams-group-summary-row') ||
            el.classList.contains('tabulator-calcs')
        )) ||
        (typeof el.closest === 'function' && el.closest('.tabulator-calcs, .tabulator-calcs-holder, .tabulator-footer'))
    )) {
        return true;
    }
    return false;
};

function setupTabulatorRowSelection(table, onRowChange, options = {}) {
    if (!table) return null;

    // Register onRowChange callback if provided
    if (typeof onRowChange === 'function') {
        table._aamsRowChangeCallback = onRowChange;
    }

    // Prevent duplicate listener attachment
    if (table._aamsRowSelectionInitialized) {
        return table._aamsRowSelectionHelper;
    }
    table._aamsRowSelectionInitialized = true;

    // Use RowComponent instance & Data Key comparison to reliably identify row changes across all screens
    let lastSelectedRow = null;
    let lastSelectedRowKey = null;

    function extractRowKey(r) {
        if (!r) return null;
        const d = (typeof r.getData === 'function') ? r.getData() : null;
        if (!d) return null;
        if (options.keyField && d[options.keyField] !== undefined) {
            return String(d[options.keyField]);
        }
        if (d._rowId !== undefined) return String(d._rowId);
        if (d.id !== undefined) return String(d.id);
        const fundCd = d.fundCd || d.fund_cd || d.cd || d.code || '';
        const corpGr = d.corpGr || d.corp_gr || '';
        const ymd = d.ymd || d.workDate || '';
        if (fundCd || corpGr || ymd) {
            return corpGr + '_' + ymd + '_' + fundCd;
        }
        try {
            return JSON.stringify(d);
        } catch (e) {
            return null;
        }
    }

    // 헬퍼: 행 포커스 및 스크롤 이동
    function focusRow(targetRow) {
        if (!targetRow) return;
        if (typeof targetRow.scrollTo === 'function') {
            try { targetRow.scrollTo("nearest"); } catch(e) {}
        }
        const rowEl = (typeof targetRow.getElement === 'function') ? targetRow.getElement() : null;
        if (!rowEl) return;

        if (!rowEl.hasAttribute('tabindex')) {
            rowEl.setAttribute('tabindex', '-1');
        }

        // [포커스 탈취 방지 가드: Master-Detail 환경 핵심 안정화]
        // 현재 브라우저의 활성 포커스가 다른 테이블(예: 마스터 그리드)이나
        // 입력 폼에 머물러 있다면, 비동기 서브 그리드 조회가 포커스를 빼앗지 않도록 차단
        if (AamsFocusManager.shouldBlockFocusSteal(table)) {
            return;
        }

        try { rowEl.focus({ preventScroll: true }); } catch(e) {}
    }

    // 헬퍼: 현재 화면/탭에 reportViewer가 존재하는지 판별
    function detectHasReportViewer() {
        if (typeof options.hasReportViewer === 'boolean') {
            return options.hasReportViewer;
        }
        const el = table.element;
        if (!el) return false;
        const pane = el.closest('.tab-pane') || el.closest('.view-container') || el.closest('body');
        if (!pane) return false;

        if (pane._aamsReportViewer || pane._reportViewer) return true;

        const reportEl = pane.querySelector(
            '.report-card, .report-viewer, .report-viewer-card, .report-viewer-pane, iframe.report-frame, #report-frame, .export-button-group, .report-modal-backdrop, [id*="MobileModal"], [id*="mobileModal"]'
        );
        return !!reportEl;
    }

    function doSelect(row, force = false, originalEvent = null) {
        if (!row) return;
        let rowComp = row;
        // If row is an internal Row model (not RowComponent), obtain its RowComponent
        if (row && typeof row.getData !== 'function') {
            if (typeof row.getComponent === 'function') {
                try {
                    rowComp = row.getComponent();
                } catch (e) {
                    rowComp = row;
                }
            }
        }

        if (window.isAamsSummaryRow && window.isAamsSummaryRow(rowComp)) {
            if (typeof rowComp.deselect === 'function') rowComp.deselect();
            return;
        }

        const currentRowKey = extractRowKey(rowComp);
        const isSameDataKey = (currentRowKey !== null && currentRowKey === lastSelectedRowKey);
        const isUserClick = !!originalEvent;
        const isResizing = (window._aamsIsResizing === true);

        // 창 크기 조절(Resize) 중이거나 이미 동일한 키의 데이터 행인 경우, 사용자 명시적 클릭이나 force가 없으면 콜백 재실행 방지 (단순 조회 및 마스터-상세 불필요 재조회 원천 차단)
        let isRowChanged = false;
        if (force || isUserClick) {
            isRowChanged = true;
        } else if (isResizing) {
            isRowChanged = false; // 리사이즈 중에는 redraw로 인한 가상 행 변경 콜백 억제
        } else {
            isRowChanged = (!isSameDataKey && rowComp !== lastSelectedRow);
        }

        const isSelected = (typeof rowComp.isSelected === 'function' && rowComp.isSelected());

        // 1. Ensure single row selection without flickering
        const isSingleSelect = (table.options.selectableRows === 1 || table.options.selectable === 1);
        if (isSingleSelect) {
            const currentSelected = (typeof table.getSelectedRows === 'function') ? table.getSelectedRows() : [];
            currentSelected.forEach(r => {
                if (r !== rowComp && typeof r.deselect === 'function') {
                    r.deselect();
                }
            });
        }
        if (!isSelected) {
            if (isSingleSelect && typeof table.deselectRow === 'function') {
                table.deselectRow();
            }
            if (typeof rowComp.select === 'function') {
                rowComp.select();
            }
        }

        // 2. Trigger callbacks & rowClick synchronization when row actually changed or forced
        if (isRowChanged) {
            lastSelectedRow = rowComp;
            lastSelectedRowKey = currentRowKey;
            const d = (typeof rowComp.getData === 'function') ? rowComp.getData() : {};

            // Record user selection in the session's shared fund code.
            if (isUserClick && window.AamsFundSync) {
                window.AamsFundSync.markUserInteraction(table);
                window.AamsFundSync.handleRowSelected(table, rowComp, true);
            }

            // ① Custom onRowChange callback
            if (typeof table._aamsRowChangeCallback === 'function') {
                try {
                    table._aamsRowChangeCallback(rowComp, d);
                } catch(err) {
                    console.error("[AAMS RowSelection] Error in onRowChange callback:", err);
                }
            }

            // ② Dispatch external rowClick event to trigger view's grid.on("rowClick", ...) handler
            // (Guarantees execution even when cell editor / dropdown stopPropagation blocked standard click)
            if (table.externalEvents && typeof table.externalEvents.dispatch === 'function') {
                table._aamsLastDispatchedRow = rowComp;
                table._aamsLastDispatchedTime = Date.now();
                try {
                    table.externalEvents.dispatch("rowClick", originalEvent || new MouseEvent('click'), rowComp);
                } catch(err) {
                    console.error("[AAMS RowSelection] Error dispatching rowClick:", err);
                }
            }
        }
    }


    // Ensure arrow keys do not change row selection
    if (table.options) {
        table.options.selectableRowsRollingSelection = false;
    }

    function initListeners() {
        const container = table.element;
        if (!container || !container.addEventListener) return;

        function isMobileEditorInteraction(event) {
            if (!options.preserveEditorFocusOnMobile || !event || !event.target) return false;
            if (!window.matchMedia || !window.matchMedia('(max-width: 876px)').matches) return false;

            const cellEl = event.target.closest('.tabulator-cell');
            if (!cellEl || !container.contains(cellEl)) return false;

            return cellEl.classList.contains('tabulator-editable')
                || cellEl.classList.contains('tabulator-editing')
                || !!cellEl.querySelector('input, textarea, select, [contenteditable="true"]');
        }

        // 1. Gesture-Aware Pointer/Touch/Click Listener & Scroll Suppression
        // 모바일/태블릿 등 터치 환경에서 스크롤을 내릴 때 행이 멋대로 변경되는 문제를 원천 차단합니다.
        let pointerStartX = 0;
        let pointerStartY = 0;
        let pointerMoved = false;
        let pendingPointerRow = null;
        let lastScrollTime = 0;

        function markScroll() {
            lastScrollTime = Date.now();
            pointerMoved = true;
            pendingPointerRow = null;
        }

        // Tabulator 내부 스크롤 컨테이너(.tabulator-tableholder) 감지
        const tableHolder = container.querySelector(".tabulator-tableholder") || container;
        tableHolder.addEventListener("scroll", markScroll, { passive: true });
        window.addEventListener("scroll", markScroll, { passive: true });

        function findRowFromEvent(e) {
            if (!e || !e.target) return null;
            if (e.target.closest(".tabulator-header") || 
                e.target.closest(".tabulator-footer") || 
                e.target.closest(".tabulator-col-resize-handle") ||
                e.target.closest(".tabulator-arrow") ||
                e.target.closest(".tabulator-cell-handle")) {
                return null;
            }
            const rowEl = e.target.closest(".tabulator-row");
            if (!rowEl || rowEl.classList.contains("tabulator-group")) return null;

            let targetRow = null;
            if (typeof table.getRow === 'function') {
                try { targetRow = table.getRow(rowEl); } catch(err) {}
            }
            if (!targetRow) {
                const rows = table.getRows();
                if (rows && rows.length > 0) {
                    targetRow = rows.find(r => r.getElement() === rowEl);
                }
            }
            return targetRow;
        }

        const handlePointerDown = function(e) {
            if (Date.now() - lastScrollTime < 300) {
                pendingPointerRow = null;
                return;
            }
            if (isMobileEditorInteraction(e)) {
                pendingPointerRow = null;
                return;
            }
            const targetRow = findRowFromEvent(e);
            if (!targetRow) {
                pendingPointerRow = null;
                return;
            }
            pointerStartX = e.clientX != null ? e.clientX : (e.touches && e.touches[0] ? e.touches[0].clientX : 0);
            pointerStartY = e.clientY != null ? e.clientY : (e.touches && e.touches[0] ? e.touches[0].clientY : 0);
            pointerMoved = false;
            pendingPointerRow = targetRow;
        };

        const handlePointerMove = function(e) {
            if (!pendingPointerRow || pointerMoved) return;
            const currentX = e.clientX != null ? e.clientX : (e.touches && e.touches[0] ? e.touches[0].clientX : 0);
            const currentY = e.clientY != null ? e.clientY : (e.touches && e.touches[0] ? e.touches[0].clientY : 0);
            const dist = Math.hypot(currentX - pointerStartX, currentY - pointerStartY);
            // 12px 이상 이동 시 스크롤/드래그 제스처로 판정하여 행 선택 변경 즉시 취소
            if (dist > 12) {
                pointerMoved = true;
                pendingPointerRow = null;
                lastScrollTime = Date.now();
            }
        };

        const handlePointerUp = function(e) {
            if (isMobileEditorInteraction(e)) {
                pendingPointerRow = null;
                return;
            }
            if (Date.now() - lastScrollTime < 350 || pointerMoved) {
                pendingPointerRow = null;
                return;
            }
            if (pendingPointerRow) {
                const target = pendingPointerRow;
                pendingPointerRow = null;
                doSelect(target, false, e);
            } else {
                pendingPointerRow = null;
            }
        };

        const handlePointerCancel = function() {
            pointerMoved = true;
            pendingPointerRow = null;
            lastScrollTime = Date.now();
        };

        // PointerEvent 지원 브라우저에서는 pointer 이벤트만 바인딩 (이중 실행 방지)
        const hasPointer = !!window.PointerEvent;
        if (hasPointer) {
            container.addEventListener("pointerdown", handlePointerDown, { capture: true, passive: true });
            container.addEventListener("pointermove", handlePointerMove, { capture: true, passive: true });
            container.addEventListener("pointerup", handlePointerUp, { capture: true, passive: true });
            container.addEventListener("pointercancel", handlePointerCancel, { capture: true, passive: true });
        } else {
            // 구형 기기 터치/마우스 fallback
            container.addEventListener("touchstart", handlePointerDown, { capture: true, passive: true });
            container.addEventListener("touchmove", handlePointerMove, { capture: true, passive: true });
            container.addEventListener("touchend", handlePointerUp, { capture: true, passive: true });
            container.addEventListener("touchcancel", handlePointerCancel, { capture: true, passive: true });
            container.addEventListener("mousedown", handlePointerDown, { capture: true, passive: true });
            container.addEventListener("mouseup", handlePointerUp, { capture: true, passive: true });
        }

        // 캡처링 단계의 click 리스너: 스크롤 제스처 후 발생하는 합성(Synthetic) 유령 클릭 완전 소멸
        container.addEventListener("click", function(e) {
            if (Date.now() - lastScrollTime < 400 || pointerMoved) {
                pointerMoved = false;
                e.stopImmediatePropagation();
                e.stopPropagation();
                e.preventDefault();
                return;
            }

            if (isMobileEditorInteraction(e)) {
                return;
            }

            const targetRow = findRowFromEvent(e);
            if (targetRow) {
                // 사용자가 마스터/상위 그리드를 클릭했음을 FocusManager에 기록 (서브 그리드의 비동기 포커스 탈취 차단)
                AamsFocusManager.markActive(table, null, null, targetRow);
                doSelect(targetRow, false, e);
            }
        }, true);

        // 헬퍼: 드롭다운(dddw 및 하드코딩 list)의 기존 화면 표시 라벨/값 추출
        function getCellDisplayLabel(cell) {
            if (!cell) return "";
            const colDef = cell.getColumn().getDefinition();
            const val = cell.getValue();
            const rowData = (typeof cell.getRow === 'function' && cell.getRow() && typeof cell.getRow().getData === 'function') ? cell.getRow().getData() : {};
            const field = cell.getField();

            // 1. 포매터 함수가 있는 경우 포매터 실행 결과에서 텍스트 추출 시도
            if (typeof colDef.formatter === 'function') {
                try {
                    const formatted = colDef.formatter(cell);
                    if (formatted != null && typeof formatted === 'string') {
                        const temp = document.createElement("div");
                        temp.innerHTML = formatted;
                        const txt = temp.textContent || temp.innerText || "";
                        if (txt.trim()) return txt.trim();
                    }
                } catch (e) {}
            }

            // 2. editorParams.values / valuesLookup 확인 (하드코딩 및 동적 리스트)
            let editorParams = colDef.editorParams;
            if (typeof editorParams === 'function') {
                try { editorParams = editorParams(cell); } catch(e) {}
            }
            if (editorParams) {
                let vals = editorParams.values;
                if (!vals && typeof editorParams.valuesLookup === 'function') {
                    try { vals = editorParams.valuesLookup(cell); } catch(e) {}
                }
                if (Array.isArray(vals)) {
                    const matched = vals.find(it => {
                        if (it == null) return false;
                        if (typeof it === 'object') {
                            const itemVal = (it.value !== undefined) ? it.value : (it.code !== undefined ? it.code : (it.cd !== undefined ? it.cd : ''));
                            return String(itemVal).trim() === String(val).trim();
                        }
                        return String(it).trim() === String(val).trim();
                    });
                    if (matched) {
                        if (typeof matched === 'object') {
                            return matched.label || matched.name || matched.dscr || matched.value || String(val);
                        }
                        return String(matched);
                    }
                }
            }

            // 3. f_dddwctl 연동 확인
            if (window.f_dddwctl && typeof window.f_dddwctl.getLabel === 'function') {
                try {
                    const pane = cell.getTable().element ? (cell.getTable().element.closest('.tab-pane') || cell.getTable().element.closest('.view-container')) : null;
                    const dddwMap = (pane && pane._dddwOptionsMap) || window.dddwOptionsMap;
                    if (dddwMap) {
                        const dddwLabel = window.f_dddwctl.getLabel(dddwMap, field, val);
                        if (dddwLabel && dddwLabel !== String(val)) return dddwLabel;
                    }
                } catch(e) {}
            }

            // 4. 행 데이터에서 별칭/명칭 필드 확인 (예: seriesGbNm, mgNm, typeGbNm, xx_ 등)
            if (rowData) {
                const candidates = [
                    rowData[field + 'Nm'],
                    rowData[field + '_nm'],
                    rowData[field + 'Name'],
                    rowData['xx_' + field],
                    rowData['xx' + field.charAt(0).toUpperCase() + field.slice(1)]
                ];
                for (let c of candidates) {
                    if (c != null && String(c).trim() !== '') return String(c).trim();
                }
            }

            return (val !== undefined && val !== null) ? String(val) : "";
        }

        // 2. cellEditing Hook: Active Editor Tracking & DDDW/List 기존 값 표시 보존 & 입력 자동 선택
        table.on("cellEditing", function(cell) {
            if (!cell) return;
            const r = (typeof cell.getRow === 'function') ? cell.getRow() : null;
            if (r) doSelect(r);

            const colDef = cell.getColumn().getDefinition();
            const isListEditor = (colDef.editor === "list" || (typeof colDef.editor === 'string' && colDef.editor.includes('list')) || (colDef.editorParams && (colDef.editorParams.values || colDef.editorParams.valuesLookup)));

            function applyDropdownPreservation() {
                const cellEl = (typeof cell.getElement === 'function') ? cell.getElement() : null;
                if (!cellEl) return;

                const input = cellEl.querySelector("input, textarea, select");
                if (input) {
                    AamsFocusManager.markActive(table, null, cell.getField(), r, input);
                }

                if (isListEditor) {
                    if (input) {
                        input.setAttribute("data-aams-list-editor", "1");
                    }
                    const displayLabel = getCellDisplayLabel(cell);
                    const rawVal = cell.getValue();
                    const isMobilePreserve = !!(window.matchMedia
                        && window.matchMedia('(max-width: 876px)').matches);

                    if (input) {
                        if (isMobilePreserve && !(colDef.editorParams && colDef.editorParams.autocomplete)) {
                            input.readOnly = true;
                            input.setAttribute("inputmode", "none");
                        }
                        if (displayLabel) {
                            // input이 비어있거나 변경 전인 경우 기존 표시 라벨 주입
                            if (!input.value || input.value === String(rawVal)) {
                                input.value = displayLabel;
                            }
                            input.placeholder = displayLabel;
                        }
                        input.setAttribute("data-original-val", (rawVal !== undefined && rawVal !== null) ? String(rawVal) : "");
                        input.setAttribute("data-original-label", displayLabel || "");
                    }

                    // 셀 우측에 작은 드롭다운 화살표(▼) 표시
                    if (!cellEl.querySelector(".aams-dddw-arrow")) {
                        const arrow = document.createElement("span");
                        arrow.className = "aams-dddw-arrow";
                        arrow.innerHTML = "&#9660;";
                        cellEl.appendChild(arrow);
                    }

                    // 드롭다운 팝업 리스트(.tabulator-edit-list) 열릴 때 기존 값 항목 active 하이라이트 & 스크롤 안착
                    const editLists = document.querySelectorAll(".tabulator-edit-list");
                    editLists.forEach(function(listEl) {
                        if (listEl && listEl.style.display !== 'none') {
                            const items = listEl.querySelectorAll(".tabulator-edit-list-item");
                            let matchedItem = null;
                            items.forEach(function(item) {
                                const itemText = (item.textContent || '').trim();
                                const itemVal = item.dataset.value;
                                if (itemVal != null && rawVal != null && String(itemVal).trim() === String(rawVal).trim()) {
                                    matchedItem = item;
                                } else if (displayLabel && (itemText === displayLabel || itemText.includes(displayLabel))) {
                                    if (!matchedItem) matchedItem = item;
                                }
                            });

                            if (matchedItem) {
                                items.forEach(it => it.classList.remove("active"));
                                matchedItem.classList.add("active");
                                try {
                                    if (isMobilePreserve) {
                                        listEl.scrollTop = Math.max(0, matchedItem.offsetTop - (listEl.clientHeight / 2) + (matchedItem.offsetHeight / 2));
                                    } else {
                                        matchedItem.scrollIntoView({ block: "nearest" });
                                    }
                                } catch(e) {}
                            }
                        }
                    });
                } else if (input) {
                    // DDDW/list 외 일반/숫자 입력 에디터: 최초 진입 시 값 자동 selected 처리
                    if (!input._aamsAutoSelectBound) {
                        input._aamsAutoSelectBound = true;
                        const markTyped = function() { input._aamsUserTyped = true; };
                        input.addEventListener("keydown", markTyped, { once: true });
                        input.addEventListener("input", markTyped, { once: true });
                    }
                    if (!input._aamsUserTyped && !input._aamsInitialSelected) {
                        if (typeof window.aamsSelectInputContents === 'function' && window.aamsSelectInputContents(input)) {
                            input._aamsInitialSelected = true;
                        }
                    }
                }
            }

            // Tabulator의 에디터 DOM 생성 시점에 맞춰 즉시 + 지연(15ms, 45ms) 다중 실행으로 누락 방지
            applyDropdownPreservation();
            setTimeout(applyDropdownPreservation, 15);
            setTimeout(applyDropdownPreservation, 45);
        });

        table.on("cellEdited", function(cell) {
            if (cell && typeof cell.getElement === 'function') {
                const cellEl = cell.getElement();
                if (cellEl) {
                    const arrow = cellEl.querySelector(".aams-dddw-arrow");
                    if (arrow) arrow.remove();
                    AamsFocusManager.markActive(table, null, cell.getField(), cell.getRow());
                }
            }
        });

        table.on("cellEditCancelled", function(cell) {
            if (cell && typeof cell.getElement === 'function') {
                const cellEl = cell.getElement();
                if (cellEl) {
                    const arrow = cellEl.querySelector(".aams-dddw-arrow");
                    if (arrow) arrow.remove();
                    AamsFocusManager.markActive(table, null, cell.getField(), cell.getRow());
                }
            }
        });

        // 3. Tabulator standard rowClick fallback (avoids duplicate execution while guaranteeing selection)
        table.on("rowClick", function(e, row) {
            if (Date.now() - lastScrollTime < 400) {
                return;
            }
            // Even if callback was dispatched recently via pointerdown capture,
            // ensure the row remains visually selected in case Tabulator's native click handler deselected it.
            if (row && typeof row.isSelected === 'function' && !row.isSelected()) {
                if (typeof table.deselectRow === 'function') table.deselectRow();
                if (typeof row.select === 'function') row.select();
            }

            if (table._aamsLastDispatchedRow === row && Date.now() - (table._aamsLastDispatchedTime || 0) < 200) {
                return;
            }
            if (row) doSelect(row, false, e);
        });

    let pendingRowSelection;
    // 4. Reset lastSelectedRow and auto select first row on data load
        // [AAMS 표준 rowfocus 2대 정책]
        // 1. reportViewer가 있는 경우:
        //    1-1. 모바일 환경(<= 876px): 어디든 rowfocus를 강제하지 않음 (모달 팝업 자동 오픈 방지)
        //    1-2. PC/태블릿 환경(> 876px): 조회 또는 새로고침 시 모든 그리드는 첫 번째 행 rowfocus
        // 2. reportViewer가 없는 경우:
        //    - PC, 태블릿, 모바일 모든 환경에서 조회 또는 새로고침 시 모든 그리드는 첫 번째 행 rowfocus
        table.on("dataLoaded", function(data) {
        clearTimeout(pendingRowSelection);
            lastSelectedRow = null;
            lastSelectedRowKey = null;
            table._aamsDataLoadedAt = Date.now();
            const isMobile = window.matchMedia('(max-width: 876px)').matches 
                || window.innerWidth <= 876 
                || (table.element && table.element.clientWidth > 0 && table.element.clientWidth <= 876);

            const hasReport = detectHasReportViewer();
            const shouldAutoFocus = hasReport ? !isMobile : true;

            if (options.autoSelectFirst !== false && shouldAutoFocus) {
                if (Array.isArray(data) && data.length > 0) {
                    pendingRowSelection = setTimeout(() => {
                        // PB is_find 또는 사용자가 이미 선택한 행을 첫 행으로 덮어쓰지 않는다.
                        if (window.AamsFundSync?.isFindWindow(table) && table.getSelectedRows?.().length) return;
                        const rows = table.getRows();
                        if (rows && rows.length > 0) {
                            const fundSync = window.AamsFundSync;
                            const resolved = fundSync ? fundSync.resolveAutoSelectRow(table) : null;
                            const targetRow = (resolved && resolved.row) ? resolved.row : rows[0];

                            if (fundSync && resolved && resolved.isFundMaster) {
                                fundSync.runWithoutWrite(() => {
                                    doSelect(targetRow, true);
                                    focusRow(targetRow);
                                });
                                table._aamsLastSyncedVersion = fundSync.getVersion();
                                table._aamsLastSyncedFundCd = fundSync.getFundCd();
                            } else {
                                doSelect(targetRow, true);
                                focusRow(targetRow);
                            }

                            // [Master-Detail Focus Preservation]
                            // 서브 그리드 데이터 로드 후 상위 마스터 그리드의 클릭 셀 포커스 복원
                            if (AamsFocusManager.activeGrid && AamsFocusManager.activeGrid !== table) {
                                AamsFocusManager.restoreFocus();
                            }
                        }
                    }, 80);
                }
            } else if (options.autoSelectFirst !== false && hasReport && isMobile &&
                       !window.AamsFundSync?.isFindWindow(table)) {
                // autoSelectFirst가 false인 화면은 직접 복원한 행 선택을 유지한다.
                // reportViewer가 있는 화면의 모바일 환경: 조회 후 첫 번째 행으로 focus/select 자동 이동 방지
                pendingRowSelection = setTimeout(() => {
                    if (typeof table.deselectRow === 'function') {
                        table.deselectRow();
                    }
                }, 50);
            }

            // 5. 마스터 그리드 조회 완료 시 버튼 상태 동기화 (조회 버튼 비활성화, 나머지 권한 보유 버튼 활성화)
            if (options.isMaster !== false) {
                // 초기 그리드 생성(빈 배열) 시의 오작동 방지: 실제 데이터가 1건 이상 로드된 경우에만 동기화
                if (Array.isArray(data) && data.length > 0) {
                    const pane = table.element ? (table.element.closest('.tab-pane') || table.element.closest('.view-container')) : null;
                    if (pane && window.ButtonRole && typeof window.ButtonRole.setSearchState === 'function') {
                        if (pane._isClearingTabulator !== true) {
                            window.ButtonRole.setSearchState(pane, true);
                        }
                    }
                }
            }
        });

        // 6. 단일 행 선택 모드(selectable: 1 / selectableRows: 1) 전역 다중 선택 방지 안전망
        // 실시간 검색 필터링(setFilter), 필터 해제(clearFilter), 외부 row.select() 호출 등으로 인해
        // 2개 이상의 행이 동시에 selected 상태로 남는 현상을 원천 차단
        let isEnforcingSingleSelect = false;
        function enforceSingleSelection(preferredRow) {
            if (isEnforcingSingleSelect) return;
            const isSingle = (table.options.selectableRows === 1 || table.options.selectable === 1);
            if (!isSingle) return;

            try {
                isEnforcingSingleSelect = true;
                const selected = (typeof table.getSelectedRows === 'function') ? table.getSelectedRows() : [];
                if (selected && selected.length > 1) {
                    const targetKeep = (preferredRow && selected.includes(preferredRow))
                        ? preferredRow
                        : selected[selected.length - 1]; // 가장 최근 선택 행 유지
                    selected.forEach(r => {
                        if (r !== targetKeep && typeof r.deselect === 'function') {
                            r.deselect();
                        }
                    });
                }
            } catch (e) {
                console.warn("[AAMS RowSelection] Error enforcing single selection:", e);
            } finally {
                isEnforcingSingleSelect = false;
            }
        }

        table.on("rowSelected", function(row) {
            enforceSingleSelection(row);
        });

        table.on("dataFiltered", function(filters, rows) {
            enforceSingleSelection();
        });

        table.on("rowSelectionChanged", function(data, rows) {
            const isSingle = (table.options.selectableRows === 1 || table.options.selectable === 1);
            if (isSingle && rows && rows.length > 1) {
                enforceSingleSelection(rows[rows.length - 1]);
            }
        });
    }

    if (table.element) {
        initListeners();
    } else {
        table.on("tableBuilt", initListeners);
    }

    table._aamsRowSelectionHelper = {
        selectRow: doSelect,
        focusRow: focusRow,
        focusFirstRow: function() {
            const rows = table.getRows();
            if (rows && rows.length > 0) {
                doSelect(rows[0]);
                focusRow(rows[0]);
            }
        },
        resetRow: function() { 
            lastSelectedRow = null; 
            if (typeof table.deselectRow === 'function') table.deselectRow();
        },
        getLastSelectedRow: function() { return lastSelectedRow; },
        hasReportViewer: function() { return detectHasReportViewer(); }
    };

    return table._aamsRowSelectionHelper;
}

/**
 * Auto-select helper for editable text/number inputs and textareas.
 * Skips disabled, readOnly, list/DDDW editors, and elements with `.aams-no-auto-select`.
 */
function isAamsAutoSelectableInput(el) {
    if (!el || el.disabled || el.readOnly) return false;
    if (el.classList && el.classList.contains('aams-no-auto-select')) return false;
    if (el.getAttribute && el.getAttribute('data-aams-list-editor') === '1') return false;
    const tag = (el.tagName || '').toUpperCase();
    if (tag === 'TEXTAREA') return true;
    if (tag !== 'INPUT') return false;
    const type = (el.getAttribute('type') || el.type || 'text').toLowerCase();
    return (
        type === 'text' ||
        type === 'number' ||
        type === 'search' ||
        type === 'tel' ||
        type === 'email' ||
        type === 'url'
    );
}
window.isAamsAutoSelectableInput = isAamsAutoSelectableInput;

function aamsSelectInputContents(el) {
    if (!isAamsAutoSelectableInput(el)) return false;
    if (el.value === undefined || el.value === null || String(el.value) === '') return false;
    try {
        if (typeof el.select === 'function') {
            el.select();
            return true;
        }
    } catch (err) {}
    return false;
}
window.aamsSelectInputContents = aamsSelectInputContents;

function isAamsListEditorColumn(cell) {
    try {
        const col = (cell && typeof cell.getColumn === 'function') ? cell.getColumn() : null;
        const colDef = (col && typeof col.getDefinition === 'function') ? col.getDefinition() : null;
        if (!colDef) return false;
        return !!(
            colDef.editor === 'list' ||
            (typeof colDef.editor === 'string' && colDef.editor.includes('list')) ||
            (colDef.editorParams && typeof colDef.editorParams === 'object' && (colDef.editorParams.values || colDef.editorParams.valuesLookup))
        );
    } catch (err) {
        return false;
    }
}

(function initAamsAutoSelectInputs() {
    if (typeof window === 'undefined' || typeof document === 'undefined') return;
    if (window._aamsAutoSelectInitialized) return;
    window._aamsAutoSelectInitialized = true;

    let pendingPointerEl = null;
    let pendingMouseUpEl = null;
    let isPointerDown = false;
    let clearPendingTimer = null;

    function shouldSkipGlobalAutoSelect(el) {
        if (!isAamsAutoSelectableInput(el)) return true;
        // 편집 셀은 focusin에서 별도로 처리한다.
        if (el.closest && el.closest('.tabulator-cell.tabulator-editing')) return true;
        if (el.closest && el.closest('.tabulator-edit-list')) return true;
        return false;
    }

    document.addEventListener('pointerdown', function(e) {
        isPointerDown = true;
        const target = e.target;
        if (shouldSkipGlobalAutoSelect(target)) {
            pendingPointerEl = null;
            return;
        }
        pendingPointerEl = target;
        if (clearPendingTimer) clearTimeout(clearPendingTimer);
        clearPendingTimer = setTimeout(function() {
            pendingPointerEl = null;
        }, 500);
    }, true);

    document.addEventListener('pointerup', function() {
        isPointerDown = false;
    }, true);

    document.addEventListener('pointercancel', function() {
        isPointerDown = false;
        pendingPointerEl = null;
        pendingMouseUpEl = null;
    }, true);

    document.addEventListener('focusin', function(e) {
        const target = e.target;
        if (target && target.closest && target.closest('.tabulator-cell.tabulator-editing')) {
            pendingMouseUpEl = null;
            if (!target._aamsUserTyped && !target.closest('.tabulator-edit-list') &&
                aamsSelectInputContents(target)) {
                target._aamsInitialSelected = true;
                if (isPointerDown) pendingMouseUpEl = target;
            }
            return;
        }
        if (shouldSkipGlobalAutoSelect(target)) {
            pendingMouseUpEl = null;
            return;
        }
        const selected = aamsSelectInputContents(target);
        if (selected && pendingPointerEl === target) {
            pendingMouseUpEl = target;
            pendingPointerEl = null;
        } else {
            pendingMouseUpEl = null;
        }
    }, true);

    document.addEventListener('mouseup', function(e) {
        if (pendingMouseUpEl) {
            if (e.target === pendingMouseUpEl && document.activeElement === pendingMouseUpEl &&
                !pendingMouseUpEl._aamsUserTyped &&
                (pendingMouseUpEl.selectionStart == null ||
                 pendingMouseUpEl.selectionStart === pendingMouseUpEl.selectionEnd)) {
                e.preventDefault();
                aamsSelectInputContents(pendingMouseUpEl);
            }
            pendingMouseUpEl = null;
        }
    }, true);

    document.addEventListener('focusout', function(e) {
        if (pendingMouseUpEl === e.target) {
            pendingMouseUpEl = null;
        }
    }, true);
})();

/**
 * Safe Cell Edit Invoker: Ensures row selection before opening cell editor
 * Can be directly assigned to column's cellClick handler:
 * { ... cellClick: aamsCellEdit }
 */
function aamsCellEdit(e, cell) {
    if (!cell) return;
    let table = null;
    let useNativeMobileEdit = false;
    try {
        table = cell.getTable();
        const row = cell.getRow();
        useNativeMobileEdit = !!(table
            && table._aamsPreserveEditorFocusOnMobile !== false
            && window.matchMedia
            && window.matchMedia('(max-width: 876px)').matches);
        if (window.isAamsSummaryRow && window.isAamsSummaryRow(row)) {
            if (e && typeof e.stopPropagation === 'function') e.stopPropagation();
            return;
        }
        const isPastDateLocked = !!(window.AamsPastDateLock
            && typeof window.AamsPastDateLock.isPaneLocked === 'function'
            && window.AamsPastDateLock.isPaneLocked(table && table.element));
        if (isPastDateLocked) {
            if (row && typeof row.select === 'function' && !row.isSelected()) {
                if (table && typeof table.deselectRow === 'function') {
                    table.deselectRow();
                }
                row.select();
            }
            return;
        }
        const cellEl = (typeof cell.getElement === 'function') ? cell.getElement() : null;

        if (row && typeof row.select === 'function' && !row.isSelected()) {
            if (table && typeof table.deselectRow === 'function') {
                table.deselectRow();
            }
            row.select();

            // Tabulator가 현재 click 이벤트 안에서 input을 생성하고 포커스한다.
            // 모바일에서 이를 setTimeout으로 다시 호출하면 사용자 제스처가 끊겨
            // 가상 키보드가 열리지 않거나 생성 직후 포커스가 해제될 수 있다.
            if (useNativeMobileEdit) {
                return;
            }

            // 행 선택 변경에 따른 DOM 갱신 및 마우스 이벤트 버블링 완료 후 에디터 안전 진입
            setTimeout(function() {
                try {
                    if (typeof cell.edit === 'function') {
                        cell.edit();
                        if (cellEl) {
                            const input = cellEl.querySelector("input, textarea, select");
                            if (input) {
                                AamsFocusManager.markActive(table, null, cell.getField(), row, input);
                                input.focus();
                                if (!isAamsListEditorColumn(cell) && !input._aamsUserTyped) {
                                    aamsSelectInputContents(input);
                                }
                            }
                        }
                    }
                } catch(err) {}
            }, 30);
            return;
        }
    } catch(err) {}

    // 위와 동일하게, 모바일은 Tabulator의 원래 click 편집 흐름에 맡긴다.
    if (useNativeMobileEdit) {
        return;
    }

    if (typeof cell.edit === 'function') {
        cell.edit();
        try {
            const cellEl = (typeof cell.getElement === 'function') ? cell.getElement() : null;
            if (cellEl) {
                const input = cellEl.querySelector("input, textarea, select");
                if (input) {
                    const table = cell.getTable();
                    const row = cell.getRow();
                    AamsFocusManager.markActive(table, null, cell.getField(), row, input);
                    input.focus();
                    if (!isAamsListEditorColumn(cell) && !input._aamsUserTyped) {
                        aamsSelectInputContents(input);
                    }
                }
            }
        } catch(e) {}
    }
}

/**
 * AAMS Global Tabulator Row Selection Auto-Patch
 * Automatically wraps window.Tabulator so that ALL grids in ALL screens
 * inherit the capturing row selection engine without requiring manual setup.
 */
(function initAamsGlobalTabulator() {
    if (typeof window === 'undefined') return;

    function processColumnsHeaderCss(columns) {
        if (!Array.isArray(columns)) return;
        columns.forEach(col => {
            if (!col) return;
            if (col.headerCssClass) {
                const current = col.cssClass || '';
                const classes = current.split(' ').filter(Boolean);
                col.headerCssClass.split(' ').filter(Boolean).forEach(cls => {
                    if (!classes.includes(cls)) {
                        classes.push(cls);
                    }
                });
                col.cssClass = classes.join(' ');
                // Tabulator v6 유효성 검사 에러(Invalid column definition option: headerCssClass) 방지
                delete col.headerCssClass;
            }
            if (col.columns && Array.isArray(col.columns)) {
                processColumnsHeaderCss(col.columns);
            }
        });
    }

    function buildCodeAddonCell(opts) {
        const wrap = document.createElement('div');
        wrap.className = 'aams-code-cell';

        const span = document.createElement('span');
        span.className = 'aams-code-text';
        const content = opts.content;
        if (content && (content.nodeType === 1 || content.nodeType === 3)) {
            span.appendChild(content);
        } else if (opts.isHtml) {
            span.innerHTML = content !== undefined && content !== null ? String(content) : '';
        } else {
            span.textContent = content !== undefined && content !== null ? String(content) : '';
        }

        const addonType = opts.addonType === 'cal' ? 'cal' : 'search';
        const isDisabled = !!opts.isDisabled;
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = 'aams-code-btn ' + (addonType === 'cal' ? 'btn-cal' : 'btn-search') + (isDisabled ? ' disabled' : '');
        btn.title = opts.title || (addonType === 'cal' ? '날짜 선택' : '코드 검색');
        if (isDisabled) btn.disabled = true;
        btn.innerHTML = addonType === 'cal'
            ? '<i class="fa-regular fa-calendar-days"></i>'
            : '<i class="fa-solid fa-magnifying-glass"></i>';
        btn.addEventListener('click', function(e) {
            e.stopPropagation();
            if (isDisabled) return;
            if (typeof opts.onClick === 'function') {
                opts.onClick(e, opts.cell);
            }
        });
        btn.addEventListener('dblclick', function(e) {
            e.stopPropagation();
        });

        wrap.appendChild(span);
        wrap.appendChild(btn);
        return wrap;
    }

    window.aamsCodeSearchFormatter = function(cell, formatterParams) {
        const colDef = cell && typeof cell.getColumn === 'function' ? cell.getColumn().getDefinition() : {};
        const params = formatterParams || {};
        const onClick = params.onClick || colDef._openSearch;
        const title = params.title || colDef._searchTitle || '코드 검색';
        const isDisabled = typeof params.isDisabled === 'function'
            ? params.isDisabled(cell)
            : (typeof colDef._isSearchDisabled === 'function' ? colDef._isSearchDisabled(cell) : false);
        const raw = cell ? cell.getValue() : '';
        return buildCodeAddonCell({
            cell: cell,
            content: raw !== undefined && raw !== null ? String(raw) : '',
            isHtml: false,
            addonType: params.addonType || 'search',
            title: title,
            isDisabled: isDisabled,
            onClick: onClick
        });
    };

    window.aamsDatePickerFormatter = function(cell, formatterParams) {
        const rowData = cell && typeof cell.getRow === 'function' ? cell.getRow().getData() : null;
        if (rowData && rowData.isSummaryRow) return '';
        const colDef = cell && typeof cell.getColumn === 'function' ? cell.getColumn().getDefinition() : {};
        const params = formatterParams || {};
        const onClick = params.onClick || colDef._openCalendar;
        const title = params.title || colDef._calTitle || '날짜 선택';
        const isDisabled = typeof params.isDisabled === 'function'
            ? params.isDisabled(cell)
            : (typeof colDef._isCalDisabled === 'function' ? colDef._isCalDisabled(cell) : false);
        const raw = cell ? cell.getValue() : '';
        const displayVal = typeof params.formatText === 'function'
            ? params.formatText(raw, cell)
            : (typeof colDef._formatDate === 'function'
                ? colDef._formatDate(raw, cell)
                : (typeof window.formatDateVal === 'function' ? window.formatDateVal(raw) : (raw != null ? String(raw) : '')));
        return buildCodeAddonCell({
            cell: cell,
            content: displayVal,
            isHtml: false,
            addonType: 'cal',
            title: title,
            isDisabled: isDisabled,
            onClick: onClick
        });
    };

    let aamsRadioSeq = 0;
    window.aamsRadioGroupFormatter = function(cell, formatterParams) {
        const colDef = cell && typeof cell.getColumn === 'function' ? cell.getColumn().getDefinition() : {};
        const params = formatterParams || {};
        const options = params.options || colDef._radioOptions || [];
        const field = colDef.field;
        const current = cell && cell.getValue() != null ? String(cell.getValue()).trim().toUpperCase() : '';
        const radioName = 'aams_radio_' + (++aamsRadioSeq);

        const wrap = document.createElement('div');
        wrap.className = 'aams-radio-group';

        options.forEach(function(opt) {
            const label = document.createElement('label');
            label.className = 'aams-radio-item';
            label.addEventListener('click', function(e) { e.stopPropagation(); });

            const radio = document.createElement('input');
            radio.type = 'radio';
            radio.name = radioName;
            radio.value = String(opt.value);
            radio.checked = (current === String(opt.value).trim().toUpperCase());
            radio.addEventListener('change', function(e) {
                e.stopPropagation();
                const row = cell.getRow();
                const d = row.getData();
                if (typeof params.onChange === 'function') {
                    params.onChange(opt.value, cell, row);
                    return;
                }
                if (typeof colDef._onRadioChange === 'function') {
                    colDef._onRadioChange(opt.value, cell, row);
                    return;
                }
                if (!field) return;
                if (String(d[field] ?? '').trim().toUpperCase() === String(opt.value).trim().toUpperCase()) return;
                const patch = { isUpdated: !d.isNew, rowStatus: d.isNew ? 'C' : 'U' };
                patch[field] = opt.value;
                row.update(patch);
            });

            const span = document.createElement('span');
            span.textContent = opt.label != null ? String(opt.label) : String(opt.value);

            label.appendChild(radio);
            label.appendChild(span);
            wrap.appendChild(label);
        });

        return wrap;
    };

    window.aamsBuildLabelMap = function(items) {
        const map = {};
        (items || []).forEach(function(item) {
            const v = item.value != null ? String(item.value) : (item.code != null ? String(item.code) : '');
            map[v] = item.label != null ? String(item.label) : (item.name != null ? String(item.name) : v);
        });
        return map;
    };

    window.aamsDddw1ColFormatter = function(title) {
        if (typeof window.f_dddwctl === 'function' && typeof window.f_dddwctl.get1ColItemFormatter === 'function') {
            return window.f_dddwctl.get1ColItemFormatter(title);
        }
        return undefined;
    };

    window.aamsDddw2ColFormatter = function(codeTitle, nameTitle) {
        if (typeof window.f_dddwctl === 'function' && typeof window.f_dddwctl.get2ColItemFormatter === 'function') {
            return window.f_dddwctl.get2ColItemFormatter(codeTitle, nameTitle);
        }
        return undefined;
    };

    function parseAddonMeta(addonRes, addonType) {
        const hasAddon = !!(addonRes && (typeof addonRes !== 'string' || addonRes.trim() !== ''));
        let isDisabled = !hasAddon;
        let btnTitle = addonType === 'cal' ? '날짜 선택' : '코드 검색';
        if (hasAddon) {
            if (typeof addonRes === 'string') {
                isDisabled = /\bdisabled\b/i.test(addonRes);
                const titleMatch = addonRes.match(/title=["']([^"']*)["']/i);
                if (titleMatch && titleMatch[1]) btnTitle = titleMatch[1];
            } else if (addonRes && addonRes.nodeType === 1) {
                isDisabled = addonRes.disabled || addonRes.classList.contains('disabled');
                if (addonRes.title) btnTitle = addonRes.title;
            }
        }
        return { hasAddon: hasAddon, isDisabled: isDisabled, btnTitle: btnTitle };
    }

    const boundSearchDblClickCols = new WeakSet();

    function attachSearchDblClick(col, openFn, isDisabledFn) {
        if (!col || typeof openFn !== 'function' || boundSearchDblClickCols.has(col)) return;
        boundSearchDblClickCols.add(col);
        const origDblClick = col.cellDblClick;
        col.cellDblClick = function(e, cell) {
            if (typeof origDblClick === 'function') {
                origDblClick.call(this, e, cell);
                return;
            }
            if (typeof isDisabledFn === 'function' && isDisabledFn(cell)) {
                return;
            }
            try {
                const cellEl = cell && typeof cell.getElement === 'function' ? cell.getElement() : null;
                if (cell && typeof cell.cancelEdit === 'function' && cellEl && cellEl.classList.contains('tabulator-editing')) {
                    cell.cancelEdit();
                }
            } catch (err) {}
            openFn(e, cell);
        };
    }

    // Tabulator v6 유효성 검사 경고(Invalid column definition option) 방지를 위해 커스텀 _* 옵션을 formatterParams로 이관 후 제거
    function sanitizeCustomAddonProps(col) {
        if (!col) return;
        const extra = {};
        let hasExtra = false;

        if (col._openSearch !== undefined) { extra.onClick = col._openSearch; hasExtra = true; delete col._openSearch; }
        if (col._searchTitle !== undefined) { extra.title = col._searchTitle; hasExtra = true; delete col._searchTitle; }
        if (col._isSearchDisabled !== undefined) { extra.isDisabled = col._isSearchDisabled; hasExtra = true; delete col._isSearchDisabled; }
        if (col._openCalendar !== undefined) { extra.onClick = col._openCalendar; hasExtra = true; delete col._openCalendar; }
        if (col._calTitle !== undefined) { extra.title = col._calTitle; hasExtra = true; delete col._calTitle; }
        if (col._isCalDisabled !== undefined) { extra.isDisabled = col._isCalDisabled; hasExtra = true; delete col._isCalDisabled; }
        if (col._formatDate !== undefined) { extra.formatText = col._formatDate; hasExtra = true; delete col._formatDate; }
        if (col._radioOptions !== undefined) { extra.options = col._radioOptions; hasExtra = true; delete col._radioOptions; }
        if (col._onRadioChange !== undefined) { extra.onChange = col._onRadioChange; hasExtra = true; delete col._onRadioChange; }
        if (col._aamsSearchDblClickBound !== undefined) { delete col._aamsSearchDblClickBound; }

        if (!hasExtra) return;

        const origParams = col.formatterParams;
        if (typeof origParams === 'function') {
            col.formatterParams = function(cell) {
                return Object.assign({}, extra, origParams(cell));
            };
        } else {
            col.formatterParams = Object.assign({}, extra, origParams || {});
        }
    }

    // 별도 검색/달력 버튼(p_xx, p_dd) 컬럼을 직전 컬럼 내부로 통합하여 일체형(.aams-code-cell)으로 렌더링
    function getAddonColumnType(col) {
        if (!col || col.editor || (Array.isArray(col.columns) && col.columns.length > 0)) return null;
        const cleanTitle = col.title ? String(col.title).replace(/<[^>]*>/g, '').trim() : '';
        if (cleanTitle !== '') return null;
        if (typeof col.width === 'number' && col.width > 45) return null;
        if (typeof col.formatter !== 'function') return null;
        const fnSrc = col.formatter.toString();
        if (fnSrc.includes('btn-cal') || fnSrc.includes('fa-calendar')) return 'cal';
        if (fnSrc.includes('btn-search') || fnSrc.includes('fa-magnifying-glass')) return 'search';
        return null;
    }

    function addDatePicker(col) {
        const isDate = col.editor === window.aamsDateEditor ||
            (col.editor === 'input' && /(?:ymd|Date)$/i.test(col.field || '') && !/update$/i.test(col.field));
        const original = col.formatter;
        if (!isDate || col.editable === false || original === window.aamsDatePickerFormatter ||
            original?._hasDatePicker || col._openCalendar) return;

        function canPick(cell) {
            const row = cell.getRow();
            if (row.getData()?.isSummaryRow || window.isAamsSummaryRow?.(row)) return false;
            const editable = col.editable;
            return typeof editable === 'function' ? !!editable(cell) : editable !== false;
        }

        function pick(e, cell) {
            if (!canPick(cell)) return;
            const anchorEl = cell.getElement();
            const value = String(cell.getValue() ?? '');
            const separator = col.editorParams?.separator;
            const format = separator === '.' ? 'dot' : separator === '-' ? 'dash' :
                col.editor === window.aamsDateEditor ? 'dash' :
                value.includes('.') ? 'dot' : /^\d{8}$/.test(value) ? 'raw' : 'dash';
            window.AamsCalendar.openDatePicker({
                anchorEl, initialYmd: value, format,
                onSelect(selected) {
                    if (anchorEl.isConnected && canPick(cell)) cell.setValue(selected);
                }
            });
        }

        col.formatter = function(cell, params, onRendered) {
            const content = typeof original === 'function'
                ? original.call(this, cell, params, onRendered) : cell.getValue();
            if (!canPick(cell) || content?.querySelector?.('.btn-cal, .fa-calendar, .fa-calendar-days') ||
                (typeof content === 'string' && /btn-cal|fa-calendar/.test(content))) return content;
            return buildCodeAddonCell({
                cell, content, isHtml: typeof original === 'function', addonType: 'cal', onClick: pick
            });
        };
        col.formatter._hasDatePicker = true;
        if (typeof col.width === 'number') col.width = Math.max(118, col.width);
    }

    function processColumnsMergeSearchAddon(columns) {
        if (!Array.isArray(columns)) return;
        for (let i = 0; i < columns.length; i++) {
            const col = columns[i];
            if (!col) continue;
            if (Array.isArray(col.columns)) {
                processColumnsMergeSearchAddon(col.columns);
            }
            if (col.formatter === window.aamsCodeSearchFormatter && typeof col._openSearch === 'function') {
                attachSearchDblClick(col, col._openSearch, col._isSearchDisabled);
            }
            const addonType = (i + 1 < columns.length) ? getAddonColumnType(columns[i + 1]) : null;
            if (addonType) {
                const prev = col;
                if (prev.formatter === 'rownum' || (!prev.field && !prev.title)) continue;
                const addonCol = columns[i + 1];
                const origFormatter = prev.formatter;
                const origCellEdited = prev.cellEdited;
                const addonFormatter = addonCol.formatter;
                const addonClick = addonCol.cellClick;

                if (typeof prev.width === 'number') {
                    prev.width = prev.width + 18;
                }
                if (typeof prev.minWidth === 'number') {
                    prev.minWidth = prev.minWidth + 18;
                }

                if (addonType === 'search' && typeof addonClick === 'function') {
                    prev.cellEdited = function(cell) {
                        if (typeof origCellEdited === 'function') {
                            origCellEdited.call(this, cell);
                        }
                        if (window.DynamicCodeSearch && typeof window.DynamicCodeSearch.resolveCodeForCell === 'function') {
                            window.DynamicCodeSearch.resolveCodeForCell(cell, function(ev, c) {
                                addonClick.call(addonCol, ev, c);
                            });
                        }
                    };
                    attachSearchDblClick(
                        prev,
                        function(ev, c) { addonClick.call(addonCol, ev, c); },
                        function(c) {
                            let res = '';
                            try { res = addonFormatter.call(prev, c, {}, function() {}); } catch (err) { res = ''; }
                            return parseAddonMeta(res, 'search').isDisabled;
                        }
                    );
                }

                prev.formatter = function(cell, formatterParams, onRendered) {
                    let origVal;
                    if (typeof origFormatter === 'function') {
                        origVal = origFormatter.call(this, cell, formatterParams, onRendered);
                    } else {
                        const raw = cell.getValue();
                        origVal = raw !== undefined && raw !== null ? String(raw) : '';
                    }

                    let addonRes = '';
                    try {
                        addonRes = addonFormatter.call(this, cell, {}, function() {});
                    } catch (err) {
                        addonRes = '';
                    }

                    const meta = parseAddonMeta(addonRes, addonType);
                    if (!meta.hasAddon) {
                        return origVal;
                    }

                    return buildCodeAddonCell({
                        cell: cell,
                        content: origVal,
                        isHtml: typeof origFormatter === 'function',
                        addonType: addonType,
                        title: meta.btnTitle,
                        isDisabled: meta.isDisabled,
                        onClick: function(e, c) {
                            if (typeof addonClick === 'function') {
                                addonClick.call(addonCol, e, c);
                            }
                        }
                    });
                };

                if (addonType === 'cal') prev.formatter._hasDatePicker = true;
                columns.splice(i + 1, 1);
            }
            sanitizeCustomAddonProps(col);
        }
    }

    // Tabulator editor: "list" (하드코딩 및 동적 DDDW) 타입 불일치 방지 및 기존 값 보존 정규화
    function processColumnsListEditor(columns) {
        if (!Array.isArray(columns)) return;
        columns.forEach(col => {
            if (!col) return;
            if (col.editor === "list" || (typeof col.editor === 'string' && col.editor.includes('list'))) {
                const rawParams = col.editorParams;
                col.editorParams = function(cell) {
                    let params = (typeof rawParams === 'function') ? rawParams(cell) : Object.assign({}, rawParams);
                    if (!params) params = {};

                    const cellVal = cell ? cell.getValue() : null;

                    // 1. values 배열인 경우 (하드코딩된 드롭다운: String vs Number 타입 불일치 완전 해결)
                    if (Array.isArray(params.values)) {
                        params.values = params.values.map(v => {
                            if (v == null) return v;
                            if (typeof v === 'object') {
                                const itemVal = (v.value !== undefined) ? v.value : (v.code !== undefined ? v.code : v.cd);
                                const itemLabel = (v.label !== undefined) ? v.label : (v.name !== undefined ? v.name : (v.dscr !== undefined ? v.dscr : String(itemVal)));
                                const isMatch = (cellVal !== undefined && cellVal !== null && String(itemVal).trim() === String(cellVal).trim());
                                return {
                                    label: itemLabel,
                                    value: isMatch ? cellVal : itemVal,
                                    code: isMatch ? cellVal : itemVal,
                                    name: itemLabel
                                };
                            }
                            const isMatch = (cellVal !== undefined && cellVal !== null && String(v).trim() === String(cellVal).trim());
                            return {
                                label: String(v),
                                value: isMatch ? cellVal : v
                            };
                        });
                    }

                    // 2. valuesLookup이 함수인 경우 (동적 DDDW 옵션)
                    if (typeof params.valuesLookup === 'function') {
                        const origLookup = params.valuesLookup;
                        params.valuesLookup = function(c, term) {
                            const result = origLookup(c, term);
                            if (Array.isArray(result)) {
                                return result.map(v => {
                                    if (v == null) return v;
                                    if (typeof v === 'object') {
                                        const itemVal = (v.value !== undefined) ? v.value : (v.code !== undefined ? v.code : v.cd);
                                        const itemLabel = (v.label !== undefined) ? v.label : (v.name !== undefined ? v.name : (v.dscr !== undefined ? v.dscr : String(itemVal)));
                                        const isMatch = (cellVal !== undefined && cellVal !== null && String(itemVal).trim() === String(cellVal).trim());
                                        return {
                                            label: itemLabel,
                                            value: isMatch ? cellVal : itemVal,
                                            code: isMatch ? cellVal : itemVal,
                                            name: itemLabel
                                        };
                                    }
                                    const isMatch = (cellVal !== undefined && cellVal !== null && String(v).trim() === String(cellVal).trim());
                                    return {
                                        label: String(v),
                                        value: isMatch ? cellVal : v
                                    };
                                });
                            }
                            return result;
                        };
                    }

                    // 자동완성 억제 & 빈칸 방지 기본 옵션 적용
                    if (params.autocomplete === undefined) params.autocomplete = false;
                    if (params.clearable === undefined) params.clearable = false;

                    return params;
                };
            }

            if (col.columns && Array.isArray(col.columns)) {
                processColumnsListEditor(col.columns);
            }
        });
    }

    // Tabulator 편집기(number/input/textarea/date/time/datetime) 진입 시 자동 전체 선택(selectContents) 기본 활성화
    function processColumnsSelectContents(columns) {
        if (!Array.isArray(columns)) return;
        columns.forEach(col => {
            if (!col) return;
            const ed = col.editor;
            const isTextOrNumberEditor = (
                ed === "input" ||
                ed === "number" ||
                ed === "textarea" ||
                ed === "date" ||
                ed === "time" ||
                ed === "datetime"
            );
            const isDynamicEditorFn = (typeof ed === "function" && ed !== window.aamsDateEditor);
            const isListLike = (
                ed === "list" ||
                (typeof ed === "string" && ed.includes("list")) ||
                (col.editorParams && typeof col.editorParams === "object" && (col.editorParams.values || col.editorParams.valuesLookup))
            );
            if ((isTextOrNumberEditor || isDynamicEditorFn) && !isListLike) {
                const rawParams = col.editorParams;
                if (typeof rawParams === "function") {
                    if (!rawParams._aamsSelectContentsWrapped) {
                        const wrapped = function(cell) {
                            const params = rawParams.call(this, cell);
                            const out = (params && typeof params === "object") ? Object.assign({}, params) : {};
                            if (out.selectContents === undefined && !out.values && !out.valuesLookup) {
                                out.selectContents = true;
                            }
                            return out;
                        };
                        wrapped._aamsSelectContentsWrapped = true;
                        col.editorParams = wrapped;
                    }
                } else {
                    const out = (rawParams && typeof rawParams === "object") ? Object.assign({}, rawParams) : {};
                    if (out.selectContents === undefined) {
                        out.selectContents = true;
                    }
                    col.editorParams = out;
                }
            }
            if (col.columns && Array.isArray(col.columns)) {
                processColumnsSelectContents(col.columns);
            }
        });
    }

    // No(시퀀스/순번) 및 컨트롤 컬럼(선택체크박스, 돋보기/달력 버튼 등) 판별 헬퍼
    function isSequenceOrControlColumn(col) {
        if (!col) return true;
        // 1. rownum 포매터 또는 필드
        if (col.formatter === "rownum" || col.field === "rownum" || col.field === "rowNum") return true;
        // 2. 타이틀이 No, No., NO, 순번, 순서 등 시퀀스 헤더인 경우
        if (col.title) {
            const cleanTitle = String(col.title).replace(/<[^>]*>/g, '').trim().toUpperCase();
            if (cleanTitle === "NO." || cleanTitle === "NO" || cleanTitle === "순번" || cleanTitle === "순서" || cleanTitle === "#") return true;
        }
        // 3. 필드명이 명시적 시퀀스이고 타이틀이 짧은 번호 컬럼인 경우
        if (col.field && (col.field === "seq" || col.field === "no" || col.field === "rowNo") && col.width && col.width <= 50) return true;

        // 4. 선택 체크박스 및 불리언 체크 컬럼 판별 (사용자 표준 규격: "no와 체크박스 유형을 제외")
        if (col.formatter === "rowSelection" || col.titleFormatter === "rowSelection" || col.formatter === "tickCross") return true;
        if (typeof col.formatter === 'function') {
            const fnStr = col.formatter.toString();
            if (fnStr.includes('type="checkbox"') || fnStr.includes("type='checkbox'") || fnStr.includes('checkbox') || fnStr.includes('rowSelection')) {
                return true;
            }
        }
        if (col.title) {
            const cleanTitle = String(col.title).replace(/<[^>]*>/g, '').trim().toUpperCase();
            if (['선택', '체크', '미사용', '삭제', 'USE', 'CHK', 'SELECT', 'SEL'].includes(cleanTitle)) {
                if (!col.width || col.width <= 75) return true;
            }
        }
        if (col.field) {
            const fld = String(col.field).toLowerCase();
            if (['chk', 'check', 'selected', 'ischeck', 'used'].includes(fld)) {
                if (!col.width || col.width <= 75) return true;
            }
        }

        // 5. 돋보기/달력/액션 버튼 add-on 컬럼
        if (typeof col.field === 'string') {
            if (col.field.startsWith('xx_btn_') || col.field.startsWith('p_dd_') || col.field.startsWith('btn_')) return true;
        }
        // 6. 필드가 없거나 빈 타이틀의 버튼용 컬럼
        if (!col.field || (col.title === "" && col.width && col.width <= 40)) return true;

        return false;
    }

    // 사용자 지정 가독성 향상 스타일(중복 숨김 & 그룹 구분선) 적용 대상 화면 화이트리스트 (21개 화면)
    const SUPPRESS_REPEATING_WHITELIST = [
        'W_JA990C',
        'W_JA010M3',
        'W_JA010J',
        'W_JA010Q',
        'W_JA010H1',
        'W_JA020K1',
        'W_JA010H',
        'W_JA010G',
        'W_JA010B',
        'W_JA032E_PUT',
        'W_JA032E_CALL',
        'W_JA032O',
        'W_JA032C',
        'W_JA050A',
        'W_JA032K',
        'W_JA032D',
        'W_API_PARAMS',
        'W_JA033A',
        'W_JA033B',
        'W_JA033C',
        'W_SZX0SE'
    ];

    /**
     * 그리드 컨테이너 및 옵션으로부터 현재 화면(Program ID)을 식별하고 화이트리스트 대상 여부 반환
     */
    function resolveTargetScreenForSuppressRepeating(container, options) {
        if (!options) options = {};

        // 1) options에 pgmId가 직접 명시된 경우
        const rawPgmId = options.pgmId || options.screenId || options.splitKey;
        const candidates = [];
        if (rawPgmId) candidates.push(String(rawPgmId));

        let el = null;
        if (typeof container === 'string') {
            try { el = document.querySelector(container); } catch (e) { el = null; }
        } else if (container && container.nodeType === 1) {
            el = container;
        }

        if (el) {
            if (el.getAttribute('data-pgm-id')) candidates.push(el.getAttribute('data-pgm-id'));
            if (el.getAttribute('data-split-key')) candidates.push(el.getAttribute('data-split-key'));
            if (el.id) candidates.push(el.id);
            if (el.className) candidates.push(el.className);

            if (typeof el.closest === 'function') {
                const pane = el.closest('.tab-pane, .view-container, [data-pgm-id], [data-split-key], [id^="tab-pane-"]');
                if (pane) {
                    if (pane.getAttribute('data-pgm-id')) candidates.push(pane.getAttribute('data-pgm-id'));
                    if (pane.getAttribute('data-split-key')) candidates.push(pane.getAttribute('data-split-key'));
                    if (pane.getAttribute('data-tab-key')) candidates.push(pane.getAttribute('data-tab-key'));
                    if (pane.id) candidates.push(pane.id);
                    if (pane.className) candidates.push(pane.className);

                    const splitEl = pane.querySelector('[data-split-key]');
                    if (splitEl && splitEl.getAttribute('data-split-key')) {
                        candidates.push(splitEl.getAttribute('data-split-key'));
                    }

                    // MDI tabManager 연동
                    if (pane.id && pane.id.startsWith('tab-pane-') && window.tabManager && Array.isArray(window.tabManager.openTabs)) {
                        const tabKey = pane.id.replace('tab-pane-', '');
                        const tabObj = window.tabManager.openTabs.find(t => t.tabKey === tabKey || t.pgmNo === tabKey || t.pgmId === tabKey);
                        if (tabObj) {
                            if (tabObj.pgmId) candidates.push(tabObj.pgmId);
                            if (tabObj.url) candidates.push(tabObj.url);
                        }
                    }
                }
            }
        }

        // 현재 브라우저 URL 경로도 후보에 추가
        if (typeof window !== 'undefined' && window.location && window.location.pathname) {
            candidates.push(window.location.pathname);
        }

        // 화이트리스트 키를 길이 역순(긴 이름 우선, 예: JA010H1 -> JA010H)으로 정렬하여 정확한 매칭 수행
        const sortedTargets = [...SUPPRESS_REPEATING_WHITELIST].sort((a, b) => b.length - a.length);

        for (const candidate of candidates) {
            if (!candidate || typeof candidate !== 'string') continue;
            const upper = candidate.toUpperCase().replace(/[^A-Z0-9_]/g, '_');

            for (const target of sortedTargets) {
                const coreKey = target.replace(/^W_/, '');
                // 'W_JA032E_PUT' 또는 'JA032E_PUT' 패턴 완전/부분 일치 검사
                if (upper.includes(target) || upper.includes(coreKey)) {
                    return target;
                }
            }
        }

        return null;
    }

    /**
     * 대상 그리드가 마스터 그리드(Master Grid)인지 판별
     * 사용자 요구사항: "지금까지 만들어진 내용은 amster-grid에만 적용되게끔 해줘"
     * 디테일, 서브, 인스펙터, 팝업 그리드는 배제하고 오직 마스터 그리드에만 연속 중복 숨김 및 그룹 구분선 적용
     */
    function isMasterGrid(container, options) {
        if (!options) options = {};

        // 1) 명시적 옵션이 선언되어 있는 경우 최우선 존중
        if (options.suppressRepeating === true || options.suppressDuplicates === true || options.isMasterGrid === true) {
            return true;
        }
        if (options.suppressRepeating === false || options.suppressDuplicates === false || options.isMasterGrid === false) {
            return false;
        }
        if (Array.isArray(options.suppressRepeatingColumns) || Array.isArray(options.suppressDuplicateColumns)) {
            return true;
        }

        // 2) 전역 자동 플래그가 false인 경우 마스터 그리드라도 자동 적용 안 함
        if (typeof window !== 'undefined' && window.AAMS_AUTO_SUPPRESS_REPEATING === false) {
            return false;
        }

        // 3) 컨테이너 엘리먼트 획득
        let el = null;
        if (typeof container === 'string') {
            try { el = document.querySelector(container); } catch (e) { el = null; }
        } else if (container && container.nodeType === 1) {
            el = container;
        }

        if (!el) {
            return false;
        }

        const id = (el.id || '').toLowerCase();
        const cls = (typeof el.className === 'string' ? el.className.toLowerCase() : '');

        // 4) 디테일, 서브, 인스펙터, 모달/팝업 그리드는 절대 마스터가 아니므로 즉시 배제
        const isDetailOrSub = id.includes('detail') || id.includes('sub') || id.includes('data') ||
                              id.includes('item') || id.includes('history') || id.includes('log') ||
                              id.includes('modal') || id.includes('popup') || id.includes('volat') ||
                              id.includes('updown') || id.includes('beta') || id.includes('day') ||
                              cls.includes('detail') || cls.includes('sub');

        if (isDetailOrSub) {
            return false;
        }

        if (typeof el.closest === 'function') {
            if (el.closest('.pane-bottom, .split-right, .pane-right, .detail-section, .modal, .popup, .tabulator-popup')) {
                return false;
            }
        }

        // 5) 마스터/리스트 명칭이 있거나 마스터 영역(master-section, pane-left, pane-top 등)에 속하는 경우
        if (id.includes('master') || id.includes('list') || id.includes('main') || cls.includes('master') || cls.includes('main')) {
            return true;
        }

        if (typeof el.closest === 'function') {
            if (el.closest('.master-section, .pane-left, .split-left, .pane-top, .split-top')) {
                return true;
            }
        }

        return false;
    }

    /**
     * 마스터 그리드 첫 번째 컬럼의 값(유형)이 바뀔 때 이전 그룹 마지막 행의 하단에 구분선 스타일 적용
     * 사용자 요구사항: "첫번째 컬럼에 대해서 유형이 바뀔때 이전 데이터유형의 하단부에 구분선을 만들어서 데이터가 다르단거를 보여줄 수 있어?"
     */
    function setupGroupSeparator(options, firstField) {
        if (!options || !firstField) return;
        if (options._isGroupSeparatorHooked) return;
        options._isGroupSeparatorHooked = true;

        const origRowFormatter = options.rowFormatter;
        options.rowFormatter = function(row) {
            if (typeof origRowFormatter === 'function') {
                origRowFormatter(row);
            }

            try {
                const curData = (typeof row.getData === 'function') ? row.getData() : null;
                const rowEl = (typeof row.getElement === 'function') ? row.getElement() : null;
                if (!curData || !rowEl) return;

                // 합계 행(isSummaryRow)이나 신규 입력 행(isNew)은 구분선 대상이 아님
                if (curData.isSummaryRow || curData.isNew) {
                    rowEl.classList.remove('aams-group-separator-row');
                    return;
                }

                let isGroupEnd = false;
                let nextRow = null;
                if (typeof row.getNextRow === 'function') {
                    nextRow = row.getNextRow();
                }

                if (nextRow) {
                    const nextData = (typeof nextRow.getData === 'function') ? nextRow.getData() : null;
                    if (nextData) {
                        if (nextData.isSummaryRow) {
                            // 다음 행이 합계 행이면 현재 행이 일반 데이터의 마지막 행
                            isGroupEnd = true;
                        } else {
                            const curVal = curData[firstField];
                            const nextVal = nextData[firstField];
                            const strCur = (curVal != null) ? String(curVal).trim() : '';
                            const strNext = (nextVal != null) ? String(nextVal).trim() : '';

                            // 첫 번째 컬럼의 값이 다르면 현재 행이 이전 그룹의 마지막 행!
                            if (strCur && strNext && strCur !== strNext) {
                                isGroupEnd = true;
                            }
                        }
                    }
                }

                if (isGroupEnd) {
                    rowEl.classList.add('aams-group-separator-row');
                } else {
                    rowEl.classList.remove('aams-group-separator-row');
                }
            } catch (e) {
                // 방어적 예외 처리
            }
        };
    }

    const appliedSuppressColumns = (typeof WeakSet !== 'undefined') ? new WeakSet() : { has: () => false, add: () => {} };

    /**
     * Tabulator v5/v6 컬럼 정의 유효성 검사 경고(Invalid column definition option) 방지를 위한
     * 커스텀 프로퍼티 정리 헬퍼 (headerCssClass와 동일한 규격)
     */
    function cleanupSuppressOptions(columns) {
        if (!Array.isArray(columns)) return;
        columns.forEach(col => {
            if (!col) return;
            delete col.suppressRepeating;
            delete col.suppressDuplicates;
            delete col.suppressDuplicate;
            delete col._isAamsSuppressApplied;
            if (col.columns && Array.isArray(col.columns)) {
                cleanupSuppressOptions(col.columns);
            }
        });
    }

    /**
     * Suppress Repeating Values (연속 중복값 숨김) 및 마스터 그리드 그룹 구분선 컬럼 전처리
     * [사용자 표준 규격]
     * 오직 지정된 21개 화면의 master-grid에 한하여 No.(시퀀스)와 체크박스 유형을 제외한
     * 첫 번째, 두 번째 컬럼에 대해 연속 중복값을 숨기고, 첫 번째 컬럼 유형 변경 시 하단 구분선을 표출합니다.
     * 그 외의 다른 모든 화면은 일반 그리드로 표출됩니다.
     */
    function processColumnsSuppressRepeating(columns, options, container) {
        if (!Array.isArray(columns) || columns.length === 0) return;

        // 1. 명시적 비활성화 옵션(suppressRepeating === false 등)이 있으면 정리 후 즉시 종료
        if (options && (options.suppressRepeating === false || options.suppressDuplicates === false || options.isMasterGrid === false)) {
            cleanupSuppressOptions(columns);
            return;
        }

        const isMaster = isMasterGrid(container, options);
        const specifiedCols = options && (options.suppressRepeatingColumns || options.suppressDuplicateColumns);

        // 2. 개발자가 명시적으로 컬럼 배열을 지정한 경우 최우선 적용
        if (Array.isArray(specifiedCols) && specifiedCols.length > 0) {
            columns.forEach((col, idx) => {
                if (!col) return;
                if (specifiedCols.includes(col.field) || specifiedCols.includes(idx) || specifiedCols.includes(idx + 1)) {
                    col.suppressRepeating = true;
                }
            });
        } else {
            // 3. 사용자 지정 표준 규격:
            // 오직 21개 지정 화면의 master-grid에 한해서만 자동 적용!
            // 그 외의 모든 화면은 자동으로 적용하지 않고 일반 표출 유지.
            const targetScreen = resolveTargetScreenForSuppressRepeating(container, options);
            if (!targetScreen || !isMaster) {
                // 화이트리스트 화면이 아니거나 디테일 그리드면 정리 후 종료
                cleanupSuppressOptions(columns);
                return;
            }

            if (targetScreen === 'W_SZX0SE') {
                // [W_SZX0SE (2, 3)] 특화: 대분류(seriesG1), 시리즈(seriesG2) 컬럼 (No와 미사용 체크박스 제외 1, 2번째)
                let count = 0;
                columns.forEach(col => {
                    if (!col) return;
                    if (col.field === 'seriesG1' || col.field === 'seriesG2') {
                        col.suppressRepeating = true;
                    } else if (isSequenceOrControlColumn(col)) {
                        // No.(0) 및 미사용 체크박스(1) 건너뜀
                    } else if (count < 2) {
                        col.suppressRepeating = true;
                        count++;
                    }
                });
            } else {
                // [일반 대상 화면]: No(시퀀스)와 체크박스 유형을 제외한 첫 번째, 두 번째 컬럼에 자동 적용 (정확히 2개 컬럼)
                let count = 0;
                columns.forEach(col => {
                    if (!col || count >= 2) return;
                    // No(시퀀스) 및 체크박스 유형 컬럼 제외
                    if (isSequenceOrControlColumn(col)) return;
                    col.suppressRepeating = true;
                    count++;
                });
            }
        }

        // 2. suppress 대상 필드 목록을 순서대로 수집 (계층 의존성 추적용)
        const suppressFields = [];
        columns.forEach(col => {
            if (!col || !col.field) return;
            if (col.suppressRepeating === true || col.suppressDuplicates === true || col.suppressDuplicate === true) {
                if (!suppressFields.includes(col.field)) {
                    suppressFields.push(col.field);
                }
            }
        });

        if (suppressFields.length === 0) {
            cleanupSuppressOptions(columns);
            return;
        }

        // 3. 첫 번째 컬럼 유형 변경 시 하단 구분선 적용 (마스터 그리드 한정)
        if (isMaster && suppressFields.length > 0) {
            setupGroupSeparator(options, suppressFields[0]);
        }

        // 4. 각 suppress 컬럼에 대해 계층형 중복 숨김 포매터 래핑
        columns.forEach(col => {
            if (!col || !col.field) return;
            const fieldIdx = suppressFields.indexOf(col.field);
            if (fieldIdx === -1) return;

            // 이미 AAMS Suppress 포매터가 래핑되어 있다면 중복 래핑 방지
            if (appliedSuppressColumns.has(col)) return;
            appliedSuppressColumns.add(col);

            const parentFields = suppressFields.slice(0, fieldIdx + 1);
            const origFormatter = col.formatter;

            col.formatter = function(cell, formatterParams, onRendered) {
                const row = cell.getRow();
                const curData = (typeof row.getData === 'function') ? row.getData() : null;

                // 합계 행(isSummaryRow)이나 신규 행(isNew)은 숨기지 않음
                if (curData && (curData.isSummaryRow || curData.isNew)) {
                    if (typeof origFormatter === 'function') {
                        return origFormatter(cell, formatterParams, onRendered);
                    }
                    return cell.getValue() != null ? cell.getValue() : "";
                }

                const prevRow = (typeof row.getPrevRow === 'function') ? row.getPrevRow() : null;
                if (prevRow) {
                    const prevData = (typeof prevRow.getData === 'function') ? prevRow.getData() : null;
                    if (prevData && !prevData.isSummaryRow) {
                        let isAllMatch = true;
                        for (let i = 0; i < parentFields.length; i++) {
                            const f = parentFields[i];
                            const curVal = curData ? curData[f] : undefined;
                            const prevVal = prevData[f];
                            const strCur = (curVal != null) ? String(curVal).trim() : '';
                            const strPrev = (prevVal != null) ? String(prevVal).trim() : '';
                            if (!strCur || strCur !== strPrev) {
                                isAllMatch = false;
                                break;
                            }
                        }
                        if (isAllMatch) {
                            return ""; // 상위 계층 포함 전체 일치 시 중복 숨김
                        }
                    }
                }

                if (typeof origFormatter === 'function') {
                    return origFormatter(cell, formatterParams, onRendered);
                }
                const rawVal = cell.getValue();
                return (rawVal != null) ? rawVal : "";
            };
        });

        // 5. Tabulator v5/v6 엔진으로 전달되기 전 비표준 커스텀 옵션 정리 (Invalid column definition option 경고 방지)
        cleanupSuppressOptions(columns);
    }

    /**
     * AAMS Tabulator 컬럼 고정 너비(Width) 보존 및 왜곡 방지 표준 (Zero-Stretch Standard)
     * 파워빌더 DataWindow(.srd) 메타데이터와 100% 일치하도록 각 컬럼의 지정된 width를 엄격히 준수하고,
     * 화면 해상도나 레이아웃 모드에 의해 특정 컬럼(예: 계좌명, 종목명 등)이 비정상적으로 과도하게 늘어나는 현상을 방지합니다.
     */
    function processColumnsFixedWidth(columns, options, resizeField) {
        if (!Array.isArray(columns) || columns.length === 0) return;

        columns.forEach(col => {
            if (!col) return;

            // 중첩 컬럼 그룹(Group Header)이 있는 경우 재귀 처리
            if (Array.isArray(col.columns) && col.columns.length > 0) {
                processColumnsFixedWidth(col.columns, options, resizeField);
                return;
            }

            if (resizeField && col.field === resizeField) {
                // Preserve the initial width until a positive remainder is available.
                col.width ??= col.minWidth;
                col.minWidth = 1;
                col.widthGrow = col.widthShrink = 0;
                return;
            }
            // 1. col.width가 명시적으로 지정된 경우 (숫자 또는 "120px" 등)
            if (col.width !== undefined && col.width !== null && col.width !== "") {
                // 어떤 레이아웃 모드에서도 잔여 가용 너비를 추가 배정받아 늘어나거나 줄어들지 않도록 고정
                if (col.widthGrow === undefined) {
                    col.widthGrow = 0;
                }
                if (col.widthShrink === undefined) {
                    col.widthShrink = 0;
                }
            } else if (col.minWidth !== undefined && col.minWidth !== null && col.minWidth !== "") {
                // 2. col.width는 없고 minWidth만 지정된 경우
                // (개발자가 고정 폭 의도로 minWidth만 적은 경우, 폭이 없는 컬럼이 잔여 공간을 모두 흡수해 1000px+ 늘어나는 사태 방지)
                col.width = col.minWidth;
                if (col.widthGrow === undefined) {
                    col.widthGrow = 0;
                }
                if (col.widthShrink === undefined) {
                    col.widthShrink = 0;
                }
            } else {
                // 3. col.width와 minWidth가 모두 누락된 주요 명칭/코드 계열 컬럼 기본 고정폭 보정
                const fieldName = (col.field || "").toLowerCase();
                if (fieldName === 'xxfundcd' || fieldName === 'fundnm' || fieldName === 'xxyjcd' || fieldName === 'xxkoscomcd' || fieldName === 'jmnm' || fieldName === 'xxjmnm') {
                    col.width = 250;
                    if (col.widthGrow === undefined) col.widthGrow = 0;
                    if (col.widthShrink === undefined) col.widthShrink = 0;
                }
            }
        });
    }


    function applyPatch() {
        if (!window.Tabulator || window.Tabulator._isAamsPatched) return;

        const OriginalTabulator = window.Tabulator;

        // PB fw_u_dwo.is_resize_column: scroll position must not affect the column's X.
        function bindResizeColumn(table, field) {
            if (!field) return;
            let frame, observer, destroyed = false;
            function fit() {
                frame = null;
                const holder = table.element.querySelector('.tabulator-tableholder');
                if (!holder || !holder.clientWidth) return;
                let remaining = holder.clientWidth;
                for (const col of table.getColumns()) {
                    if (!col.isVisible()) continue;
                    if (col.getField() === field) {
                        // Keep the previous width and allow horizontal scrolling when space runs out.
                        if (remaining > 0 && remaining !== col.getWidth()) col.setWidth(remaining);
                        return;
                    }
                    remaining -= col.getWidth();
                }
            }
            function schedule() {
                if (!destroyed && frame == null) frame = requestAnimationFrame(fit);
            }
            table.on('tableBuilt', () => {
                const holder = table.element.querySelector('.tabulator-tableholder');
                if (holder && window.ResizeObserver) {
                    observer = new ResizeObserver(schedule);
                    observer.observe(holder);
                } else {
                    window.addEventListener('resize', schedule);
                }
                schedule();
            });
            for (const event of ['renderComplete','columnResized','columnMoved','columnVisibilityChanged']) {
                table.on(event, schedule);
            }
            table.on('tableDestroyed', () => {
                destroyed = true;
                observer?.disconnect();
                window.removeEventListener('resize', schedule);
                if (frame != null) cancelAnimationFrame(frame);
            });
            return schedule;
        }

        // fw_n_style.of_setlist4*pointcolor: the first matching rule wins.
        function pointRules(source, kind) {
            if (!source) return [];
            const defaults = kind === 'row'
                ? ['#fef9c3','#fee2e2','#e0f2fe','#dcfce7','#e5e7eb']
                : ['#dc2626','#15803d','#64748b','#1d4ed8','#7e22ce'];
            const rules = [];
            for (const part of source.split(';')) {
                const match = /^([a-zA-Z0-9_]+)=([^=]*)=([a-e])$/.exec(part.trim());
                if (!match) return [];
                const [,field,value,code] = match;
                const camel = field.replace(/_(\w)/g, (_,c)=>c.toUpperCase());
                const color = window.aamsPointColors?.['pointcolor4'+kind+'_'+code]
                    || defaults['abcde'.indexOf(code)];
                rules.push({field,camel,value,color});
            }
            return rules;
        }

        function pointFormatter(options) {
            const font = pointRules(options.setlist4fontpointcolor,'objfont');
            const background = pointRules(options.setlist4rowpointcolor,'row');
            if (!font.length && !background.length) return;
            const previous = options.rowFormatter;
            function paint(row) {
                const el = row.getElement(), data = row.getData();
                const summary = data.isSummaryRow || window.isAamsSummaryRow?.(row);
                function apply(rules, property) {
                    if (!rules.length) return;
                    const rule = !summary && rules.find(({field,camel,value})=>{
                        const actual = data[field] ?? data[camel] ?? data[field.toUpperCase()];
                        return actual != null && String(actual).trimEnd() === value;
                    });
                    if (rule) el.style.setProperty(property,rule.color);
                    else el.style.removeProperty(property);
                    el.classList.toggle(property.slice(2),!!rule);
                }
                apply(font,'--aams-point-font');
                apply(background,'--aams-point-row');
            }
            options.rowFormatter = function(row) {
                if (typeof previous === 'function') previous.call(this,row);
                paint(row);
            };
            return paint;
        }

        function bindFirstInsert(table) {
            const addRow = table.addRow;
            table.addRow = function(data, position, index) {
                if (data && (window.isAamsSummaryRow(data) || window.AamsNewRow?.isCopy?.(data))) {
                    return addRow.apply(this,arguments);
                }
                return addRow.call(this,data,true).then(row=>{
                    if (row.getPosition(true) !== false) {
                        return row.scrollTo('top',true).catch(()=>{}).then(()=>row);
                    }
                    return row;
                });
            };
        }

        function AamsTabulator(container, options = {}) {
            if (options.eb_always_1_insert !== undefined || options.setlist4fontpointcolor || options.setlist4rowpointcolor) {
                options = {...options};
            }
            const firstInsert = options.eb_always_1_insert === true;
            const paint = pointFormatter(options);
            delete options.eb_always_1_insert;
            delete options.setlist4fontpointcolor;
            delete options.setlist4rowpointcolor;
            const resizeField = options.is_resize_column;
            if (resizeField !== undefined) {
                options = {...options};
                delete options.is_resize_column;
            }
            const aamsRowSelectionOptions = {
                autoSelectFirst: options.autoSelectFirst,
                hasReportViewer: options.hasReportViewer,
                keyField: options.keyField,
                preserveEditorFocusOnMobile: options.preserveEditorFocusOnMobile === true,
                tabulatorOnlyOnMobile: options.tabulatorOnlyOnMobile === true
            };
            const aamsFundSyncOptions = {
                isMasterGrid: options.isMasterGrid,
                isMaster: options.isMaster,
                fundSync: options.fundSync
            };
            // AAMS 파워빌더 DataWindow 기반 전역 레이아웃 표준: fitDataFill
            // 파워빌더 DataWindow와 동일하게 각 컬럼의 지정된 width를 엄격히 준수하고,
            // 우측 잔여 공간은 빈 행(Row Fill)으로 채워 특정 컬럼 왜곡을 원천 차단
            if (!options.layout || options.layout === "fitColumns") {
                if (!options.forceFitColumns) {
                    options.layout = "fitDataFill";
                }
            }

            function processColumnsPastDateLock(cols) {
                if (!Array.isArray(cols)) return;
                cols.forEach(function(col) {
                    if (!col || typeof col !== 'object') return;
                    if (Array.isArray(col.columns)) {
                        processColumnsPastDateLock(col.columns);
                    }
                    if (col.editor) addDatePicker(col);
                    if (col.editor && !(typeof col.editable === 'function' && col.editable._aamsPastDateWrapped)) {
                        const origEditable = col.editable;
                        const wrappedEditable = function(cell) {
                            try {
                                const tbl = cell && typeof cell.getTable === 'function' ? cell.getTable() : null;
                                if (window.AamsPastDateLock
                                    && typeof window.AamsPastDateLock.isPaneLocked === 'function'
                                    && window.AamsPastDateLock.isPaneLocked(tbl && tbl.element)) {
                                    return false;
                                }
                            } catch (e) {}
                            if (typeof origEditable === 'function') {
                                return origEditable.call(this, cell);
                            }
                            if (origEditable === false) {
                                return false;
                            }
                            return true;
                        };
                        wrappedEditable._aamsPastDateWrapped = true;
                        col.editable = wrappedEditable;
                    }
                    if ((col.editor || col.formatter === 'tickCross')
                        && typeof col.cellClick === 'function'
                        && col.cellClick !== aamsCellEdit
                        && !col.cellClick._aamsPastDateWrapped) {
                        const origCellClick = col.cellClick;
                        const wrappedCellClick = function(e, cell) {
                            try {
                                const tbl = cell && typeof cell.getTable === 'function' ? cell.getTable() : null;
                                if (window.AamsPastDateLock
                                    && typeof window.AamsPastDateLock.isPaneLocked === 'function'
                                    && window.AamsPastDateLock.isPaneLocked(tbl && tbl.element)) {
                                    return;
                                }
                            } catch (err) {}
                            return origCellClick.apply(this, arguments);
                        };
                        wrappedCellClick._aamsPastDateWrapped = true;
                        col.cellClick = wrappedCellClick;
                    }
                });
            }

            // Convert headerCssClass to cssClass and delete headerCssClass before passing to Tabulator
            if (options && options.columns) {
                processColumnsHeaderCss(options.columns);
                processColumnsMergeSearchAddon(options.columns);
                processColumnsListEditor(options.columns);
                processColumnsSelectContents(options.columns);
                processColumnsSuppressRepeating(options.columns, options, container);
                processColumnsFixedWidth(options.columns, options, resizeField);
                processColumnsPastDateLock(options.columns);
            }

            // Tabulator 생성자에 전달 전 커스텀 options 프로퍼티 정리
            if (options) {
                delete options.suppressRepeatingColumns;
                delete options.suppressDuplicateColumns;
                delete options.isMasterGrid;
                delete options.isMaster;
                delete options.fundSync;
                delete options.forceFitColumns;
                delete options.autoSelectFirst;
                delete options.hasReportViewer;
                delete options.keyField;
                delete options.preserveEditorFocusOnMobile;
                delete options.tabulatorOnlyOnMobile;
                if ('suppressRepeating' in options) delete options.suppressRepeating;
                if ('suppressDuplicates' in options) delete options.suppressDuplicates;
            }

            // Ensure default columnDefaults.vertAlign = "middle" so Tabulator natively injects justifyContent based on hozAlign
            if (!options.columnDefaults) {
                options.columnDefaults = {};
            }
            if (!options.columnDefaults.vertAlign) {
                options.columnDefaults.vertAlign = "middle";
            }

            // Default to single row selection (selectableRows: 1) if not explicitly configured
            if (options.selectableRows === undefined && options.selectable === undefined) {
                options.selectableRows = 1;
                options.selectableRowsRollingSelection = true;
            } else if ((options.selectableRows === 1 || options.selectable === 1) && options.selectableRowsRollingSelection === undefined) {
                options.selectableRowsRollingSelection = true;
            }

            // 기본 placeholder 설정 (개별 화면에서 명시하지 않은 경우 공통 안내 문구 표출)
            if (options.placeholder === undefined) {
                options.placeholder = "조회된 데이터가 없습니다.";
            }

            // Instantiate original Tabulator
            const table = new OriginalTabulator(container, options);
            if (firstInsert) bindFirstInsert(table);
            if (paint) table.on('cellEdited',cell=>paint(cell.getRow()));
            const scheduleResize = bindResizeColumn(table, resizeField);
            window.AamsNewRow.bind(table);
            table._aamsPreserveEditorFocusOnMobile = aamsRowSelectionOptions.preserveEditorFocusOnMobile;
            table._aamsTabulatorOnlyOnMobile = aamsRowSelectionOptions.tabulatorOnlyOnMobile;

            // Register table with global fundCd synchronization engine
            if (window.AamsFundSync && typeof window.AamsFundSync.registerTable === 'function') {
                window.AamsFundSync.registerTable(table, aamsFundSyncOptions);
            }

            // Hook dynamic column APIs to process headerCssClass & listEditor & suppressRepeating & fixedWidth
            const origSetColumns = table.setColumns;
            table.setColumns = function(cols) {
                if (cols) {
                    processColumnsHeaderCss(cols);
                    processColumnsMergeSearchAddon(cols);
                    processColumnsListEditor(cols);
                    processColumnsSelectContents(cols);
                    processColumnsSuppressRepeating(cols, options, container);
                    processColumnsFixedWidth(cols, options, resizeField);
                    processColumnsPastDateLock(cols);
                }
                const result = origSetColumns.apply(table, arguments);
                scheduleResize?.();
                return result;
            };
            const origAddColumn = table.addColumn;
            table.addColumn = function(col, before, toColumn) {
                if (col) {
                    processColumnsHeaderCss([col]);
                    processColumnsListEditor([col]);
                    processColumnsSelectContents([col]);
                    processColumnsSuppressRepeating([col], options, container);
                    processColumnsFixedWidth([col], options, resizeField);
                    processColumnsPastDateLock([col]);
                }
                return origAddColumn.apply(table, arguments);
            };

            // 그룹 구분선이 활성화된 경우 데이터 로드 및 정렬 시 행 렌더링 갱신
            if (options && options._isGroupSeparatorHooked) {
                table.on("dataLoaded", function() {
                    setTimeout(function() {
                        if (table && typeof table.reformat === 'function') {
                            table.reformat();
                        }
                    }, 20);
                });
                table.on("dataSorted", function() {
                    setTimeout(function() {
                        if (table && typeof table.reformat === 'function') {
                            table.reformat();
                        }
                    }, 20);
                });
            }

            // Automatically attach row selection engine if selectable is enabled (default in AAMS)
            const isSelectable = (options.selectableRows !== false && options.selectable !== false);
            const isMobile = window.matchMedia && window.matchMedia('(max-width: 876px)').matches;
            if (isSelectable && !(table._aamsTabulatorOnlyOnMobile && isMobile)) {
                setupTabulatorRowSelection(table, null, aamsRowSelectionOptions);
            }

            // Block selection & editing of summary / group-summary rows globally
            if (typeof table.on === 'function') {
                table.on("rowSelected", function(row) {
                    if (window.isAamsSummaryRow && window.isAamsSummaryRow(row) && typeof row.deselect === 'function') {
                        row.deselect();
                    }
                });
                table.on("cellEditing", function(cell) {
                    if (cell && typeof cell.getRow === 'function' && window.isAamsSummaryRow && window.isAamsSummaryRow(cell.getRow())) {
                        if (typeof cell.cancelEdit === 'function') cell.cancelEdit();
                        return;
                    }
                    if (window.AamsPastDateLock
                        && typeof window.AamsPastDateLock.isPaneLocked === 'function'
                        && window.AamsPastDateLock.isPaneLocked(table && table.element)) {
                        if (cell && typeof cell.cancelEdit === 'function') cell.cancelEdit();
                    }
                });
                table.on("rowDeleted", function() {
                    if (table._aamsReformatTimer) clearTimeout(table._aamsReformatTimer);
                    table._aamsReformatTimer = setTimeout(function() {
                        table._aamsReformatTimer = null;
                        if (typeof table.getRows !== 'function') return;
                        const rows = table.getRows();
                        if (!rows || !rows.length) return;
                        rows.forEach(function(r) {
                            if (typeof r.reformat === 'function') r.reformat();
                        });
                    }, 0);
                });
            }

            return table;
        }

        // Set Tabulator global defaultOptions if available
        if (OriginalTabulator.defaultOptions) {
            OriginalTabulator.defaultOptions.layout = "fitDataFill";
            if (!OriginalTabulator.defaultOptions.placeholder) {
                OriginalTabulator.defaultOptions.placeholder = "조회된 데이터가 없습니다.";
            }
            if (!OriginalTabulator.defaultOptions.columnDefaults) {
                OriginalTabulator.defaultOptions.columnDefaults = {};
            }
            OriginalTabulator.defaultOptions.columnDefaults.vertAlign = "middle";
        }

        // Preserve prototype chain and all static methods/properties (e.g. Tabulator.findTable)
        AamsTabulator.prototype = OriginalTabulator.prototype;
        Object.setPrototypeOf(AamsTabulator, OriginalTabulator);
        Object.assign(AamsTabulator, OriginalTabulator);
        AamsTabulator._isAamsPatched = true;

        window.Tabulator = AamsTabulator;
    }

    // AAMS 전역 Suppress Repeating 활성화 플래그 (기본 true)
    window.AAMS_AUTO_SUPPRESS_REPEATING = true;

    if (window.Tabulator) {
        applyPatch();
    } else {
        document.addEventListener("DOMContentLoaded", applyPatch);
    }
})();

/**
 * AAMS Report Viewer 공통 모듈
 * (상세 구현 및 바인딩 엔진은 static/js/aams_report.js 로 완전 모듈화 분리됨)
 */

/**
 * AAMS 전역 반응형 레이아웃 & 리사이즈 유틸리티 (Responsive Layout & Resize Standard)
 * Master-Detail 및 Report 구조 전 화면 공통
 */
window.AamsResponsive = {
    // 디바운스 헬퍼
    debounce: function(func, wait) {
        var timeout;
        wait = wait || 150;
        return function() {
            var context = this, args = arguments;
            clearTimeout(timeout);
            timeout = setTimeout(function() {
                func.apply(context, args);
            }, wait);
        };
    },

    // 현재 모바일 뷰(876px 이하 또는 우측/하단 상세 패널 숨김) 여부 판별
    isMobile: function(container) {
        if (window.AamsReport && typeof window.AamsReport.isMobileView === 'function') {
            return window.AamsReport.isMobileView(container);
        }
        var c = container || (window.currentPane || document);
        var right = c.querySelector('.right-pane') || c.querySelector('.split-right') || c.querySelector('.report-card');
        if (right && window.getComputedStyle(right).display === 'none') return true;
        return window.matchMedia('(max-width: 876px)').matches || window.innerWidth <= 876 || (c.clientWidth > 0 && c.clientWidth <= 876);
    },

    // 뷰포트 모드(모바일 <-> PC)가 실제로 전환되었을 때만 1회 실행되는 안전 리스너 등록 (탭 닫힘 시 자동 파기)
    onModeChange: function(container, callback, wait) {
        var root = container || (window.currentPane || document);
        var lastMode = this.isMobile(root);
        function modeChangeHandler() {
            if (!root || (root !== document && !document.contains(root))) {
                window.removeEventListener('resize', debounced);
                return;
            }
            if (root.classList && root.classList.contains('tab-pane') && !root.classList.contains('active')) {
                return;
            }
            var currentMode = AamsResponsive.isMobile(root);
            if (lastMode !== currentMode) {
                var prev = lastMode;
                lastMode = currentMode;
                if (typeof callback === 'function') {
                    callback(currentMode, prev);
                }
            }
        }
        var debounced = this.debounce(modeChangeHandler, wait || 150);
        window.addEventListener('resize', debounced);
        return function() {
            window.removeEventListener('resize', debounced);
        };
    },

    // 디바운스된 안전한 리사이즈 이벤트 바인딩 (탭 닫힘 시 자동 파기 및 비활성 탭 가드)
    onResize: function(callback, wait, container) {
        var root = container || (window.currentPane || document);
        function innerHandler() {
            if (!root || (root !== document && !document.contains(root))) {
                window.removeEventListener('resize', debounced);
                return;
            }
            if (root.classList && root.classList.contains('tab-pane') && !root.classList.contains('active')) {
                return;
            }
            if (typeof callback === 'function') {
                callback();
            }
        }
        var debounced = this.debounce(innerHandler, wait || 150);
        window.addEventListener('resize', debounced);
        return function() {
            window.removeEventListener('resize', debounced);
        };
    },

    // 화면 내 그리드 자동 redraw 및 탭 닫힘 시 자동 파기 헬퍼 (모든 MDI 화면 공통)
    bindGridResize: function(pane, grids, onResizeCallback) {
        var root = pane || (window.currentPane || document);
        var timer = null;
        var gridList = Array.isArray(grids) ? grids : [grids];
        function resizeHandler() {
            if (!root || (root !== document && !document.contains(root))) {
                window.removeEventListener('resize', resizeHandler);
                return;
            }
            if (root.classList && root.classList.contains('tab-pane') && !root.classList.contains('active')) {
                return;
            }
            clearTimeout(timer);
            timer = setTimeout(function() {
                var isMobileViewport = !!(window.matchMedia && window.matchMedia('(max-width: 876px)').matches);
                gridList.forEach(function(g) {
                    var actualGrid = (typeof g === 'function') ? g() : g;
                    if (actualGrid && typeof actualGrid.redraw === 'function') {
                        if (actualGrid._aamsPreserveEditorFocusOnMobile || isMobileViewport) {
                            var el = actualGrid.element;
                            var activeEl = document.activeElement;
                            var isEditing = el && (
                                el.querySelector('.tabulator-editing') ||
                                (activeEl && el.contains(activeEl) && /^(INPUT|TEXTAREA|SELECT)$/i.test(activeEl.tagName))
                            );
                            if (isEditing) {
                                return;
                            }
                        }
                        actualGrid.redraw();
                    }
                });
                if (typeof onResizeCallback === 'function') {
                    onResizeCallback();
                }
            }, 120);
        }
        window.addEventListener('resize', resizeHandler);
        return resizeHandler;
    }
};
window.isMobileView = function(root) {
    if (window.AamsReport && typeof window.AamsReport.isMobileView === 'function') {
        return window.AamsReport.isMobileView(root);
    }
    return window.AamsResponsive ? window.AamsResponsive.isMobile(root) : (window.innerWidth <= 876);
};

/**
 * AAMS Tabulator Grid CUD Change Buffer Manager (전역 공통 표준)
 * 규칙:
 * 1. insert, update 내용을 우선 큐(Map)를 만들어서 관리한다.
 * 2. 신규행(isNew)에 대한 delete일 경우 insert 큐에서 지우고 delete 큐에는 넣지 않는다.
 * 3. update를 한 행을 delete하는 경우 update 큐에서 지우고 delete 큐에만 넣는다.
 * 4. 새로고침을 하거나 재조회를 할 경우 이 큐를 reset해서 초기 상태로 되돌린다.
 */
window.AamsNewRow = (function() {
    // New! 초기값은 전송 데이터와 분리하고 자동 순번과 상태 플래그는 비교하지 않는다.
    const originals = new WeakMap();
    const copies = new WeakSet();
    function markCopied(row) {
        originals.delete(row);
        copies.add(row);
        return row;
    }
    const ignored = new Set(['_rowId', 'isNew', '_isNew', 'isUpdated', '_isUpdated',
        'isDeleted', '_isDeleted', 'rowStatus', 'isFirstInGroup', 'no', 'fseq']);
    function isNew(row) {
        return row.isNew || row._isNew || row.rowStatus === 'C';
    }
    function finish(row, fields) {
        if (isNew(row) && !copies.has(row)) {
            originals.set(row, {values: {...row}, fields, modified: false});
        }
    }
    function capture(row) {
        if (!originals.has(row)) finish(row);
    }
    function bind(table) {
        table.on('rowAdded', row => capture(row.getData()));
        // 저장 검사 전에 값을 되돌려도 첫 변경을 기억한다. 코드검색과 달력은 row.update를 사용한다.
        table.on('cellEdited', cell => isModified(cell.getRow().getData()));
        table.on('rowUpdated', row => isModified(row.getData()));
        // Tabulator의 getData는 접근자를 적용한 복사본을 반환한다.
        // 동일 범위의 행 순서로 초기값을 연결하고 저장 데이터에는 메타 필드를 추가하지 않는다.
        const getData = table.getData.bind(table);
        table.getData = function(range) {
            const data = getData(range);
            let rows;
            data.forEach((item, index) => {
                if (!isNew(item) || originals.has(item)) return;
                if (!rows) rows = table.getRows(range);
                if (rows.length !== data.length) return;
                const initial = originals.get(rows[index].getData());
                if (initial) originals.set(item, initial);
            });
            return data;
        };
    }
    function isModified(row) {
        const initial = originals.get(row);
        if (!initial || !isNew(row) || initial.modified) return true;
        const fields = initial.fields || Object.keys({...initial.values, ...row});
        initial.modified = fields.some(field =>
            !ignored.has(field) && String(initial.values[field] ?? '') !== String(row[field] ?? ''));
        return initial.modified;
    }
    function isDirty(row) {
        if (!row || row.isSummaryRow || row.isGroupSummaryRow) return false;
        if (isNew(row)) return isModified(row);
        return !!(row.isUpdated || row._isUpdated || row.isDeleted || row._isDeleted ||
            row.rowStatus === 'U' || row.rowStatus === 'D');
    }
    return {bind, capture, finish, isModified, isDirty, markCopied, isCopy: row => copies.has(row)};
})();

window.AamsCudManager = {
    create: function(grid, options) {
        options = options || {};
        const keyField = options.keyField || '_rowId';
        let rowIdCounter = 1;

        const insertMap = new Map();
        const updateMap = new Map();
        const deleteMap = new Map();

        function assignRowId(item, isNew) {
            if (!item) return item;
            if (!item[keyField]) {
                item[keyField] = 'row_' + Date.now() + '_' + (rowIdCounter++);
            }
            if (isNew !== undefined) {
                item.isNew = !!isNew;
            }
            if (!item.isNew && item.isUpdated === undefined) {
                item.isUpdated = false;
            }
            return item;
        }

        function formatData(dataList) {
            reset();
            return (Array.isArray(dataList) ? dataList : []).map(function(item) {
                return assignRowId(Object.assign({}, item), false);
            });
        }

        function createNewRow(initialValues) {
            const rowData = assignRowId(Object.assign({}, initialValues || {}), true);
            if (window.AamsNewRow.isCopy(initialValues)) window.AamsNewRow.markCopied(rowData);
            else window.AamsNewRow.capture(rowData);
            insertMap.set(rowData[keyField], rowData);
            return rowData;
        }

        function trackChange(rowOrData) {
            const data = (rowOrData && typeof rowOrData.getData === 'function') ? rowOrData.getData() : rowOrData;
            if (!data || !data[keyField]) return;

            if (data.isNew) {
                window.AamsNewRow.isModified(data);
                insertMap.set(data[keyField], data);
            } else {
                data.isUpdated = true;
                if (rowOrData && typeof rowOrData.update === 'function') {
                    rowOrData.update({ isUpdated: true });
                }
                updateMap.set(data[keyField], data);
            }
        }

        function deleteRow(rowOrData) {
            const row = (rowOrData && typeof rowOrData.getData === 'function') ? rowOrData : null;
            const data = row ? row.getData() : (rowOrData || {});
            if (window.isAamsSummaryRow && window.isAamsSummaryRow(row || data)) {
                return Promise.resolve();
            }
            const key = data[keyField];

            // 2. 신규행 삭제: insert 큐에서 제거
            if (data.isNew) {
                if (key) insertMap.delete(key);
            } else {
                // 3. update된 행 삭제: update 큐에서 제거하고 delete 큐에만 등록
                if (key) updateMap.delete(key);
                if (key) deleteMap.set(key, data);
            }

            if (row && typeof row.delete === 'function') {
                return row.delete();
            }
            return Promise.resolve();
        }

        function reset() {
            insertMap.clear();
            updateMap.clear();
            deleteMap.clear();
        }

        function addRow(initialValues, position, index) {
            const rowData = createNewRow(initialValues);
            if (grid && typeof grid.addRow === 'function') {
                return grid.addRow(rowData, position !== undefined ? position : true, index);
            }
            return Promise.resolve(null);
        }

        function getChanges(opts) {
            opts = opts || {};
            const clean = opts.clean !== false; // 기본값: true (화이트리스트 정제 적용)
            const extraFields = opts.extraAllowedFields || options.allowedFields;

            const rawInserts = Array.from(insertMap.values()).filter(window.AamsNewRow.isModified);
            const rawUpdates = Array.from(updateMap.values());
            const rawDeletes = Array.from(deleteMap.values());

            const sanitize = function(list) {
                if (!clean) return list;
                return list.map(function(item) {
                    return window.sanitizeGridRowData ? window.sanitizeGridRowData(grid, item, extraFields) : item;
                });
            };

            const inserts = sanitize(rawInserts);
            const updates = sanitize(rawUpdates);
            const deletes = sanitize(rawDeletes);

            return {
                inserts: inserts,
                updates: updates,
                deletes: deletes,
                insertList: inserts,
                updateList: updates,
                deleteList: deletes,
                itemList: inserts.concat(updates),
                deletedList: deletes,
                hasChanges: (rawInserts.length > 0 || rawUpdates.length > 0 || rawDeletes.length > 0),
                count: rawInserts.length + rawUpdates.length + rawDeletes.length,
                raw: {
                    inserts: rawInserts,
                    updates: rawUpdates,
                    deletes: rawDeletes
                }
            };
        }

        const manager = {
            keyField: keyField,
            assignRowId: assignRowId,
            formatData: formatData,
            createNewRow: createNewRow,
            finishInsertStart: function(row, fields) {
                const data = row.getData();
                if (!data.isNew || !data[keyField]) return;
                window.AamsNewRow.finish(data, fields);
                insertMap.set(data[keyField], data);
            },
            addRow: addRow,
            trackChange: trackChange,
            deleteRow: deleteRow,
            reset: reset,
            getChangedRows: function() {
                const changes = getChanges();
                return [
                    ...changes.inserts.map(row => ({...row, rowStatus: 'C'})),
                    ...changes.updates.map(row => ({...row, rowStatus: 'U'})),
                    ...changes.deletes.map(row => ({...row, isDeleted: true, rowStatus: 'D'}))
                ];
            },
            getChanges: getChanges
        };

        if (grid) {
            grid._cudManager = manager;
            if (typeof grid.on === 'function') {
                grid.on("cellEdited", function(cell) {
                    trackChange(cell.getRow());
                });
            }
        }

        manager.insertMap = insertMap;
        manager.updateMap = updateMap;
        manager.deleteMap = deleteMap;

        return manager;
    }
};

/**
 * Tabulator 그리드의 컬럼 정의 및 필수 상태값을 기반으로 화이트리스트 필터링을 수행하여
 * DTO/테이블에 없는 내부 메타데이터(_rowId 등) 및 임의의 가상 속성을 안전하게 제거합니다.
 * @param {Object} grid - Tabulator Grid 인스턴스 (선택)
 * @param {Object} rowData - 단일 행 데이터 객체
 * @param {Array<string>} extraAllowedFields - 추가 허용 필드 목록 (선택)
 * @returns {Object} 화이트리스트 필터링된 깨끗한 데이터 객체
 */
window.sanitizeGridRowData = function(grid, rowData, extraAllowedFields) {
    if (!rowData || typeof rowData !== 'object') return rowData;

    // 1. 화이트리스트 Set 구성
    const allowed = new Set();

    // 그리드의 실제 컬럼 정의에서 field 명칭 수집
    if (grid && typeof grid.getColumns === 'function') {
        try {
            const cols = grid.getColumns();
            if (Array.isArray(cols)) {
                cols.forEach(function(col) {
                    const def = col.getDefinition ? col.getDefinition() : null;
                    const field = (def && def.field) ? def.field : (typeof col.getField === 'function' ? col.getField() : null);
                    if (field && typeof field === 'string' && !field.startsWith('_')) {
                        allowed.add(field);
                    }
                });
            }
        } catch (e) {
            console.warn('[sanitizeGridRowData] failed to inspect columns:', e);
        }
    }

    // 기본 시스템/상태 및 공통 키 필드 허용
    const standardFields = ['corpGr', 'isNew', 'isUpdated', 'rowStatus', 'rowNum', 'fseq', 'saveVisible'];
    standardFields.forEach(function(f) { allowed.add(f); });

    // 사용자가 명시적으로 전달한 추가 허용 필드 등록
    if (Array.isArray(extraAllowedFields)) {
        extraAllowedFields.forEach(function(f) {
            if (f && typeof f === 'string') allowed.add(f);
        });
    }

    // 만약 그리드 컬럼 정보를 얻지 못한 경우: 언더스코어(_)로 시작하는 내부 메타데이터만 제거하여 반환
    if (allowed.size <= standardFields.length) {
        const fallbackClean = {};
        for (const key of Object.keys(rowData)) {
            if (!key.startsWith('_')) {
                fallbackClean[key] = rowData[key];
            }
        }
        return fallbackClean;
    }

    // 화이트리스트에 부합하는 프로퍼티만 새 객체로 복사
    const cleanData = {};
    for (const key of Object.keys(rowData)) {
        if (allowed.has(key)) {
            cleanData[key] = rowData[key];
        }
    }
    return cleanData;
};

/**
 * 그리드 데이터 목록(배열 또는 단일 객체)을 일괄 화이트리스트 정제합니다.
 */
window.sanitizeGridData = function(grid, dataList, extraAllowedFields) {
    if (!dataList) return dataList;
    if (Array.isArray(dataList)) {
        return dataList.map(function(item) {
            return window.sanitizeGridRowData(grid, item, extraAllowedFields);
        });
    }
    return window.sanitizeGridRowData(grid, dataList, extraAllowedFields);
};

/**
 * 전역 API 호출(fetch) 인터셉터
 * 현재 활성화된 화면의 프로그램 번호(X-Pgm-No) 및 화면 ID(X-Pgm-Id)를
 * 모든 API 요청 헤더에 자동으로 부착하여 서버 에러 발생 시 정확한 화면을 추적할 수 있도록 지원합니다.
 */
(function() {
    if (window._aamsFetchIntercepted) return;
    window._aamsFetchIntercepted = true;

    // 활성 탭 내에서 마지막으로 클릭/편집한 Tabulator 그리드(masterGrid vs subGrid 구분용) 추적
    document.addEventListener('pointerdown', function(e) {
        try {
            var tabEl = e.target && e.target.closest ? e.target.closest('.tabulator') : null;
            if (!tabEl) return;
            var pane = tabEl.closest('.tab-pane') || tabEl.closest('.view-container');
            if (pane) pane._lastInteractedGridEl = tabEl;
        } catch (err) {}
    }, true);

    document.addEventListener('focusin', function(e) {
        try {
            var tabEl = e.target && e.target.closest ? e.target.closest('.tabulator') : null;
            if (!tabEl) return;
            var pane = tabEl.closest('.tab-pane') || tabEl.closest('.view-container');
            if (pane) pane._lastInteractedGridEl = tabEl;
        } catch (err) {}
    }, true);

    function collectPaneGrids(pane) {
        var result = { master: [], sub: [], all: [] };
        if (!pane || typeof Tabulator === 'undefined' || typeof Tabulator.findTable !== 'function') {
            return result;
        }
        var seen = new Set();
        var gridEls = pane.querySelectorAll('.tabulator, .tabulator-aams-grid');
        gridEls.forEach(function(el) {
            var found = null;
            try { found = Tabulator.findTable(el); } catch (e) {}
            var tables = Array.isArray(found) ? found : (found ? [found] : []);
            tables.forEach(function(tbl) {
                if (!tbl || !tbl.element || seen.has(tbl)) return;
                seen.add(tbl);
                var tableEl = tbl.element;
                var idLower = (tableEl.id || '').toLowerCase();
                var clsLower = (tableEl.className || '').toLowerCase();
                var isMasterByDom =
                    idLower === 'master-grid' ||
                    idLower.includes('master') ||
                    clsLower.includes('master-grid') ||
                    !!tableEl.closest('.master-grid-section, .master-grid-wrapper');
                var isSubByDom =
                    idLower.includes('sub') ||
                    idLower.includes('detail') ||
                    clsLower.includes('sub-grid') ||
                    clsLower.includes('detail-grid') ||
                    !!tableEl.closest('.sub-grid-section, .sub-grid-wrapper, .detail-grid-section, .detail-grid-wrapper');

                var role = isSubByDom ? 'sub' : (isMasterByDom ? 'master' : 'unknown');
                var entry = { table: tbl, element: tableEl, role: role };
                result.all.push(entry);
                if (role === 'master') result.master.push(entry);
                else if (role === 'sub') result.sub.push(entry);
            });
        });
        // 명시적인 master 마커가 없는 단일/다중 그리드 화면에서는 첫 번째 그리드를 master, 나머지를 sub로 분류
        if (result.master.length === 0 && result.all.length > 0) {
            result.all.forEach(function(entry, idx) {
                if (idx === 0 && entry.role === 'unknown') {
                    entry.role = 'master';
                    result.master.push(entry);
                } else if (entry.role === 'unknown') {
                    entry.role = 'sub';
                    result.sub.push(entry);
                }
            });
        } else {
            result.all.forEach(function(entry) {
                if (entry.role === 'unknown') {
                    entry.role = 'sub';
                    result.sub.push(entry);
                }
            });
        }
        return result;
    }

    function findMatchingColumn(table, errorField, errorColumn) {
        if (!table || typeof table.getColumns !== 'function') return null;
        var normField = (errorField || '').toLowerCase();
        var normColNoUnderscore = (errorColumn || '').replace(/_/g, '').toLowerCase();
        var cols = table.getColumns() || [];
        for (var i = 0; i < cols.length; i++) {
            var col = cols[i];
            var def = col.getDefinition ? col.getDefinition() : {};
            var f = col.getField ? col.getField() : def.field;
            if (!f) continue;
            var fLower = String(f).toLowerCase();
            var fNoUnderscore = fLower.replace(/_/g, '');
            if ((normField && fLower === normField) || (normColNoUnderscore && fNoUnderscore === normColNoUnderscore)) {
                return { column: col, field: f, title: def.title ? String(def.title).trim() : f };
            }
        }
        return null;
    }

    function isBlankValue(v) {
        return v === null || v === undefined || String(v).trim() === '';
    }

    function findTargetRowForError(table, field, errorCode) {
        if (!table || typeof table.getRows !== 'function') return null;
        var rows = table.getRows() || [];
        if (rows.length === 0) return null;

        var changedRows = rows.filter(function(r) {
            var d = r.getData ? r.getData() : {};
            return !d.isSummaryRow && (d.isNew || d.isUpdated || d.rowStatus === 'C' || d.rowStatus === 'U');
        });

        if (errorCode !== 'ORA-12899') {
            var blankChanged = changedRows.find(function(r) {
                return isBlankValue(r.getData()[field]);
            });
            if (blankChanged) return blankChanged;
        } else {
            var nonBlankChanged = changedRows.find(function(r) {
                return !isBlankValue(r.getData()[field]);
            });
            if (nonBlankChanged) return nonBlankChanged;
        }

        if (changedRows.length > 0) return changedRows[0];

        var selected = typeof table.getSelectedRows === 'function' ? table.getSelectedRows() : [];
        if (selected && selected.length > 0) return selected[0];

        if (errorCode !== 'ORA-12899') {
            var blankAny = rows.find(function(r) {
                var d = r.getData ? r.getData() : {};
                return !d.isSummaryRow && isBlankValue(d[field]);
            });
            if (blankAny) return blankAny;
        }
        return rows[0];
    }

    function applyGridErrorGuidance(pane, requestUrl, errData) {
        if (!pane || !errData || (!errData.errorField && !errData.errorColumn)) return null;
        var grids = collectPaneGrids(pane);
        if (grids.all.length === 0) return null;

        var urlLower = String(requestUrl || '').toLowerCase();
        var isSubRequestHint = /(?:sub|detail|d2|d3)/.test(urlLower);
        var lastEl = pane._lastInteractedGridEl || null;

        // 후보 그리드 우선순위 결정 (요청 URL 힌트 + 마지막 상호작용 그리드 + master/sub 구분)
        var ordered = [];
        var pushUnique = function(entry) {
            if (entry && ordered.indexOf(entry) === -1) ordered.push(entry);
        };

        if (isSubRequestHint) {
            grids.sub.forEach(function(e) { if (lastEl && e.element === lastEl) pushUnique(e); });
            grids.sub.forEach(pushUnique);
            grids.master.forEach(pushUnique);
        } else {
            grids.all.forEach(function(e) { if (lastEl && e.element === lastEl) pushUnique(e); });
            grids.master.forEach(pushUnique);
            grids.sub.forEach(pushUnique);
        }

        // 1차: 해당 컬럼을 갖고 있으면서 실제로 비어있는 변경 행(또는 매칭 행)이 있는 그리드 선택
        var chosen = null;
        for (var i = 0; i < ordered.length; i++) {
            var entry = ordered[i];
            var colInfo = findMatchingColumn(entry.table, errData.errorField, errData.errorColumn);
            if (!colInfo) continue;

            var rows = entry.table.getRows ? entry.table.getRows() : [];
            var hasChangedMatch = rows.some(function(r) {
                var d = r.getData ? r.getData() : {};
                if (d.isSummaryRow || !(d.isNew || d.isUpdated || d.rowStatus === 'C' || d.rowStatus === 'U')) return false;
                return errData.errorCode === 'ORA-12899' ? !isBlankValue(d[colInfo.field]) : isBlankValue(d[colInfo.field]);
            });
            if (hasChangedMatch) {
                chosen = { entry: entry, colInfo: colInfo };
                break;
            }
            if (!chosen) {
                chosen = { entry: entry, colInfo: colInfo };
            }
        }

        if (!chosen) return null;

        var targetTable = chosen.entry.table;
        var colTitle = chosen.colInfo.title;
        var targetField = chosen.colInfo.field;

        // 해당 행·셀로 포커스 및 편집 진입
        setTimeout(function() {
            try {
                var targetRow = findTargetRowForError(targetTable, targetField, errData.errorCode);
                if (!targetRow) return;
                if (typeof targetTable.deselectRow === 'function') targetTable.deselectRow();
                if (typeof targetRow.select === 'function') targetRow.select();
                if (typeof targetRow.scrollTo === 'function') {
                    try { targetRow.scrollTo(); } catch (e) {}
                }
                var cell = typeof targetRow.getCell === 'function' ? targetRow.getCell(targetField) : null;
                if (cell) {
                    var cellEl = cell.getElement ? cell.getElement() : null;
                    if (cellEl && typeof cellEl.scrollIntoView === 'function') {
                        try { cellEl.scrollIntoView({ block: 'nearest', inline: 'nearest' }); } catch (e) {}
                    }
                    if (typeof cell.edit === 'function') {
                        try { cell.edit(true); } catch (e) {
                            try { cell.edit(); } catch (e2) {}
                        }
                    } else if (cellEl && typeof cellEl.focus === 'function') {
                        cellEl.focus();
                    }
                }
            } catch (focusErr) {
                console.warn('[applyGridErrorGuidance] 셀 포커스 실패:', focusErr);
            }
        }, 50);

        if (colTitle) {
            if (errData.errorCode === 'ORA-12899') {
                return '[' + colTitle + '] 입력 값이 허용 길이를 초과했습니다. 다시 확인해 주세요.';
            }
            return '[' + colTitle + '] 값을 정확하게 입력해 주세요.';
        }
        return null;
    }

    var originalFetch = window.fetch;
    window.fetch = function(input, init) {
        init = init || {};
        var headers = new Headers(init.headers || {});
        var activePane = null;

        try {
            var activeTabKey = window.tabManager ? window.tabManager.activeTabKey : null;
            var activeTab = (window.tabManager && Array.isArray(window.tabManager.openTabs))
                ? window.tabManager.openTabs.find(function(t) { return t.tabKey === activeTabKey || t.pgmNo === activeTabKey; })
                : null;
            activePane = document.querySelector('.tab-pane.active') || window.currentPane;

            var pgmGo = (activeTab && activeTab.pgmGo) || (activePane && activePane.getAttribute('data-pgm-go')) || '';
            var pgmNo = (activeTab && activeTab.pgmNo) || (activePane && activePane.getAttribute('data-pgm-no')) || window.g_currentPgmNo || '';
            var pgmId = (activeTab && activeTab.pgmId) || (activePane && activePane.getAttribute('data-pgm-id')) || '';

            if (pgmGo && !headers.has('X-Pgm-Go')) {
                headers.set('X-Pgm-Go', pgmGo);
            }
            if (pgmNo && !headers.has('X-Pgm-No')) {
                headers.set('X-Pgm-No', pgmNo);
            }
            if (pgmId && !headers.has('X-Pgm-Id')) {
                headers.set('X-Pgm-Id', pgmId);
            }
            if (window.AamsPastDateLock && typeof window.AamsPastDateLock.applyFetchHeaders === 'function') {
                window.AamsPastDateLock.applyFetchHeaders(headers, activePane);
            }
        } catch (e) {
            // 헤더 자동 부착 중 예외 발생 시 요청 흐름 방해하지 않음
        }

        init.headers = headers;
        var reqUrl = (typeof input === 'string') ? input : (input && input.url ? input.url : '');
        var reqMethod = ((init && init.method) || (input && input.method) || 'GET').toUpperCase();
        if (activePane && reqMethod === 'GET' && reqUrl
            && reqUrl.indexOf('/api/') !== -1
            && reqUrl.indexOf('/api/common/') === -1
            && reqUrl.indexOf('/api/auth/') === -1
            && /\/(master|list|tree|search|retrieve|data|all|summary)(\?|\/|$)/i.test(reqUrl)) {
            activePane._aamsInitialFetchStarted = true;
        }

        return originalFetch.call(this, input, init).then(function(res) {
            if (!res || res.ok) return res;
            var contentType = (res.headers && res.headers.get) ? (res.headers.get('content-type') || '') : '';
            if (!contentType.toLowerCase().includes('application/json')) {
                return res;
            }
            return res.clone().json().then(function(errData) {
                if (!errData || (!errData.errorField && !errData.errorColumn)) {
                    return res;
                }
                var targetPane = activePane || document.querySelector('.tab-pane.active') || document.querySelector('.view-container');
                var gridMessage = applyGridErrorGuidance(targetPane, reqUrl, errData);
                if (!gridMessage) {
                    return res;
                }
                errData.message = gridMessage;
                return new Response(JSON.stringify(errData), {
                    status: res.status,
                    statusText: res.statusText,
                    headers: res.headers
                });
            }).catch(function() {
                return res;
            });
        });
    };
})();

// 리포트 뷰어와 미리보기 형식 정책은 aams_report.js에서 단일 관리한다.

/**
 * ============================================================================
 * AAMS WorkDate Synchronization & Stale Notice Manager
 * ----------------------------------------------------------------------------
 * W_JA010A 화면에서 회사 작업일자(Hyun_ymd / JunYong_ymd) 저장 시,
 * 열려 있는 다른 업무 탭들의 날짜 동기화 질의 및 알림 표시/해제를 총괄 관리합니다.
 * ============================================================================
 */
(function(window) {
    'use strict';

    var WorkDateSyncManager = {
        /**
         * W_JA010A를 제외한 현재 열려 있는 탭 목록 반환
         */
        getOtherOpenTabs: function() {
            if (!window.tabManager || !Array.isArray(window.tabManager.openTabs)) return [];
            return window.tabManager.openTabs.filter(function(t) {
                var id = (t.pgmId || t.tabKey || t.pgmGo || "").toUpperCase();
                return id !== "W_JA010A" && id !== "JA010A";
            });
        },

        /**
         * W_JA010A 저장 시 열려 있는 다른 탭 확인 및 질의 모달 표출
         * @param {Object} opts
         *   - workDateMap: { corpGr: targetYmd }
         *   - onSave: function(resultOpts) { ... }
         *   - onCancel: function() { ... }
         */
        promptAndSave: function(opts) {
            opts = opts || {};
            var onSave = opts.onSave || function() {};
            var onCancel = opts.onCancel || function() {};
            var workDateMap = opts.workDateMap || {};

            var otherTabs = this.getOtherOpenTabs();
            // 1. 열려 있는 다른 탭이 없으면 즉시 저장
            if (otherTabs.length === 0) {
                onSave({ syncTabs: false, otherTabs: [], workDateMap: workDateMap });
                return;
            }

            // 2. 다른 탭이 있으면 사용자 질의 모달 팝업
            this.openConfirmModal({
                otherCount: otherTabs.length,
                onSyncAndSave: function() {
                    onSave({ syncTabs: true, otherTabs: otherTabs, workDateMap: workDateMap });
                },
                onSaveOnly: function() {
                    onSave({ syncTabs: false, otherTabs: otherTabs, workDateMap: workDateMap });
                },
                onCancel: onCancel
            });
        },

        /**
         * 작업일자 동기화 확인 모달 렌더링
         */
        openConfirmModal: function(config) {
            var self = this;
            self.closeModal();

            var backdrop = document.createElement('div');
            backdrop.className = 'aams-sync-modal-backdrop';
            backdrop.id = 'aamsSyncConfirmModal';

            var otherCount = config.otherCount || 0;

            backdrop.innerHTML = 
                '<div class="aams-sync-modal-box">' +
                    '<div class="aams-sync-modal-header">' +
                        '<h4><i class="fa-solid fa-calendar-days" style="color: #2563eb;"></i> 작업일자 동기화 확인</h4>' +
                        '<button type="button" class="btn-close-sync" id="btnSyncModalClose">&times;</button>' +
                    '</div>' +
                    '<div class="aams-sync-modal-body">' +
                        '<p style="margin-bottom: 12px; font-size: 14px; font-weight: 600; color: #0f172a; line-height: 1.5;">' +
                            '<strong style="color: #2563eb; font-size: 15px; text-decoration: underline;">전체</strong> 탭들에 각 고객사가 사용하는 작업일자를 동기화하시겠습니까?' +
                        '</p>' +
                        '<div style="font-size: 12px; color: #475569; background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 6px; padding: 10px 12px; line-height: 1.6;">' +
                            '<div style="margin-bottom: 4px; font-weight: 600; color: #334155;">' +
                                '<i class="fa-solid fa-circle-info" style="color: #3b82f6; margin-right: 4px;"></i>' +
                                '현재 <span style="color: #2563eb; font-weight: 700;">' + otherCount + '개</span>의 다른 업무 화면 탭이 열려 있습니다.' +
                            '</div>' +
                            '• <strong>[동기화 및 저장]</strong>: 열려 있는 모든 화면의 기준일자가 새 작업일자로 즉시 변경되며 저장되지 않은 화면의 내용은 저장되지 않습니다.<br/>' +
                            '• <strong>[동기화 없이 저장]</strong>: 작업일자는 저장되지만 기존 화면의 기준일자는 유지되며, 탭 및 날짜 필터에 알림 표시(🟠)가 부착됩니다.' +
                        '</div>' +
                    '</div>' +
                    '<div class="aams-sync-modal-footer">' +
                        '<button type="button" class="btn btn-secondary btn-sm" id="btnSyncCancel" style="padding: 6px 12px; font-size: 12px;">취소</button>' +
                        '<button type="button" class="btn btn-warning btn-sm" id="btnSyncSaveOnly" style="padding: 6px 12px; font-size: 12px; background: #f59e0b; border-color: #f59e0b; color: #fff;">동기화 없이 저장</button>' +
                        '<button type="button" class="btn btn-primary btn-sm" id="btnSyncAndSave" style="padding: 6px 14px; font-size: 12px; font-weight: 600; background: #2563eb; border-color: #2563eb; color: #fff;">동기화 및 저장</button>' +
                    '</div>' +
                '</div>';

            document.body.appendChild(backdrop);

            function dismiss(callback) {
                self.closeModal();
                if (typeof callback === 'function') callback();
            }

            var btnClose = backdrop.querySelector('#btnSyncModalClose');
            var btnCancel = backdrop.querySelector('#btnSyncCancel');
            var btnSaveOnly = backdrop.querySelector('#btnSyncSaveOnly');
            var btnAndSave = backdrop.querySelector('#btnSyncAndSave');

            if (btnClose) btnClose.onclick = function() { dismiss(config.onCancel); };
            if (btnCancel) btnCancel.onclick = function() { dismiss(config.onCancel); };
            if (btnSaveOnly) btnSaveOnly.onclick = function() { dismiss(config.onSaveOnly); };
            if (btnAndSave) btnAndSave.onclick = function() { dismiss(config.onSyncAndSave); };
        },

        closeModal: function() {
            var el = document.getElementById('aamsSyncConfirmModal');
            if (el) el.remove();
        },

        /**
         * 작업일자 맵을 메모리 및 sessionStorage에 보관
         */
        saveWorkDateMap: function(workDateMap) {
            if (!workDateMap || typeof workDateMap !== 'object') return;
            window.g_workDateMap = Object.assign({}, window.g_workDateMap || {}, workDateMap);
            try {
                var existing = {};
                try { existing = JSON.parse(sessionStorage.getItem('aams_work_dates') || '{}'); } catch(e) {}
                var merged = Object.assign({}, existing, workDateMap);
                sessionStorage.setItem('aams_work_dates', JSON.stringify(merged));
                // localStorage stale 캐시 제거
                localStorage.removeItem('aams_work_dates');
            } catch (err) {
                console.warn("[WorkDateSyncManager] Failed to persist workDateMap to sessionStorage:", err);
            }
        },

        /**
         * 회사그룹별 최신 작업일자 조회 (메모리 -> sessionStorage -> 현재세션 workDate)
         */
        getWorkDate: function(corpGr) {
            corpGr = (corpGr || "").trim();
            if (window.g_workDateMap && corpGr && window.g_workDateMap[corpGr]) {
                return window.g_workDateMap[corpGr];
            }
            try {
                var stored = JSON.parse(sessionStorage.getItem('aams_work_dates') || '{}');
                if (stored && corpGr && stored[corpGr]) {
                    if (!window.g_workDateMap) window.g_workDateMap = {};
                    window.g_workDateMap[corpGr] = stored[corpGr];
                    return stored[corpGr];
                }
                var sessionWorkDate = sessionStorage.getItem('workDate');
                var sessionCorpGr = sessionStorage.getItem('corpGr');
                if (sessionWorkDate && (!corpGr || corpGr === sessionCorpGr)) {
                    return sessionWorkDate;
                }
            } catch (e) {}
            return window.currentWorkDate || '';
        },

        /**
         * 특정 탭 컨테이너의 기준일자 인풋을 최신 작업일자로 동기화
         */
        syncPane: function(pane, corpGr) {
            if (!pane) return;
            var innerView = pane.querySelector ? pane.querySelector('.view-container') : null;
            if ((pane.getAttribute && pane.getAttribute('data-skip-workdate-sync') === 'true')
                || (innerView && innerView.getAttribute('data-skip-workdate-sync') === 'true')) {
                return;
            }
            var pgmId = (pane.getAttribute('data-pgm-id') || (innerView && innerView.getAttribute('data-pgm-id')) || pane.id || '').toUpperCase();
            if (pgmId.includes('W_JA031H') || pgmId.includes('JA031H') || pgmId.includes('W_HISTORY')) return;
            var targetCorp = corpGr || this.detectCorpGr(pane);
            var targetYmd = this.getWorkDate(targetCorp);
            if (!targetYmd) return;

            var dateInputs = this.findDateInputs(pane);
            dateInputs.forEach(function(input) {
                if (input) {
                    var inputId = (input.id || '').toLowerCase();
                    var inputName = (input.name || '').toLowerCase();
                    if (inputId === 'filterfymd' || inputId === 'filterfymd' || inputName === 'fymd') {
                        var delim = input.value && input.value.includes('.') ? '.' : (targetYmd.includes('.') ? '.' : '-');
                        var val = calcMonthsBeforeDate(targetYmd, 3, delim);
                        input.value = val;
                        if (input._flatpickr && typeof input._flatpickr.setDate === 'function') {
                            input._flatpickr.setDate(val, false);
                        }
                    } else if (inputId === 'filterfmm' || inputName === 'fmm') {
                        var val = calcMonthsBeforeMonth(targetYmd.substring(0, 7), 3, '-');
                        input.value = val;
                    } else if (inputId === 'filtertmm' || inputName === 'tmm') {
                        input.value = targetYmd.substring(0, 7);
                    } else {
                        input.value = targetYmd;
                        if (input._flatpickr && typeof input._flatpickr.setDate === 'function') {
                            input._flatpickr.setDate(targetYmd, false);
                        }
                    }
                }
            });
        },

        /**
         * 열려 있는 다른 모든 탭의 날짜를 동기화
         */
        syncAllTabs: function(workDateMap, otherTabs) {
            var self = this;
            if (!otherTabs || !Array.isArray(otherTabs)) {
                otherTabs = self.getOtherOpenTabs();
            }
            workDateMap = workDateMap || {};
            self.saveWorkDateMap(workDateMap);

            var syncedCount = 0;
            otherTabs.forEach(function(tab) {
                var tabKey = tab.tabKey || tab.pgmNo;
                var pane = document.getElementById('tab-pane-' + tabKey);
                if (!pane) return;

                var corpGr = self.detectCorpGr(pane);
                var targetYmd = workDateMap[corpGr] || workDateMap['2402'];
                if (!targetYmd) {
                    var keys = Object.keys(workDateMap);
                    if (keys.length > 0) targetYmd = workDateMap[keys[0]];
                }
                if (!targetYmd) return;

                var dateInputs = self.findDateInputs(pane);
                dateInputs.forEach(function(input) {
                    var inputId = (input.id || '').toLowerCase();
                    var inputName = (input.name || '').toLowerCase();
                    if (inputId === 'filterfymd' || inputName === 'fymd') {
                        var delim = input.value && input.value.includes('.') ? '.' : (targetYmd.includes('.') ? '.' : '-');
                        var val = calcMonthsBeforeDate(targetYmd, 3, delim);
                        input.value = val;
                        if (input._flatpickr && typeof input._flatpickr.setDate === 'function') {
                            input._flatpickr.setDate(val, false);
                        }
                    } else if (inputId === 'filterfmm' || inputName === 'fmm') {
                        var val = calcMonthsBeforeMonth(targetYmd.substring(0, 7), 3, '-');
                        input.value = val;
                    } else if (inputId === 'filtertmm' || inputName === 'tmm') {
                        input.value = targetYmd.substring(0, 7);
                    } else {
                        input.value = targetYmd;
                        if (input._flatpickr && typeof input._flatpickr.setDate === 'function') {
                            input._flatpickr.setDate(targetYmd, false);
                        }
                    }
                });

                self.clearTabNotice(tabKey);
                syncedCount++;
            });

            if (typeof showToast === 'function') {
                showToast("열려 있는 전체 탭(" + syncedCount + "개)의 기준일자가 새 작업일자로 동기화되었습니다.", "success");
            }
        },

        /**
         * 열려 있는 다른 탭에 미동기화 알림 배지 및 인풋 칩 부착
         */
        markTabsNotice: function(workDateMap, otherTabs) {
            var self = this;
            if (!otherTabs || !Array.isArray(otherTabs)) {
                otherTabs = self.getOtherOpenTabs();
            }
            workDateMap = workDateMap || {};

            var markedCount = 0;
            otherTabs.forEach(function(tab) {
                var tabKey = tab.tabKey || tab.pgmNo;
                var pane = document.getElementById('tab-pane-' + tabKey);
                var headerItem = document.getElementById('tab-header-' + tabKey);

                var corpGr = pane ? self.detectCorpGr(pane) : '2402';
                var targetYmd = workDateMap[corpGr] || workDateMap['2402'] || '';
                if (!targetYmd) {
                    var keys = Object.keys(workDateMap);
                    if (keys.length > 0) targetYmd = workDateMap[keys[0]];
                }

                // 1) 탭 헤더 배지 부착
                if (headerItem && !headerItem.querySelector('.tab-notice-badge')) {
                    var badge = document.createElement('span');
                    badge.className = 'tab-notice-badge';
                    badge.title = '기준일자가 변경되었습니다. (' + targetYmd + ') 클릭하여 알림을 끕니다.';
                    badge.innerHTML = '<i class="fa-solid fa-triangle-exclamation"></i>';
                    badge.onclick = function(e) {
                        e.stopPropagation();
                        self.clearTabNotice(tabKey);
                    };
                    var closeBtn = headerItem.querySelector('.tab-close-btn');
                    if (closeBtn) {
                        headerItem.insertBefore(badge, closeBtn);
                    } else {
                        headerItem.appendChild(badge);
                    }
                }

                // 2) 화면 내부 기준일자 인풋에 알림 표시
                if (pane) {
                    var dateInputs = self.findDateInputs(pane);
                    dateInputs.forEach(function(input) {
                        input.classList.add('input-date-stale-notice');

                        var parent = input.parentElement;
                        if (parent && !parent.querySelector('.badge-date-stale-chip')) {
                            var chip = document.createElement('span');
                            chip.className = 'badge-date-stale-chip';
                            chip.title = '최신 작업일자(' + targetYmd + ')와 다릅니다. 클릭하여 알림 닫기';
                            chip.innerHTML = '<i class="fa-solid fa-circle-exclamation"></i> 일자 변경됨 <i class="fa-solid fa-xmark chip-close"></i>';
                            chip.onclick = function(e) {
                                e.stopPropagation();
                                self.clearTabNotice(tabKey);
                            };
                            if (input.nextSibling) {
                                parent.insertBefore(chip, input.nextSibling);
                            } else {
                                parent.appendChild(chip);
                            }
                        }

                        if (!input._hasStaleNoticeListener) {
                            input._hasStaleNoticeListener = true;
                            input.addEventListener('focus', function() { self.clearTabNotice(tabKey); }, { once: true });
                            input.addEventListener('input', function() { self.clearTabNotice(tabKey); }, { once: true });
                            input.addEventListener('change', function() { self.clearTabNotice(tabKey); }, { once: true });
                        }
                    });
                }
                markedCount++;
            });

            if (typeof showToast === 'function') {
                showToast("저장 완료. 다른 화면들의 탭 및 기준일자에 알림 표시(🟠)가 설정되었습니다.", "info");
            }
        },

        /**
         * 특정 탭의 알림 표시 제거 (알림을 없애는 수단)
         */
        clearTabNotice: function(tabKey) {
            if (!tabKey) return;

            // 1. 탭 헤더 배지 제거
            var headerItem = document.getElementById('tab-header-' + tabKey);
            if (headerItem) {
                var badge = headerItem.querySelector('.tab-notice-badge');
                if (badge) badge.remove();
            }

            // 2. 화면 내부 인풋 하이라이트 및 칩 제거
            var pane = document.getElementById('tab-pane-' + tabKey);
            if (pane) {
                pane.querySelectorAll('.input-date-stale-notice').forEach(function(el) {
                    el.classList.remove('input-date-stale-notice');
                });
                pane.querySelectorAll('.badge-date-stale-chip').forEach(function(el) {
                    el.remove();
                });
            }
        },

        /**
         * pane 엘리먼트를 통해 알림 제거 (조회, 새로고침 시 연동용)
         */
        clearTabNoticeForPane: function(pane) {
            if (!pane) return;
            var tabKey = pane.getAttribute('data-tab-key') || pane.getAttribute('data-pgm-no');
            if (tabKey) {
                this.clearTabNotice(tabKey);
            } else {
                pane.querySelectorAll('.input-date-stale-notice').forEach(function(el) {
                    el.classList.remove('input-date-stale-notice');
                });
                pane.querySelectorAll('.badge-date-stale-chip').forEach(function(el) {
                    el.remove();
                });
            }
        },

        detectCorpGr: function(pane) {
            if (!pane) return '2402';
            if (typeof resolveCorpGr === 'function') {
                var c = resolveCorpGr(pane);
                if (c) return c;
            }
            var el = pane.querySelector('#filterCorpGr, select[name="corpGr"], input[name="corpGr"]');
            if (el && el.value) return el.value.trim();
            var attr = pane.getAttribute('data-corp-gr');
            if (attr) return attr.trim();
            return '2402';
        },

        findDateInputs: function(pane) {
            if (!pane) return [];
            return Array.from(pane.querySelectorAll(
                '#filterYmd, #ymd, #trYmd, #workDate, #tymd, #filterFYmd, #filterTYmd, #filterFymd, #filterTymd, #filterFMm, #filterTMm, #filterFmm, #filterTmm, ' +
                'input[name="filterYmd"], input[name="ymd"], input[name="trYmd"], input[name="workDate"], input[name="tymd"], input[name="fYmd"], input[name="tYmd"], input[name="fymd"], input[name="fMm"], input[name="tMm"]'
            ));
        }
    };

    window.WorkDateSyncManager = WorkDateSyncManager;

    /**
     * Tabulator 인스턴스 초기화(tableBuilt) 전 clearData 호출 방어 헬퍼
     * verticalFillMode 및 Table Not Initialized 에러 원천 차단
     * @param {Tabulator} grid
     */
    function safeClearGrid(grid) {
        if (!grid) return;
        if (grid.initialized) {
            try {
                grid.clearData();
            } catch (e) {
                console.warn('[safeClearGrid] clearData skipped:', e);
            }
        }
    }
    window.safeClearGrid = safeClearGrid;

})(window);

// US 포트폴리오 화면의 개별 실행 버튼. 공통 툴바가 필터 버튼을 갱신한 뒤에도 조건을 유지한다.
window.bindPortfolioAction = function (pane, selector, allowed) {
    const button = pane.querySelector(selector);
    let busy = false;
    function sync() {
        const auth = pane.buttonAuth || {};
        const enabled = !!button && !busy && auth.commBtnAuthYn !== false &&
            auth.indivBtnAuthYn !== false && (!allowed || !!allowed());
        if (button && window.ButtonRole?._setElementEnabled) window.ButtonRole._setElementEnabled(button, enabled);
        else if (button) button.disabled = !enabled;
        return enabled;
    }
    async function run(task) {
        if (!sync()) return;
        busy = true;
        sync();
        try { await task(); }
        catch (err) { showToast(err.message || '처리 중 오류가 발생했습니다.', 'error'); }
        finally { busy = false; sync(); }
    }
    pane.addEventListener('buttonSearchStateChanged', sync);
    pane.addEventListener('buttonAuthApplied', sync);
    pane.addEventListener('pastDateLockChanged', sync);
    sync();
    return {sync, run};
};

window.bindPortfolioFile = function (pane, buttonId, inputId, endpoint, reload, options = {}) {
    const button = pane.querySelector(buttonId), input = pane.querySelector(inputId);
    if (!button || !input) return;
    const action = window.bindPortfolioAction(pane, buttonId, options.allowed);
    let selectedKey;
    const key = options.key || (() => '');
    button.addEventListener('click', () => {
        if (!action.sync()) return;
        selectedKey = key();
        input.value = '';
        input.click();
    });
    input.addEventListener('change', () => action.run(async () => {
        const file = input.files[0];
        if (!file || selectedKey !== key()) return;
        if (options.confirm && !options.confirm(file)) return;
        const form = new FormData();
        form.append('file', file);
        const url = typeof endpoint === 'function' ? endpoint() : endpoint;
        const res = await fetch(url, {method: 'POST', body: form});
        const result = await res.json();
        if (!res.ok || !result.success) throw new Error(result.message || '파일 등록에 실패했습니다.');
        showToast(result.message || '등록 완료', 'success');
        if (selectedKey === key()) await reload();
    }));
    return action;
};

