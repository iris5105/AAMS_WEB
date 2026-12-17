/**
 * AAMS 7일 이전 데이터 변조 잠금 검증 모듈 (past_date_lock.js)
 *
 * [적용 조건 - 두 조건을 모두 충족하는 화면]
 * 1. 공통버튼 권한에 입력(insert: inputAuthYn)이 활성화되어 있음
 * 2. 화면의 .filter-bar 내에 일자/기간 필터(ymd, fYmd/fymd, tYmd/tymd 등)가 존재함
 *
 * [동작 규칙]
 * - 화면 렌더링 후(권한/조회상태 적용 시) 및 필터 일자(ymd/fYmd/tYmd) 변경 시 검증 수행
 * - 설정된 필터 일자가 현재 일자 기준 7일 전(오늘 - 7일)보다 이전이면:
 *   1) 상단 공통 툴바 변조 버튼(.btn-input, .btn-copy, .btn-delete, .btn-save) 및
 *      상세 그리드 변조 버튼(.nav-add, .nav-copy, .nav-delete) 비활성화
 *   2) 화면 내 Tabulator 그리드 편집(editable/cellEditing/aamsCellEdit/셀 내부 입력·애드온) 및
 *      상세 입력 폼(필터 영역 제외) 수정 불가 처리
 *   3) 필터 일자를 최근 7일 이내로 되돌리면 잠금 자동 해제 및 원래 권한/조회상태 복원
 * - 모든 fetch 요청에 활성 탭의 필터 일자 헤더(X-AAMS-Filter-*)를 자동 부착하여
 *   서버 사이드 인터셉터(PastDateMutationLockInterceptor)와 이중 검증을 수행함
 */
(function(root, factory) {
    if (typeof module === 'object' && module.exports) {
        module.exports = factory(typeof window !== 'undefined' ? window : null, typeof document !== 'undefined' ? document : null);
    } else {
        root.AamsPastDateLock = factory(root, root.document);
    }
}(typeof self !== 'undefined' ? self : this, function(win, doc) {
    'use strict';

    var LOCK_DAYS = 7;
    var LOCK_MESSAGE = '현재 일자 기준 7일 이전 데이터는 입력/수정/삭제할 수 없습니다.';
    var UNLOCK_MESSAGE = '기준일이 최근 7일 이내로 변경되어 편집 잠금이 해제되었습니다.';
    var EXEMPT_PGM_IDS = ['W_HISTORY', 'FW_W_NOTICE'];

    var TOOLBAR_MUTATION_SELECTOR = '.toolbar-buttons .btn-input, .toolbar-buttons .btn-copy, .toolbar-buttons .btn-delete, .toolbar-buttons .btn-save';
    var DETAIL_MUTATION_SELECTOR = '.grid-nav-group .btn-grid-nav.nav-add, .grid-nav-group .btn-grid-nav.nav-copy, .grid-nav-group .btn-grid-nav.nav-delete, [data-aams-mutation-btn="true"]';
    var YMD_KEY_REGEX = /ymd/i;

    function pad2(n) {
        return n < 10 ? ('0' + n) : String(n);
    }

    /**
     * 다양한 날짜 문자열(YYYY-MM-DD, YYYY.MM.DD, YYYY/MM/DD, YYYYMMDD)을 ISO(YYYY-MM-DD)로 파싱
     * 연월(YYYY-MM)이나 연도(YYYY), 유효하지 않은 날짜는 null 반환
     */
    function parseYmd(raw) {
        if (raw == null) return null;
        var str = String(raw).trim();
        if (!str) return null;

        var year, month, day;
        var sepMatch = /^(\d{4})[-./](\d{1,2})[-./](\d{1,2})$/.exec(str);
        if (sepMatch) {
            year = parseInt(sepMatch[1], 10);
            month = parseInt(sepMatch[2], 10);
            day = parseInt(sepMatch[3], 10);
        } else {
            var compactMatch = /^(\d{4})(\d{2})(\d{2})$/.exec(str);
            if (!compactMatch) return null;
            year = parseInt(compactMatch[1], 10);
            month = parseInt(compactMatch[2], 10);
            day = parseInt(compactMatch[3], 10);
        }

        if (month < 1 || month > 12 || day < 1 || day > 31) return null;
        var probe = new Date(year, month - 1, day);
        if (probe.getFullYear() !== year || (probe.getMonth() + 1) !== month || probe.getDate() !== day) {
            return null;
        }

        return {
            year: year,
            month: month,
            day: day,
            iso: year + '-' + pad2(month) + '-' + pad2(day)
        };
    }

    /**
     * 기준일(현재 로컬 날짜 - LOCK_DAYS) ISO 문자열 반환 (YYYY-MM-DD)
     */
    function getCutoffIso(nowDate, lockDays) {
        var days = (typeof lockDays === 'number' && !isNaN(lockDays)) ? lockDays : LOCK_DAYS;
        var base = nowDate instanceof Date ? new Date(nowDate.getFullYear(), nowDate.getMonth(), nowDate.getDate()) : new Date();
        base = new Date(base.getFullYear(), base.getMonth(), base.getDate() - days);
        return base.getFullYear() + '-' + pad2(base.getMonth() + 1) + '-' + pad2(base.getDate());
    }

    /**
     * 입력 날짜가 기준일(오늘 - 7일)보다 이전인지 판별
     */
    function isPastDate(rawOrIso, nowDate, lockDays) {
        var parsed = parseYmd(rawOrIso);
        if (!parsed) return false;
        var cutoffIso = getCutoffIso(nowDate, lockDays);
        return parsed.iso < cutoffIso;
    }

    /**
     * 임의 DOM 요소에서 소속 화면 컨테이너(.tab-pane 또는 .view-container) 탐색
     */
    function resolvePane(target) {
        if (!target) return null;
        if (target.classList && (target.classList.contains('tab-pane') || target.classList.contains('view-container'))) {
            if (target.closest) {
                var parentPane = target.closest('.tab-pane');
                if (parentPane) return parentPane;
            }
            return target;
        }
        if (typeof target.closest === 'function') {
            return target.closest('.tab-pane') || target.closest('.view-container') || null;
        }
        return null;
    }

    /**
     * 조건 1: 공통버튼 권한에 insert(inputAuthYn) 활성화 여부 확인
     */
    function hasInsertButtonAuth(pane) {
        var resolved = resolvePane(pane) || pane;
        if (!resolved) return false;

        var auth = resolved.buttonAuth;
        if (!auth && resolved.querySelector) {
            var innerView = resolved.querySelector('.view-container');
            if (innerView && innerView.buttonAuth) {
                auth = innerView.buttonAuth;
            }
        }
        if (!auth || typeof auth !== 'object') return false;
        if (auth.commBtnAuthYn === false) return false;
        return auth.inputAuthYn === true;
    }

    /**
     * 필터 입력 요소가 ymd / fYmd / tYmd 등 일자 필터인지 판별
     */
    function isYmdFilterInput(el) {
        if (!el) return false;
        var tag = (el.tagName || '').toUpperCase();
        if (tag !== 'INPUT') return false;

        var type = String(el.type || 'text').toLowerCase();
        if (type === 'hidden' || type === 'checkbox' || type === 'radio' || type === 'button' || type === 'submit') {
            return false;
        }

        var name = String(el.name || (el.getAttribute ? el.getAttribute('name') : '') || '');
        var id = String(el.id || '');
        var dataField = el.getAttribute ? String(el.getAttribute('data-field') || '') : '';

        return YMD_KEY_REGEX.test(name) || YMD_KEY_REGEX.test(id) || YMD_KEY_REGEX.test(dataField);
    }

    /**
     * 조건 2: 화면의 .filter-bar 내 일자/기간(ymd, fYmd, tYmd 등) 입력 요소 목록 수집
     */
    function getFilterDateInputs(pane) {
        var resolved = resolvePane(pane) || pane;
        if (!resolved || typeof resolved.querySelectorAll !== 'function') return [];

        var inputs = resolved.querySelectorAll('.filter-bar input');
        var result = [];
        for (var i = 0; i < inputs.length; i++) {
            var el = inputs[i];
            if (isYmdFilterInput(el)) {
                result.push(el);
            }
        }
        return result;
    }

    /**
     * 필터 내 일자 값들을 표준화하여 수집
     */
    function collectFilterDates(pane) {
        var inputs = getFilterDateInputs(pane);
        var entries = [];
        var ymd = null;
        var fYmd = null;
        var tYmd = null;
        var allIsoDates = [];

        for (var i = 0; i < inputs.length; i++) {
            var el = inputs[i];
            var key = String(el.name || el.id || ('ymd' + i)).trim();
            var raw = String(el.value || '').trim();
            var parsed = parseYmd(raw);
            var iso = parsed ? parsed.iso : null;
            entries.push({ key: key, raw: raw, iso: iso, el: el });

            if (!iso) continue;
            allIsoDates.push(iso);

            var lowerKey = key.toLowerCase();
            if (lowerKey === 'fymd' || lowerKey === 'filterfymd' || lowerKey.endsWith('fymd')) {
                if (!fYmd) fYmd = iso;
            } else if (lowerKey === 'tymd' || lowerKey === 'filtertymd' || lowerKey.endsWith('tymd')) {
                if (!tYmd) tYmd = iso;
            } else if (!ymd) {
                ymd = iso;
            }
        }

        return {
            hasDateFilter: inputs.length > 0,
            entries: entries,
            ymd: ymd,
            fYmd: fYmd,
            tYmd: tYmd,
            allIsoDates: allIsoDates
        };
    }

    /**
     * 7일 이전 잠금 예외 화면 여부 확인 (data-past-date-lock="false" 또는 EXEMPT_PGM_IDS)
     */
    function isExemptPane(pane) {
        var resolved = resolvePane(pane) || pane;
        if (!resolved) return false;

        var innerView = (typeof resolved.querySelector === 'function')
            ? resolved.querySelector('.view-container')
            : null;
        var targets = innerView && innerView !== resolved ? [resolved, innerView] : [resolved];

        for (var i = 0; i < targets.length; i++) {
            var el = targets[i];
            if (!el) continue;
            var opt = (el.getAttribute ? el.getAttribute('data-past-date-lock') : null)
                || (el.dataset ? el.dataset.pastDateLock : null);
            if (String(opt || '').toLowerCase() === 'false') {
                return true;
            }
            var pgmId = String((el.getAttribute ? el.getAttribute('data-pgm-id') : '') || (el.dataset ? el.dataset.pgmId : '') || '').trim().toUpperCase();
            if (pgmId && EXEMPT_PGM_IDS.indexOf(pgmId) !== -1) {
                return true;
            }
        }
        return false;
    }

    /**
     * 화면(pane)에 대한 7일 이전 잠금 적용 여부 평가
     */
    function evaluatePane(pane, nowDate, lockDays) {
        var resolved = resolvePane(pane) || pane;
        var cutoffIso = getCutoffIso(nowDate, lockDays);
        var exempt = isExemptPane(resolved);
        var hasInsert = hasInsertButtonAuth(resolved);
        var dates = collectFilterDates(resolved);
        var applicable = !!(!exempt && hasInsert && dates.hasDateFilter);
        var violatingDates = [];

        if (applicable) {
            for (var i = 0; i < dates.entries.length; i++) {
                var entry = dates.entries[i];
                if (entry.iso && entry.iso < cutoffIso) {
                    violatingDates.push({ key: entry.key, iso: entry.iso });
                }
            }
        }

        return {
            exempt: exempt,
            applicable: applicable,
            hasInsertAuth: hasInsert,
            hasDateFilter: dates.hasDateFilter,
            locked: applicable && violatingDates.length > 0,
            cutoffIso: cutoffIso,
            violatingDates: violatingDates,
            dates: dates
        };
    }

    function setButtonLocked(btn, shouldLock) {
        if (!btn) return;
        if (shouldLock) {
            if (btn.dataset) {
                if (btn.dataset.aamsPastDatePrevDisabled === undefined) {
                    btn.dataset.aamsPastDatePrevDisabled = btn.disabled ? 'true' : 'false';
                }
                btn.dataset.aamsLockedByPastDate = 'true';
            }
            btn.disabled = true;
            if (btn.classList) {
                btn.classList.add('disabled', 'aams-past-date-disabled');
            }
            if (btn.setAttribute) {
                btn.setAttribute('aria-disabled', 'true');
            }
        } else if (btn.dataset && btn.dataset.aamsLockedByPastDate === 'true') {
            var wasDisabled = btn.dataset.aamsPastDatePrevDisabled === 'true';
            delete btn.dataset.aamsLockedByPastDate;
            delete btn.dataset.aamsPastDatePrevDisabled;
            btn.disabled = wasDisabled;
            if (btn.classList) {
                btn.classList.remove('aams-past-date-disabled');
                if (!wasDisabled) btn.classList.remove('disabled');
            }
            if (btn.removeAttribute && !wasDisabled) {
                btn.removeAttribute('aria-disabled');
            }
        }
    }

    /**
     * 그리드 및 상세 입력 폼 내 편집 컨트롤 잠금/복원 (필터 영역 제외)
     */
    function toggleEditableControls(pane, shouldLock) {
        if (!pane || typeof pane.querySelectorAll !== 'function') return;

        // 1. 진행 중인 Tabulator 인라인 에디터 즉시 취소
        if (shouldLock) {
            var editingInputs = pane.querySelectorAll('.tabulator-cell.tabulator-editing input, .tabulator-cell.tabulator-editing select, .tabulator-cell.tabulator-editing textarea');
            for (var eIdx = 0; eIdx < editingInputs.length; eIdx++) {
                try { editingInputs[eIdx].blur(); } catch (e) {}
            }
            if (win && typeof win.collectTabulatorsInPane === 'function') {
                try {
                    var tables = win.collectTabulatorsInPane(pane);
                    if (tables && typeof tables.forEach === 'function') {
                        tables.forEach(function(tbl) {
                            if (tbl && tbl.modules && tbl.modules.edit && tbl.modules.edit.currentCell) {
                                try { tbl.modules.edit.currentCell.cancelEdit(); } catch (e) {}
                            }
                        });
                    }
                } catch (e) {}
            }
        }

        // 2. 필터 영역(.filter-bar) 및 상단 툴바를 제외한 상세 폼/그리드 내 컨트롤 잠금/복원
        var controls = pane.querySelectorAll('input, select, textarea, .btn-grid-addon');
        for (var i = 0; i < controls.length; i++) {
            var el = controls[i];
            if (!el) continue;
            if (el.closest && (el.closest('.filter-bar') || el.closest('.tab-header') || el.closest('.toolbar-buttons') || el.closest('.grid-nav-group'))) {
                continue;
            }
            var type = String(el.type || '').toLowerCase();
            if (type === 'hidden') continue;

            if (shouldLock) {
                if (el.dataset && el.dataset.aamsLockedByPastDate !== 'true') {
                    el.dataset.aamsPastDatePrevDisabled = el.disabled ? 'true' : 'false';
                    el.dataset.aamsPastDatePrevReadonly = el.readOnly ? 'true' : 'false';
                    el.dataset.aamsLockedByPastDate = 'true';
                }
                if (el.tagName === 'SELECT' || el.tagName === 'BUTTON' || type === 'checkbox' || type === 'radio' || el.classList.contains('btn-grid-addon')) {
                    el.disabled = true;
                } else {
                    el.readOnly = true;
                }
                if (el.classList) el.classList.add('aams-past-date-readonly');
            } else if (el.dataset && el.dataset.aamsLockedByPastDate === 'true') {
                var prevDisabled = el.dataset.aamsPastDatePrevDisabled === 'true';
                var prevReadonly = el.dataset.aamsPastDatePrevReadonly === 'true';
                delete el.dataset.aamsLockedByPastDate;
                delete el.dataset.aamsPastDatePrevDisabled;
                delete el.dataset.aamsPastDatePrevReadonly;

                if (el.tagName === 'SELECT' || el.tagName === 'BUTTON' || type === 'checkbox' || type === 'radio' || el.classList.contains('btn-grid-addon')) {
                    el.disabled = prevDisabled;
                } else {
                    el.readOnly = prevReadonly;
                }
                if (el.classList) el.classList.remove('aams-past-date-readonly');
            }
        }
    }

    /**
     * 필터바 우측에 7일 이전 잠금 상태 배지 표시/제거
     */
    function updateLockBadge(pane, state) {
        if (!pane || !doc || typeof pane.querySelector !== 'function') return;
        var filterBar = pane.querySelector('.filter-bar');
        if (!filterBar) return;

        var badge = filterBar.querySelector('.aams-past-date-lock-badge');
        if (state && state.locked) {
            if (!badge) {
                badge = doc.createElement('span');
                badge.className = 'aams-past-date-lock-badge';
                badge.innerHTML = '<i class="fa-solid fa-lock"></i> 7일 이전 조회 전용';
                filterBar.appendChild(badge);
            }
            badge.title = LOCK_MESSAGE + ' (기준일: ' + state.cutoffIso + ' 이후 편집 가능)';
        } else if (badge && badge.parentNode) {
            badge.parentNode.removeChild(badge);
        }
    }

    /**
     * 화면(pane)에 7일 이전 잠금/해제 상태를 실제 적용
     */
    function applyToPane(pane, options) {
        options = options || {};
        var resolved = resolvePane(pane) || pane;
        if (!resolved) return null;

        var prevLocked = resolved._aamsPastDateLocked === true;
        var state = evaluatePane(resolved, options.nowDate, options.lockDays);

        resolved._aamsPastDateLocked = state.locked;
        resolved._aamsPastDateLockState = state;

        if (resolved.dataset) {
            if (state.locked) {
                resolved.dataset.pastDateLocked = 'true';
            } else {
                delete resolved.dataset.pastDateLocked;
            }
        }
        if (resolved.classList) {
            resolved.classList.toggle('aams-past-date-locked', state.locked);
        }

        // 1. 상단 툴바 변조 버튼 잠금 / 복원
        if (typeof resolved.querySelectorAll === 'function') {
            var toolbarMutationBtns = resolved.querySelectorAll(TOOLBAR_MUTATION_SELECTOR);
            if (state.locked) {
                for (var i = 0; i < toolbarMutationBtns.length; i++) {
                    setButtonLocked(toolbarMutationBtns[i], true);
                }
            } else if (prevLocked) {
                for (var j = 0; j < toolbarMutationBtns.length; j++) {
                    setButtonLocked(toolbarMutationBtns[j], false);
                }
                if (win && win.ButtonRole && typeof win.ButtonRole.setSearchState === 'function' && !options.skipSearchStateRestore) {
                    win.ButtonRole.setSearchState(resolved, !!resolved.isSearched);
                }
            }

            // 2. 상세 그리드 변조 버튼(추가/복사/삭제) 잠금 / 복원
            var detailMutationBtns = resolved.querySelectorAll(DETAIL_MUTATION_SELECTOR);
            for (var k = 0; k < detailMutationBtns.length; k++) {
                setButtonLocked(detailMutationBtns[k], state.locked);
            }
        }

        // 3. 그리드 및 상세 입력 폼 편집 제어
        toggleEditableControls(resolved, state.locked);

        // 4. 시각적 잠금 배지 갱신
        updateLockBadge(resolved, state);

        // 5. 상태 전환 시 사용자 알림(필터 수정 트리거 등 notify=true일 때)
        if (options.notify && win && typeof win.showToast === 'function') {
            if (!prevLocked && state.locked) {
                win.showToast(LOCK_MESSAGE, 'warning');
            } else if (prevLocked && !state.locked) {
                win.showToast(UNLOCK_MESSAGE, 'info');
            }
        }

        // 6. 상태 변화 커스텀 이벤트 발행
        if (prevLocked !== state.locked && typeof resolved.dispatchEvent === 'function' && typeof CustomEvent === 'function') {
            resolved.dispatchEvent(new CustomEvent('pastDateLockChanged', {
                bubbles: true,
                detail: state
            }));
        }

        return state;
    }

    /**
     * 특정 요소 또는 pane이 현재 7일 이전 잠금 상태인지 반환
     */
    function isPaneLocked(target) {
        var resolved = resolvePane(target) || target;
        if (!resolved) return false;
        if (resolved._aamsPastDateLocked === true) return true;
        if (resolved.dataset && resolved.dataset.pastDateLocked === 'true') return true;
        return false;
    }

    /**
     * 변조 액션 실행 직전 가드: 잠금 상태면 토스트 알림 후 true(차단) 반환
     */
    function guardMutation(target, silent) {
        var resolved = resolvePane(target) || target;
        if (!resolved) return false;

        // 최신 필터 값 기준으로 재평가하여 우회 방지
        var state = evaluatePane(resolved);
        if (state.locked && resolved._aamsPastDateLocked !== true) {
            applyToPane(resolved, { notify: false });
        }
        if (state.locked || isPaneLocked(resolved)) {
            if (!silent && win && typeof win.showToast === 'function') {
                win.showToast(LOCK_MESSAGE, 'warning');
            }
            return true;
        }
        return false;
    }

    /**
     * 공통 fetch 래퍼에서 호출: 활성 탭의 필터 일자 헤더를 API 요청에 부착
     */
    function applyFetchHeaders(headers, pane) {
        if (!headers || typeof headers.set !== 'function') return;
        var resolved = resolvePane(pane) || pane;
        if (!resolved) return;

        var dates = collectFilterDates(resolved);
        if (!dates.hasDateFilter) return;

        if (dates.ymd && !headers.has('X-AAMS-Filter-Ymd')) {
            headers.set('X-AAMS-Filter-Ymd', dates.ymd);
        }
        if (dates.fYmd && !headers.has('X-AAMS-Filter-FYmd')) {
            headers.set('X-AAMS-Filter-FYmd', dates.fYmd);
        }
        if (dates.tYmd && !headers.has('X-AAMS-Filter-TYmd')) {
            headers.set('X-AAMS-Filter-TYmd', dates.tYmd);
        }
        if (dates.entries.length > 0 && !headers.has('X-AAMS-Filter-Dates')) {
            var pairs = [];
            for (var i = 0; i < dates.entries.length; i++) {
                var e = dates.entries[i];
                if (e.iso) {
                    pairs.push(e.key + '=' + e.iso);
                }
            }
            if (pairs.length > 0) {
                headers.set('X-AAMS-Filter-Dates', pairs.join(','));
            }
        }
    }

    var _listenersBound = false;

    function initGlobalListeners() {
        if (_listenersBound || !doc || typeof doc.addEventListener !== 'function') return;
        _listenersBound = true;

        // 1. 공통 버튼 권한 적용 직후 평가
        doc.addEventListener('buttonAuthApplied', function(e) {
            var pane = resolvePane(e && e.target);
            if (pane) {
                applyToPane(pane, { notify: false });
            }
        });

        // 2. 조회 상태 변경(setSearchState) 직후 잠금 유지 재적용
        doc.addEventListener('buttonSearchStateChanged', function(e) {
            var pane = (e && e.detail && e.detail.pane) ? e.detail.pane : resolvePane(e && e.target);
            if (pane) {
                applyToPane(pane, { notify: false, skipSearchStateRestore: true });
            }
        });

        // 3. 필터 일자 변경(change) 시 즉시 평가 및 사용자 알림
        doc.addEventListener('change', function(e) {
            var target = e && e.target;
            if (!target || !target.closest || !target.closest('.filter-bar')) return;
            if (!isYmdFilterInput(target)) return;
            var pane = resolvePane(target);
            if (pane) {
                applyToPane(pane, { notify: true });
            }
        });

        // 4. 필터 일자 직접 타이핑(input) 시 완성된 날짜 형식이면 즉시 반영
        doc.addEventListener('input', function(e) {
            var target = e && e.target;
            if (!target || !target.closest || !target.closest('.filter-bar')) return;
            if (!isYmdFilterInput(target)) return;
            if (!parseYmd(target.value)) return;
            var pane = resolvePane(target);
            if (pane) {
                applyToPane(pane, { notify: true });
            }
        });

        // 5. 필터 일자 포커스 아웃(blur) 시 정규화된 값 재평가
        doc.addEventListener('blur', function(e) {
            var target = e && e.target;
            if (!target || !target.closest || !target.closest('.filter-bar')) return;
            if (!isYmdFilterInput(target)) return;
            var pane = resolvePane(target);
            if (pane) {
                setTimeout(function() {
                    applyToPane(pane, { notify: true });
                }, 0);
            }
        }, true);

        // 6. 잠금된 화면의 그리드 셀 내부 체크박스·셀렉트·애드온 버튼 클릭 원천 차단 (캡처 단계)
        function blockLockedCellInteraction(e) {
            var target = e && e.target;
            if (!target || !target.closest) return;
            var lockedPane = target.closest('.aams-past-date-locked');
            if (!lockedPane) return;
            if (target.closest('.filter-bar') || target.closest('.tab-header') || target.closest('.toolbar-buttons')) {
                return;
            }
            var interactive = target.closest('.tabulator-cell input, .tabulator-cell select, .tabulator-cell textarea, .tabulator-cell button, .tabulator-cell .btn-grid-addon, .btn-grid-nav.nav-add, .btn-grid-nav.nav-copy, .btn-grid-nav.nav-delete');
            if (interactive) {
                e.preventDefault();
                e.stopPropagation();
                if (typeof e.stopImmediatePropagation === 'function') {
                    e.stopImmediatePropagation();
                }
            }
        }

        doc.addEventListener('mousedown', blockLockedCellInteraction, true);
        doc.addEventListener('click', blockLockedCellInteraction, true);
        doc.addEventListener('keydown', function(e) {
            var target = e && e.target;
            if (!target || !target.closest) return;
            var lockedPane = target.closest('.aams-past-date-locked');
            if (!lockedPane) return;
            if (target.closest('.filter-bar')) return;
            if (target.closest('.tabulator-cell input, .tabulator-cell select, .tabulator-cell textarea')) {
                e.preventDefault();
                e.stopPropagation();
            }
        }, true);
    }

    initGlobalListeners();

    return {
        LOCK_DAYS: LOCK_DAYS,
        LOCK_MESSAGE: LOCK_MESSAGE,
        UNLOCK_MESSAGE: UNLOCK_MESSAGE,
        parseYmd: parseYmd,
        getCutoffIso: getCutoffIso,
        isPastDate: isPastDate,
        resolvePane: resolvePane,
        hasInsertButtonAuth: hasInsertButtonAuth,
        isExemptPane: isExemptPane,
        isYmdFilterInput: isYmdFilterInput,
        getFilterDateInputs: getFilterDateInputs,
        collectFilterDates: collectFilterDates,
        evaluatePane: evaluatePane,
        applyToPane: applyToPane,
        isPaneLocked: isPaneLocked,
        guardMutation: guardMutation,
        applyFetchHeaders: applyFetchHeaders,
        initGlobalListeners: initGlobalListeners
    };
}));
