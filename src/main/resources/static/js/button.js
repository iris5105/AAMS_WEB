/**
 * AAMS MDI Toolbar Button Action Handlers (button.js)
 * Manages standard toolbar actions (닫기, 새로고침, 조회, 입력, 저장, 엑셀)
 * Fully decoupled architecture: 0% hardcoded screen names, contract-based auto discovery
 */

/**
 * Helper: Find active tab pane or current view container
 * @param {HTMLElement} btn - Clicked button element
 * @returns {HTMLElement} - Scoped pane container
 */
function getActiveTabPane(btn) {
    if (btn) {
        const p = btn.closest('.tab-pane') || btn.closest('.view-container');
        if (p) return p;
    }
    return document.querySelector('.tab-pane.active') || document.querySelector('.view-container') || document;
}

/**
 * Toolbar Action: [닫기] (Close Current Active Tab)
 * @param {HTMLElement} btn
 */
function onToolbarClose(btn) {
    if (window.tabManager && typeof window.tabManager.closeCurrentTab === 'function') {
        window.tabManager.closeCurrentTab();
    }
}

/**
 * Helper: 합계 행(전체 합계 및 분류별 소계) 여부 판별
 * @param {Object} rowOrData
 * @returns {boolean}
 */
function isSummaryTarget(rowOrData) {
    if (typeof window.isAamsSummaryRow === 'function') {
        return window.isAamsSummaryRow(rowOrData);
    }
    if (!rowOrData) return false;
    const data = typeof rowOrData.getData === 'function' ? rowOrData.getData() : rowOrData;
    return !!(data && (data.isSummaryRow || data.isGroupSummaryRow || data.isSubTotal || data.isTotalRow));
}

/**
 * Helper: 최상단에 신규/복사 행 추가 또는 삭제 후 순번(no, fseq, rownum)을 1부터 재정렬
 * @param {Object} table - Tabulator 인스턴스
 */
function resequenceMasterRows(table) {
    if (!table || typeof table.getRows !== 'function') return;
    let seq = 1;
    table.getRows().forEach(function(row) {
        if (isSummaryTarget(row)) return;
        const data = row.getData ? row.getData() : {};
        const currentSeq = seq++;
        const patch = {};
        if (Object.prototype.hasOwnProperty.call(data, 'no')) patch.no = currentSeq;
        if (Object.prototype.hasOwnProperty.call(data, 'fseq')) patch.fseq = currentSeq;
        if (Object.keys(patch).length && typeof row.update === 'function') {
            row.update(patch);
        } else if (typeof row.reformat === 'function') {
            row.reformat();
        }
    });
}

/**
 * Toolbar Action: [입력] (Insert New Row into Master Grid)
 * @param {HTMLElement} btn
 */
function onToolbarInput(btn) {
    if (btn && (btn.disabled || btn.classList.contains('disabled'))) return;
    const pane = getActiveTabPane(btn);
    if (!pane) return;
    if (window.AamsPastDateLock && typeof window.AamsPastDateLock.guardMutation === 'function' && window.AamsPastDateLock.guardMutation(pane)) return;

    // 화면별 입력 대상, 채번, 초기값 및 입력 제한을 먼저 적용한다.
    if (typeof pane.onInput === 'function') return pane.onInput(btn);
    if (typeof pane.onInsert === 'function') return pane.onInsert(btn);

    // 전용 입력 처리가 없을 때만 활성 탭의 그리드를 자동 탐색한다.
    const internalTabs = pane.querySelectorAll('[role="tab"][data-tab]');
    if (internalTabs.length) {
        const activePage = pane.querySelector('[role="tabpanel"].active, .ja021h-page.active, .tab-page.active') || pane.querySelector('.tab-pane.active');
        const gridEl = activePage && (activePage.querySelector('.master-grid, .tabulator-aams-grid[id*="master"]') || activePage.querySelector('.tabulator-aams-grid'));
        const tableList = gridEl && typeof Tabulator !== 'undefined' && typeof Tabulator.findTable === 'function' ? Tabulator.findTable(gridEl) : [];
        const table = Array.isArray(tableList) ? tableList[0] : tableList;
        if (table && typeof table.addRow === 'function') {
            const newRowData = Object.assign({isNew: true}, typeof pane.getNewRowData === 'function' ? (pane.getNewRowData() || {}) : {});
            (table._cudManager || table).addRow(newRowData, true).then(function(newRow) {
                table.deselectRow(); newRow.select();
                // 신규행을 상단에 추가한 뒤 No. 표시용 필드를 1부터 다시 정렬한다.
                resequenceMasterRows(table);
                try { newRow.scrollTo(); } catch (e) {}
                pane.dispatchEvent(new CustomEvent('masterRowInserted', {bubbles: true, detail: {row: newRow, data: newRow.getData(), tab: activePage && activePage.dataset ? activePage.dataset.page || activePage.dataset.tab : null}}));
                window.AamsNewRow.finish(newRow.getData());
            }).catch(function(err) { console.warn('Tabulator tab insert warning:', err); });
            return;
        }
    }

    // 2. Generic Automatic Master Grid Discovery and Row Insertion
    const gridEl = pane.querySelector('#master-grid')
                || pane.querySelector('.master-grid-section .tabulator-aams-grid')
                || pane.querySelector('.master-grid-wrapper .tabulator-aams-grid')
                || pane.querySelector('.tabulator-aams-grid');

    if (gridEl && typeof Tabulator !== 'undefined' && typeof Tabulator.findTable === 'function') {
        let table = Tabulator.findTable(gridEl);
        if (Array.isArray(table)) {
            table = table[0];
        }
        if (table && typeof table.addRow === 'function') {
            let newRowData = { isNew: true };
            if (typeof pane.getNewRowData === 'function') {
                newRowData = Object.assign(newRowData, pane.getNewRowData() || {});
            } else {
                const filterSelect = pane.querySelector('select[name="corpGr"]') || pane.querySelector('#filterCorpGr');
                if (filterSelect && filterSelect.value) {
                    newRowData.corpGr = filterSelect.value;
                }
            }

            (table._cudManager || table).addRow(newRowData, true).then(function(newRow) {
                table.deselectRow();
                newRow.select();
                resequenceMasterRows(table);
                try { newRow.scrollTo(); } catch (e) {}

                if (typeof pane.onRowSelect === 'function') {
                    pane.onRowSelect(newRow.getData(), newRow);
                }

                pane.dispatchEvent(new CustomEvent('masterRowInserted', {
                    bubbles: true,
                    detail: { row: newRow, data: newRow.getData() }
                }));
                window.AamsNewRow.finish(newRow.getData());
            }).catch(function(err) {
                console.warn("Tabulator addRow warning:", err);
            });
            return;
        }
    }

    // 3. Fallback to global onInput if exists and is not this function
    if (typeof window.onInput === 'function' && window.onInput !== onToolbarInput) {
        window.onInput(btn);
    }
}

/**
 * Helper: 어떤 화면이든 해당 pane(또는 viewContainer)에 속한 모든 Tabulator 인스턴스를 자동 탐색하여 초기화
 * 100% 자동 감지(Auto-Discovery) - 0% 하드코딩으로 모든 화면의 Tabulator 데이터를 완전히 비움
 * @param {HTMLElement} pane
 * @returns {number} 초기화된 Tabulator 인스턴스 수
 */
function collectTabulatorsInPane(pane) {
    const tables = new Set();
    if (!pane) return tables;

    // 1. Tabulator 전역 레지스트리 탐색 (Tabulator v5/v6 표준 내부 레지스트리)
    try {
        if (typeof Tabulator !== 'undefined') {
            const registry = Tabulator.registry || (Tabulator.__proto__ && Tabulator.__proto__.registry);
            if (registry && Array.isArray(registry.tables)) {
                registry.tables.forEach(tbl => {
                    if (tbl && tbl.element && (pane === document || pane.contains(tbl.element))) {
                        tables.add(tbl);
                    }
                });
            }
        }
    } catch (e) {
        console.warn('[collectTabulatorsInPane] 전역 레지스트리 조회 중 예외:', e);
    }

    // 2. DOM 엘리먼트 기반 탐색 (Tabulator.findTable)
    try {
        if (typeof Tabulator !== 'undefined' && typeof Tabulator.findTable === 'function') {
            const gridEls = pane.querySelectorAll('.tabulator, .tabulator-aams-grid, [id$="-grid"], [id*="grid"], [class*="grid"]');
            gridEls.forEach(el => {
                try {
                    const found = Tabulator.findTable(el);
                    if (found) {
                        if (Array.isArray(found)) {
                            found.forEach(t => { if (t) tables.add(t); });
                        } else {
                            tables.add(found);
                        }
                    }
                } catch (e) {}
            });
        }
    } catch (e) {
        console.warn('[collectTabulatorsInPane] DOM 엘리먼트 기반 조회 중 예외:', e);
    }

    // 3. pane 및 하위/상위 컨테이너에 직접 바인딩된 Tabulator 객체 탐색
    try {
        const containers = [pane];
        const vc = pane.querySelector ? pane.querySelector('.view-container') : null;
        if (vc && vc !== pane) containers.push(vc);
        const pp = pane.closest ? pane.closest('.tab-pane') : null;
        if (pp && pp !== pane) containers.push(pp);

        containers.forEach(c => {
            if (!c) return;
            for (let prop in c) {
                try {
                    const obj = c[prop];
                    if (obj && typeof obj.clearData === 'function' && typeof obj.deselectRow === 'function') {
                        tables.add(obj);
                    }
                } catch (e) {}
            }
        });
    } catch (e) {}

    return tables;
}

function hasUnsavedChangesInPane(pane) {
    if (!pane) return false;
    if (typeof pane.hasUnsavedChanges === 'function') {
        try {
            if (pane.hasUnsavedChanges()) return true;
        } catch (e) {}
    }

    const tables = collectTabulatorsInPane(pane);
    for (const tbl of tables) {
        if (!tbl) continue;
        try {
            if (tbl._cudManager && typeof tbl._cudManager.getChanges === 'function') {
                const changes = tbl._cudManager.getChanges({ clean: false });
                if (changes && changes.hasChanges) return true;
            }
            if (typeof tbl.getData === 'function') {
                const rows = tbl.getData() || [];
                const manager = tbl._cudManager;
                const dirty = rows.some(row => {
                    // getChanges에서 이미 판정한 신규 행은 getData 복사본으로 다시 판정하지 않는다.
                    if (row && row.isNew && manager && manager.insertMap &&
                        manager.insertMap.has(row[manager.keyField])) return false;
                    return window.AamsNewRow.isDirty(row);
                });
                if (dirty) return true;
            }
        } catch (e) {}
    }
    return false;
}

function clearAllTabulatorsInPane(pane) {
    if (!pane) return 0;
    pane._isClearingTabulator = true;

    const tablesToClear = collectTabulatorsInPane(pane);

    // 4. 발견된 모든 Tabulator 인스턴스에 대해 clearData 및 deselectRow 안전 실행 (초기화 완료된 경우에만 실행)
    tablesToClear.forEach(tbl => {
        try {
            if (tbl && tbl.initialized) {
                if (typeof tbl.clearData === 'function') {
                    tbl.clearData();
                }
                if (typeof tbl.deselectRow === 'function') {
                    tbl.deselectRow();
                }
            }
        } catch (err) {
            console.warn('[clearAllTabulatorsInPane] 테이블 데이터 초기화 중 경고:', err);
        }
    });

    setTimeout(() => {
        if (pane) pane._isClearingTabulator = false;
    }, 200);

    return tablesToClear.size;
}

/**
 * Toolbar Action: [새로고침] (Reset Active Tab or Reload Data)
 * 개발지침:
 * 1. 조회 버튼이 있는 일반 화면: 새로고침 버튼은 수정사항이나 조회한 내용을 초기화하여 화면에서 데이터를 조회하기 전인 초기화 상태로 되돌린다.
 * 2. 조회 버튼이 없고 새로고침만 있는 화면 (예: w_ja010a 등): 새로고침 버튼을 누를 경우 화면 데이터를 재조회(Reload/Refresh)한다.
 * @param {HTMLElement} btn
 */
function onToolbarRefresh(btn) {
    if (btn && (btn.disabled || btn.classList.contains('disabled'))) return;
    const pane = getActiveTabPane(btn);
    if (!pane) return;

    if (hasUnsavedChangesInPane(pane)) {
        if (confirm("변경된 사항이 있습니다.\n변경된 내용을 저장하시겠습니까?")) {
            const saveBtn = pane.querySelector('.btn-save');
            if (saveBtn && !saveBtn.disabled && !saveBtn.classList.contains('disabled')) {
                onToolbarSave(saveBtn, { confirmed: true });
            } else {
                onToolbarSave(btn, { confirmed: true });
            }
            return;
        }
    }

    // 작업일자 미동기화 알림 해제 (수단 C)
    if (window.WorkDateSyncManager && typeof window.WorkDateSyncManager.clearTabNoticeForPane === 'function') {
        window.WorkDateSyncManager.clearTabNoticeForPane(pane);
    }

    const container = pane.closest ? (pane.closest('.tab-pane') || pane) : pane;

    // 화면 내에 실제로 노출되는 [조회] 버튼이 존재하는지 여부 확인
    const btnSearch = container.querySelector('.btn-search');
    const isSearchHidden = !btnSearch ||
        btnSearch.style.display === 'none' ||
        btnSearch.classList.contains('d-none') ||
        btnSearch.classList.contains('btn-auth-hidden') ||
        btnSearch.hidden ||
        ((window.getComputedStyle && btnSearch.isConnected) && window.getComputedStyle(btnSearch).display === 'none');

    const containers = [pane];
    const vc = pane.querySelector ? pane.querySelector('.view-container') : null;
    if (vc && vc !== pane) containers.push(vc);
    const pp = pane.closest ? pane.closest('.tab-pane') : null;
    if (pp && pp !== pane) containers.push(pp);

    // =========================================================================
    // CASE A: 조회 버튼이 없고 새로고침 버튼만 있는 화면 (w_ja010a 등) -> 재조회 모드
    // =========================================================================
    if (isSearchHidden) {
        let reloaded = false;

        // 1. onSearch / onRetrieve 우선 실행 (대부분의 화면에서 onRefresh는 clearData 용도이므로 조회 함수를 먼저 호출)
        for (const c of containers) {
            if (c && typeof c.onSearch === 'function') {
                try {
                    c.onSearch(btn);
                    reloaded = true;
                    break;
                } catch (err) {
                    console.warn('[onToolbarRefresh:Reload] onSearch 실행 중 오류:', err);
                }
            } else if (c && typeof c.onRetrieve === 'function') {
                try {
                    c.onRetrieve(btn);
                    reloaded = true;
                    break;
                } catch (err) {
                    console.warn('[onToolbarRefresh:Reload] onRetrieve 실행 중 오류:', err);
                }
            }
        }

        // 2. onSearch / onRetrieve가 없는 화면이면 onRefresh fallback 실행
        if (!reloaded) {
            for (const c of containers) {
                if (c && typeof c.onRefresh === 'function') {
                    try {
                        c.onRefresh(btn);
                        reloaded = true;
                        break;
                    } catch (err) {
                        console.warn('[onToolbarRefresh:Reload] onRefresh 실행 중 오류:', err);
                    }
                }
            }
        }

        // 3. 재조회 후 버튼 권한 상태를 '조회 완료(isSearched=true)' 상태로 유지 (입력, 저장 등 활성화)
        if (window.ButtonRole && typeof window.ButtonRole.setSearchState === 'function') {
            window.ButtonRole.setSearchState(pane, true);
        }

        return;
    }

    // =========================================================================
    // CASE B: 조회 버튼이 있는 일반 화면 -> 초기화(Reset) 모드
    // =========================================================================

    // 0. 버튼 권한 모듈: 조회 전 초기 상태로 되돌림 (닫기, 조회만 활성화, 나머지 비활성화)
    if (window.ButtonRole && typeof window.ButtonRole.setSearchState === 'function') {
        window.ButtonRole.setSearchState(pane, false);
    }

    // 1. [선행 안전망] 어떤 화면이든 무조건 해당 탭 내의 모든 Tabulator 그리드 데이터 초기화
    clearAllTabulatorsInPane(pane);

    // 2. 화면 전용 초기화(onRefresh / onReset) 계약 함수 우선 실행
    let customRefreshed = false;
    for (const c of containers) {
        if (c && typeof c.onRefresh === 'function') {
            try {
                c.onRefresh(btn);
                customRefreshed = true;
                break;
            } catch (err) {
                console.warn('[onToolbarRefresh] onRefresh 실행 중 오류:', err);
            }
        } else if (c && typeof c.onReset === 'function') {
            try {
                c.onReset(btn);
                customRefreshed = true;
                break;
            } catch (err) {
                console.warn('[onToolbarRefresh] onReset 실행 중 오류:', err);
            }
        }
    }

    // 3. 커스텀 초기화가 없었던 경우 기본 폼/입력 필드 초기화 폴백
    if (!customRefreshed) {
        try {
            const forms = pane.querySelectorAll('form');
            forms.forEach(f => f.reset());

            const textareas = pane.querySelectorAll('textarea');
            textareas.forEach(t => t.value = '');

            if (typeof showToast === 'function') {
                showToast("화면이 초기화되었습니다.", "info");
            }
        } catch (err) {
            console.warn('[onToolbarRefresh] 기본 초기화 처리 중 경고:', err);
        }
    }

    // 4. [후행 안전망] 커스텀 onRefresh 실행 후에도 다시 한 번 모든 Tabulator 그리드가 완전히 비워졌는지 확인 및 초기화
    clearAllTabulatorsInPane(pane);

    if (typeof window.onRefresh === 'function' && window.onRefresh !== onToolbarRefresh) {
        try {
            window.onRefresh(btn);
        } catch (e) {}
    }
}

// Keep one visible focus border across master, detail and report panes.
const resultFocus = (() => {
    const grids = '.tabulator, .tabulator-aams-grid, .tabulator-dw-grid';
    const panels = '.report-card, .control-pdf, .control-tree, .master-section, .detail-section';
    const results = grids + ', ' + panels;
    const activeClass = 'aams-result-focus';
    const searched = new WeakSet();
    let current = null;
    let pointerTarget = null;
    function mark(next) {
        if (next === current) return;
        current?.classList.remove(activeClass);
        current = next;
        current?.classList.add(activeClass);
    }
    function show(pane) {
        if (!pane?.getClientRects?.().length) return;
        searched.add(pane);
        const visible = el => el.getClientRects().length && !el.closest('dialog, .filter-bar, .modal');
        const tables = Array.from(pane.querySelectorAll(grids)).filter(visible);
        mark(tables.find(el => el.matches('#master-grid, .control-grid, .master-grid, [id*="master" i]'))
            || tables[0] || Array.from(pane.querySelectorAll(panels)).find(visible) || null);
    }
    function follow(target) {
        const pane = target.closest?.('.tab-pane') || target.closest?.('.view-container');
        const next = target.closest?.(results);
        mark(pane && searched.has(pane) && next && pane.contains(next) ? next : null);
    }
    document.addEventListener('buttonSearchStateChanged', event => {
        const pane = event.detail?.pane || event.target;
        if (!event.detail?.isSearched) {
            searched.delete(pane);
            if (current && pane.contains(current)) mark(null);
        } else if (!searched.has(pane)) {
            show(pane);
        }
    });
    document.addEventListener('pointerdown', event => {
        pointerTarget = event.target;
        follow(pointerTarget);
        setTimeout(() => { pointerTarget = null; }, 0);
    }, true);
    document.addEventListener('focusin', event => follow(event.target), true);
    document.addEventListener('focusout', event => {
        if (current?.contains(event.target) && !current.contains(event.relatedTarget)
                && !current.contains(pointerTarget)) mark(null);
    }, true);
    window.addEventListener('blur', () => {
        mark(null);
        requestAnimationFrame(() => {
            if (document.hasFocus() && document.activeElement?.matches('iframe')) follow(document.activeElement);
        });
    });
    return {show};
})();

/**
 * Toolbar Action: [조회] (Search Active Tab)
 * @param {HTMLElement} btn
 */
function onToolbarSearch(btn) {
    if (btn && (btn.disabled || btn.classList.contains('disabled'))) return;
    const pane = getActiveTabPane(btn);
    if (!pane) return;

    // 상단 필터 날짜 입력값 유효성 검증 (예: 2026.09.41 등 유효하지 않은 날짜 차단)
    if (typeof window.isValidDate === 'function') {
        const dateInputs = pane.querySelectorAll('.filter-bar .aams-calendar-input, .filter-bar .range-calendar-input, .filter-bar input[name="ymd"], .filter-bar input[name="fYmd"], .filter-bar input[name="tYmd"]');
        for (let i = 0; i < dateInputs.length; i++) {
            const inp = dateInputs[i];
            if (!inp || inp.offsetParent === null) continue;
            const name = (inp.name || '').toLowerCase();
            if (name === 'ym' || name === 'fmm' || name === 'tmm' || name === 'yyyy') continue;
            const val = (inp.value || '').trim();
            if (val && !window.isValidDate(val)) {
                if (typeof window.showToast === 'function') {
                    window.showToast('날짜를 다시 확인해 주세요.', 'warning');
                }
                inp.focus();
                return;
            }
        }
    }

    // 작업일자 미동기화 알림 해제 (수단 C)
    if (window.WorkDateSyncManager && typeof window.WorkDateSyncManager.clearTabNoticeForPane === 'function') {
        window.WorkDateSyncManager.clearTabNoticeForPane(pane);
    }

    // 조회 실행 완료 상태 전환 (조회 버튼 비활성화, 나머지 권한 버튼 활성화)
    if (window.ButtonRole && typeof window.ButtonRole.setSearchState === 'function') {
        window.ButtonRole.setSearchState(pane, true);
    }
    resultFocus.show(pane);

    if (typeof pane.onSearch === 'function') {
        pane.onSearch(btn);
        return;
    }
    if (typeof pane.loadData === 'function') {
        pane.loadData();
        return;
    }
    if (typeof pane.onCorpGrChange === 'function') {
        const filterSelect = pane.querySelector('select[name="corpGr"]') || pane.querySelector('#filterCorpGr');
        const val = filterSelect ? filterSelect.value : "";
        pane.onCorpGrChange(val);
        return;
    }

    if (typeof window.onSearch === 'function' && window.onSearch !== onToolbarSearch) {
        window.onSearch(btn);
    }
}

const panesWithSaveConfirmation = new WeakSet();

function confirmSaveChanges(pane, message = '변경된 내용을 저장하시겠습니까?') {
    return panesWithSaveConfirmation.has(pane) || window.confirm(message);
}

/**
 * Toolbar Action: [저장] (Save Active Tab)
 * @param {HTMLElement} btn
 */
function onToolbarSave(btn, { confirmed = false } = {}) {
    if (btn && (btn.disabled || btn.classList.contains('disabled'))) return false;
    const pane = getActiveTabPane(btn);
    if (!pane) return false;
    if (pane.pendingToolbarSave) return pane.pendingToolbarSave;
    if (window.AamsPastDateLock && typeof window.AamsPastDateLock.guardMutation === 'function' && window.AamsPastDateLock.guardMutation(pane)) return false;
    if (!confirmed) {
        if (!hasUnsavedChangesInPane(pane)) {
            window.alert('변경된 내용이 없습니다.');
            return false;
        }
        if (!confirmSaveChanges(pane, pane.getSaveConfirmationMessage?.())) return false;
    }

    if (typeof pane.onSave === 'function') {
        let result;
        panesWithSaveConfirmation.add(pane);
        try {
            result = pane.onSave(btn);
        } finally {
            panesWithSaveConfirmation.delete(pane);
        }
        if (result && typeof result.then === 'function') {
            pane.pendingToolbarSave = Promise.resolve(result).finally(() => {
                delete pane.pendingToolbarSave;
            });
            return pane.pendingToolbarSave;
        }
        return result;
    }

    pane.dispatchEvent(new CustomEvent('toolbarSave', { bubbles: true, detail: { pane: pane } }));

    if (typeof window.onSave === 'function' && window.onSave !== onToolbarSave) {
        return window.onSave(btn);
    }
}

/**
 * Toolbar Action: [엑셀] (Export Active Master Grid to Excel)
 * @param {HTMLElement} btn
 */
function onToolbarExcel(btn) {
    if (btn && (btn.disabled || btn.classList.contains('disabled'))) return;
    const pane = getActiveTabPane(btn);
    if (!pane) return;

    if (typeof pane.onExcel === 'function') {
        pane.onExcel(btn);
        return;
    }

    const gridEl = pane.querySelector('#master-grid')
                || pane.querySelector('.master-grid-section .tabulator-aams-grid')
                || pane.querySelector('.master-grid-wrapper .tabulator-aams-grid')
                || pane.querySelector('.tabulator-aams-grid');

    if (gridEl && typeof Tabulator !== 'undefined' && typeof Tabulator.findTable === 'function') {
        let table = Tabulator.findTable(gridEl);
        if (Array.isArray(table)) {
            table = table[0];
        }
        if (table && typeof table.download === 'function') {
            const titleEl = pane.querySelector('.breadcrumb span') || document.querySelector('.tab-item.active .tab-title');
            const fileName = (titleEl ? titleEl.textContent.trim().replace(/[\\/:*?"<>|]/g, '_') : 'export') + '.xlsx';
            try {
                table.download("xlsx", fileName);
            } catch (e) {
                table.download("csv", (titleEl ? titleEl.textContent.trim() : 'export') + '.csv');
            }
            return;
        }
    }

    if (typeof window.onExcel === 'function' && window.onExcel !== onToolbarExcel) {
        window.onExcel(btn);
    }
}

/**
 * Toolbar Action: [복사] (Copy Selected Row in Master Grid to New Row)
 * 개발지침: 복사는 선택한 마스터 그리드의 row를 복사해서 마스터 그리드에 새로운 행을 만든다.
 * 신규로 추가된 행(isNew: true)에 대해서 인라인 수정을 허용한다.
 * @param {HTMLElement} btn
 */
function onToolbarCopy(btn) {
    if (btn && (btn.disabled || btn.classList.contains('disabled'))) return;
    const pane = getActiveTabPane(btn);
    if (!pane) return;
    if (window.AamsPastDateLock && typeof window.AamsPastDateLock.guardMutation === 'function' && window.AamsPastDateLock.guardMutation(pane)) return;

    // 1. 화면 전용 onCopy / onRowCopy 계약 함수 우선 실행
    if (typeof pane.onCopy === 'function') {
        pane.onCopy(btn);
        return;
    }
    if (typeof pane.onRowCopy === 'function') {
        pane.onRowCopy(btn);
        return;
    }

    // 2. 마스터 그리드 자동 탐색
    const gridEl = pane.querySelector('#master-grid')
                || pane.querySelector('.master-grid-section .tabulator-aams-grid')
                || pane.querySelector('.master-grid-wrapper .tabulator-aams-grid')
                || pane.querySelector('.tabulator-aams-grid');

    if (!gridEl || typeof Tabulator === 'undefined' || typeof Tabulator.findTable !== 'function') {
        console.warn('[onToolbarCopy] 복사 대상 그리드를 찾을 수 없습니다.');
        return;
    }

    let table = Tabulator.findTable(gridEl);
    if (Array.isArray(table)) table = table[0];
    if (!table) return;

    // 3. 선택된 행 확인
    const selectedRows = typeof table.getSelectedRows === 'function' ? table.getSelectedRows() : [];
    if (!selectedRows || selectedRows.length === 0) {
        if (typeof showToast === 'function') {
            showToast("복사할 행을 먼저 선택해주세요.", "warning");
        } else {
            alert("복사할 행을 먼저 선택해주세요.");
        }
        return;
    }

    const selectedRow = selectedRows[0];
    const originalData = selectedRow.getData ? selectedRow.getData() : {};
    if (isSummaryTarget(selectedRow)) {
        if (typeof showToast === 'function') {
            showToast("합계 행은 복사할 수 없습니다.", "warning");
        } else {
            alert("합계 행은 복사할 수 없습니다.");
        }
        return;
    }

    // 4. 데이터 딥 카피 & 신규 행 플래그 설정 (예외규칙: isNew: true, 그룹 가림 해제: isFirstInGroup: true)
    let copiedData = JSON.parse(JSON.stringify(originalData));
    delete copiedData._rowId;
    copiedData.isNew = true;
    copiedData.isUpdated = false;
    copiedData.isDeleted = false;
    copiedData.rowStatus = 'C';
    copiedData.isFirstInGroup = true;

    // suppressRepeating 컬럼에 값이 비어 있는 경우(상위 행 병합형) 상위 행에서 보완
    if (typeof table.getRows === 'function' && typeof table.getColumns === 'function') {
        const allRows = table.getRows();
        const selectedIdx = allRows.indexOf(selectedRow);
        if (selectedIdx > 0) {
            (table.getColumns() || []).forEach(function(col) {
                const def = col.getDefinition ? col.getDefinition() : {};
                const field = col.getField ? col.getField() : def.field;
                if (!field || !def.suppressRepeating) return;
                const val = copiedData[field];
                if (val === null || val === undefined || val === '') {
                    for (let i = selectedIdx - 1; i >= 0; i--) {
                        const prevData = allRows[i].getData ? allRows[i].getData() : {};
                        if (isSummaryTarget(prevData)) continue;
                        if (prevData[field] !== null && prevData[field] !== undefined && prevData[field] !== '') {
                            copiedData[field] = prevData[field];
                            break;
                        }
                    }
                }
            });
        }
    }

    // 화면 전용 복사 행 보정 함수가 있다면 적용
    if (typeof pane.getCopiedRowData === 'function') {
        copiedData = Object.assign(copiedData, pane.getCopiedRowData(copiedData, originalData) || {});
    }

    // 5. 그리드 최상단에 신규 행 추가 및 순번 1부터 재정렬
    const addPromise = (table._cudManager && typeof table._cudManager.addRow === 'function')
        ? table._cudManager.addRow(copiedData, true)
        : table.addRow(copiedData, true);

    addPromise.then(function(newRow) {
        if (!newRow) return;
        window.AamsNewRow.markCopied(newRow.getData());
        table.deselectRow();
        newRow.select();
        resequenceMasterRows(table);
        try { newRow.scrollTo(); } catch (e) {}

        if (typeof pane.onRowSelect === 'function') {
            pane.onRowSelect(newRow.getData(), newRow);
        }

        pane.dispatchEvent(new CustomEvent('masterRowCopied', {
            bubbles: true,
            detail: { row: newRow, data: newRow.getData(), originalData: originalData }
        }));

        if (typeof showToast === 'function') {
            showToast("선택한 행이 복사되어 최상단에 추가되었습니다.", "success");
        }
    }).catch(function(err) {
        console.error('[onToolbarCopy] 행 복사 처리 실패:', err);
    });

    if (typeof window.onCopy === 'function' && window.onCopy !== onToolbarCopy) {
        window.onCopy(btn);
    }
}

/**
 * Toolbar Action: [삭제] (Delete Selected Row in Master Grid)
 * @param {HTMLElement} btn
 */
function onToolbarDelete(btn) {
    if (btn && (btn.disabled || btn.classList.contains('disabled'))) return;
    const pane = getActiveTabPane(btn);
    if (!pane) return;
    if (window.AamsPastDateLock && typeof window.AamsPastDateLock.guardMutation === 'function' && window.AamsPastDateLock.guardMutation(pane)) return;

    if (typeof pane.onDelete === 'function') {
        pane.onDelete(btn);
        return;
    }

    const gridEl = pane.querySelector('#master-grid')
                || pane.querySelector('.master-grid-section .tabulator-aams-grid')
                || pane.querySelector('.master-grid-wrapper .tabulator-aams-grid')
                || pane.querySelector('.tabulator-aams-grid');

    if (gridEl && typeof Tabulator !== 'undefined' && typeof Tabulator.findTable === 'function') {
        let table = Tabulator.findTable(gridEl);
        if (Array.isArray(table)) table = table[0];
        if (table) {
            const selectedRows = typeof table.getSelectedRows === 'function' ? table.getSelectedRows() : [];
            if (!selectedRows || selectedRows.length === 0) {
                if (typeof showToast === 'function') {
                    showToast("삭제할 행을 먼저 선택해주세요.", "warning");
                } else {
                    alert("삭제할 행을 먼저 선택해주세요.");
                }
                return;
            }

            if (!confirm("선택한 행을 삭제하시겠습니까?")) {
                return;
            }

            const targetRow = selectedRows[0];
            const rowData = targetRow.getData ? targetRow.getData() : {};
            if (isSummaryTarget(targetRow)) {
                if (typeof showToast === 'function') {
                    showToast("합계 행은 삭제할 수 없습니다.", "warning");
                } else {
                    alert("합계 행은 삭제할 수 없습니다.");
                }
                return;
            }
            const dataRowsBeforeDelete = (typeof table.getRows === 'function' ? table.getRows() : []).filter(function(r) {
                return !isSummaryTarget(r);
            });
            const deletedIndex = dataRowsBeforeDelete.indexOf(targetRow);

            const finalizeDelete = function(toastMessage) {
                resequenceMasterRows(table);
                const remainingRows = (typeof table.getRows === 'function' ? table.getRows() : []).filter(function(r) {
                    return !isSummaryTarget(r);
                });
                if (remainingRows.length > 0 && deletedIndex >= 0) {
                    const nextIndex = deletedIndex < remainingRows.length
                        ? deletedIndex
                        : remainingRows.length - 1;
                    const nextRow = remainingRows[nextIndex];
                    if (nextRow) {
                        if (typeof table.deselectRow === 'function') table.deselectRow();
                        if (typeof nextRow.select === 'function') nextRow.select();
                        try { nextRow.scrollTo(); } catch (e) {}
                        if (typeof pane.onRowSelect === 'function') {
                            pane.onRowSelect(nextRow.getData(), nextRow);
                        }
                    }
                }
                if (typeof showToast === 'function') {
                    showToast(toastMessage, "info");
                }
                pane.dispatchEvent(new CustomEvent('masterRowDeleted', {
                    bubbles: true,
                    detail: { data: rowData }
                }));
            };

            if (table._cudManager && typeof table._cudManager.deleteRow === 'function') {
                table._cudManager.deleteRow(targetRow).then(function() {
                    finalizeDelete("행이 삭제되었습니다. [저장] 시 최종 반영됩니다.");
                }).catch(function(err) {
                    console.error('[onToolbarDelete] 행 삭제 실패:', err);
                });
                return;
            }

            targetRow.delete().then(function() {
                finalizeDelete("행이 삭제되었습니다.");
            }).catch(function(err) {
                console.error('[onToolbarDelete] 행 삭제 실패:', err);
            });
            return;
        }
    }

    if (typeof window.onDelete === 'function' && window.onDelete !== onToolbarDelete) {
        window.onDelete(btn);
    }
}

/**
 * Helper: 화면의 제목(타이틀) 추출
 * @param {HTMLElement} pane
 * @returns {string}
 */
function getPaneTitle(pane) {
    if (!pane) return 'AAMS 인쇄';
    const titleEl = pane.querySelector('.breadcrumb strong.active')
                 || pane.querySelector('.breadcrumb span')
                 || document.querySelector('.tab-item.active .tab-title');
    return titleEl ? titleEl.textContent.trim() : 'AAMS 리포트';
}

/**
 * Toolbar Action: [인쇄] (Print Specified Grid, MRD Report, or Tab Content)
 * 개발지침: 화면에서 변수로 특정그리드(printGrid) 또는 mrd 파일(mrdName) 등을 전달받아서 해당 부분을 인쇄한다.
 * @param {HTMLElement} btn
 */
function onToolbarPrint(btn) {
    if (btn && (btn.disabled || btn.classList.contains('disabled'))) return;
    const pane = getActiveTabPane(btn);
    if (!pane) return;

    // 1. 화면 전용 커스텀 onPrint 훅 우선 실행
    if (typeof pane.onPrint === 'function') {
        pane.onPrint(btn);
        return;
    }

    const title = getPaneTitle(pane);

    // 2. [MRD 리포트 인쇄] 화면에 변수로 mrdName이 지정되었거나, 화면 내에 이미 로드된 리포트 iframe이 있는 경우
    const mrdName = pane.mrdName
                 || pane.mrdFile
                 || pane.reportName
                 || (pane.dataset ? (pane.dataset.mrdName || pane.dataset.mrdFile || pane.dataset.reportName) : null);

    // 2-1. 화면 내에 이미 활성화된 리포트 미리보기 iframe이 있는 경우
    const reportFrame = pane.querySelector('#report-frame, iframe.report-iframe, iframe[id*="report"]');
    if (reportFrame && reportFrame.contentWindow && reportFrame.src && !reportFrame.src.includes('about:blank')) {
        try {
            reportFrame.contentWindow.focus();
            reportFrame.contentWindow.print();
            return;
        } catch (err) {
            console.warn('[onToolbarPrint] 리포트 iframe 직접 인쇄 실패, 백엔드 URL로 재시도:', err);
        }
    }

    // 2-2. 화면에 mrdName 변수가 전달된 경우 백엔드 리포트 생성 후 무간섭 인쇄
    if (mrdName) {
        let params = {};
        if (typeof pane.getMrdParams === 'function') {
            params = pane.getMrdParams(pane) || {};
        } else if (pane.mrdParams) {
            params = typeof pane.mrdParams === 'function' ? pane.mrdParams() : pane.mrdParams;
        } else if (typeof pane.getReportParams === 'function') {
            params = pane.getReportParams(pane) || {};
        }

        const corpGrSelect = pane.querySelector('select[name="corpGr"]') || pane.querySelector('#filterCorpGr');
        const corpGr = (corpGrSelect && corpGrSelect.value) ? corpGrSelect.value : (window.currentCorpGr || '');

        printMrdReport(mrdName, params, { corpGr: corpGr, downloadName: title });
        return;
    }

    // 3. [특정 그리드 인쇄] 화면에 변수로 특정 그리드가 지정된 경우 (pane.printGrid 또는 pane.dataset.printGrid)
    const gridTarget = pane.printGrid
                    || pane.targetGrid
                    || (pane.dataset ? pane.dataset.printGrid : null);

    if (gridTarget) {
        let targetEl = null;
        let targetTable = null;

        if (typeof gridTarget === 'string') {
            targetEl = pane.querySelector(gridTarget) || document.querySelector(gridTarget);
            if (targetEl && typeof Tabulator !== 'undefined' && typeof Tabulator.findTable === 'function') {
                targetTable = Tabulator.findTable(targetEl);
                if (Array.isArray(targetTable)) targetTable = targetTable[0];
            }
        } else if (gridTarget && gridTarget.addRow) {
            // Tabulator 인스턴스가 직접 전달된 경우
            targetTable = gridTarget;
        } else if (gridTarget instanceof HTMLElement) {
            targetEl = gridTarget;
            if (typeof Tabulator !== 'undefined' && typeof Tabulator.findTable === 'function') {
                targetTable = Tabulator.findTable(targetEl);
                if (Array.isArray(targetTable)) targetTable = targetTable[0];
            }
        }

        if (targetTable) {
            printTabulatorGrid(targetTable, title);
            return;
        } else if (targetEl) {
            printElementHtml(targetEl, title);
            return;
        }
    }

    // 4. [기본 마스터 그리드 인쇄] 별도 변수 지정이 없으면 pane 내의 기본 마스터 그리드 자동 탐색 및 인쇄
    const defaultGridEl = pane.querySelector('#master-grid')
                       || pane.querySelector('.master-grid-section .tabulator-aams-grid')
                       || pane.querySelector('.master-grid-wrapper .tabulator-aams-grid')
                       || pane.querySelector('.tabulator-aams-grid');

    if (defaultGridEl && typeof Tabulator !== 'undefined' && typeof Tabulator.findTable === 'function') {
        let masterTable = Tabulator.findTable(defaultGridEl);
        if (Array.isArray(masterTable)) masterTable = masterTable[0];
        if (masterTable) {
            printTabulatorGrid(masterTable, title);
            return;
        }
    }

    // 5. [전체 영역 인쇄 폴백] 그리드도 없는 경우 활성 탭 전체 인쇄
    printElementHtml(pane, title);

    if (typeof window.onPrint === 'function' && window.onPrint !== onToolbarPrint) {
        window.onPrint(btn);
    }
}

/**
 * MRD 리포트 인쇄 헬퍼: PDF 미리보기 스트림을 숨김 iframe에 로드 후 인쇄 대화상자 호출
 * @param {string} mrdName - MRD 파일명 (예: "rd_ja010b.mrd")
 * @param {Object} params - 파라미터 맵
 * @param {Object} options - 옵션 { corpGr, downloadName }
 */
function printMrdReport(mrdName, params, options) {
    if (!mrdName) return;
    options = options || {};
    const corpGr = options.corpGr || (typeof getFilterCorpGr === 'function' ? getFilterCorpGr() : (window.currentCorpGr || ''));
    
    const previewUrl = window.AamsReport && typeof window.AamsReport.buildPreviewUrl === 'function'
        ? window.AamsReport.buildPreviewUrl(mrdName, params, { corpGr: corpGr, downloadName: options.downloadName })
        : ('/api/common/rd/preview?mrdName=' + encodeURIComponent(mrdName) + '&corpGr=' + encodeURIComponent(corpGr));

    if (typeof showToast === 'function') {
        showToast("리포트 인쇄를 준비하고 있습니다...", "info");
    }

    let printFrame = document.getElementById('aams-hidden-print-frame');
    if (!printFrame) {
        printFrame = document.createElement('iframe');
        printFrame.id = 'aams-hidden-print-frame';
        printFrame.style.position = 'fixed';
        printFrame.style.right = '0';
        printFrame.style.bottom = '0';
        printFrame.style.width = '0';
        printFrame.style.height = '0';
        printFrame.style.border = '0';
        document.body.appendChild(printFrame);
    }

    printFrame.onload = function() {
        setTimeout(function() {
            try {
                printFrame.contentWindow.focus();
                printFrame.contentWindow.print();
            } catch (e) {
                console.warn('[printMrdReport] iframe 인쇄 실패, 새 창으로 인쇄 시도:', e);
                window.open(previewUrl, '_blank');
            }
        }, 500);
    };

    printFrame.src = previewUrl;
}

/**
 * Tabulator 그리드 인쇄 헬퍼
 * @param {Object} table - Tabulator 인스턴스
 * @param {string} title - 인쇄 문서 제목
 */
function printTabulatorGrid(table, title) {
    if (!table) return;

    // 1. Tabulator 내장 print 모듈 시도
    try {
        if (typeof table.print === 'function') {
            table.print(false, true);
            return;
        }
    } catch (err) {
        console.warn('[printTabulatorGrid] table.print() 실패, HTML 직접 추출 인쇄 폴백:', err);
    }

    // 2. HTML 추출 기반 인쇄 팝업 폴백
    const tableEl = table.element || table;
    printElementHtml(tableEl, title);
}

/**
 * DOM 엘리먼트 HTML 추출 인쇄 헬퍼 (깔끔한 전용 인쇄 창 생성)
 * @param {HTMLElement} element
 * @param {string} title
 */
function printElementHtml(element, title) {
    if (!element) {
        window.print();
        return;
    }

    const printWin = window.open('', '_blank', 'width=1100,height=800,menubar=no,status=no,toolbar=no');
    if (!printWin) {
        // 팝업 차단된 경우 기본 브라우저 인쇄
        window.print();
        return;
    }

    const styles = Array.from(document.querySelectorAll('link[rel="stylesheet"], style'))
        .map(s => s.outerHTML).join('\n');

    printWin.document.open();
    printWin.document.write(`
        <!DOCTYPE html>
        <html lang="ko">
        <head>
            <meta charset="UTF-8">
            <title>${title || 'AAMS 문서 인쇄'}</title>
            ${styles}
            <style>
                @media print {
                    @page { size: auto; margin: 10mm; }
                    body { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
                }
                body {
                    background: #ffffff !important;
                    color: #000000 !important;
                    font-family: -apple-system, BlinkMacSystemFont, "Malgun Gothic", "맑은 고딕", sans-serif;
                    padding: 20px;
                }
                .print-header {
                    margin-bottom: 16px;
                    padding-bottom: 8px;
                    border-bottom: 2px solid #0f172a;
                    display: flex;
                    justify-content: space-between;
                    align-items: center;
                }
                .print-header h2 {
                    margin: 0;
                    font-size: 18px;
                    color: #0f172a;
                }
                .print-header .print-date {
                    font-size: 11px;
                    color: #64748b;
                }
            </style>
        </head>
        <body>
            <div class="print-header">
                <h2>${title || 'AAMS 데이터 출력'}</h2>
                <div class="print-date">인쇄일시: ${new Date().toLocaleString()}</div>
            </div>
            <div class="print-body">
                ${element.innerHTML}
            </div>
            <script>
                window.onload = function() {
                    window.focus();
                    window.print();
                    setTimeout(function() { window.close(); }, 1000);
                };
            </script>
        </body>
        </html>
    `);
    printWin.document.close();
}

/* ==========================================================================
   AAMS Grid Sub-Action Navigator Engine (파워빌더 fw_u_dw2subbtn 표준 6버튼)
   ========================================================================== */

function getGridFromNavBtn(btn) {
    if (!btn) return null;
    const group = btn.closest('.grid-nav-group') || btn;
    const targetSelector = group.getAttribute('data-target-grid') || btn.getAttribute('data-target-grid') || '#gridDetail';
    const pane = (typeof getActiveTabPane === 'function') ? getActiveTabPane(btn) : (btn.closest('.tab-pane') || btn.closest('.view-container'));
    
    // 1. pane 내부에서 targetSelector 탐색
    let targetEl = null;
    if (pane) {
        targetEl = pane.querySelector(targetSelector);
    }
    if (!targetEl) {
        targetEl = document.querySelector(targetSelector);
    }
    if (!targetEl) return null;
    
    // 2. Tabulator 인스턴스 획득
    if (typeof Tabulator !== 'undefined' && typeof Tabulator.findTable === 'function') {
        const found = Tabulator.findTable(targetEl);
        if (found) {
            return Array.isArray(found) ? found[0] : found;
        }
    }
    return null;
}

function getNavFileName(btn) {
    if (!btn) return '상세목록';
    const group = btn.closest('.grid-nav-group') || btn;
    return group.getAttribute('data-file-name') || btn.getAttribute('data-file-name') || '상세목록';
}

function getSelectedGridRowData(grid) {
    if (!grid) return null;
    if (typeof grid.getSelectedData === 'function') {
        const selectedData = grid.getSelectedData();
        if (Array.isArray(selectedData) && selectedData.length > 0) return selectedData[0];
    }
    if (typeof grid.getSelectedRows === 'function') {
        const selectedRows = grid.getSelectedRows();
        if (Array.isArray(selectedRows) && selectedRows.length > 0 && typeof selectedRows[0].getData === 'function') {
            return selectedRows[0].getData();
        }
    }
    return null;
}

function getGridNavKeySuffix(btn, pane, detailGrid) {
    if (!pane || typeof Tabulator === 'undefined' || typeof Tabulator.findTable !== 'function') return '';

    const gridElements = Array.from(pane.querySelectorAll('.tabulator-aams-grid, .tabulator-dw-grid'));
    let selectedData = null;

    for (const gridElement of gridElements) {
        const found = Tabulator.findTable(gridElement);
        const grid = Array.isArray(found) ? found[0] : found;
        if (!grid || grid === detailGrid) continue;
        selectedData = getSelectedGridRowData(grid);
        if (selectedData) break;
    }

    if (!selectedData) selectedData = getSelectedGridRowData(detailGrid);
    if (!selectedData || typeof selectedData !== 'object') return '';

    const preferredOrder = ['fundcd', 'jmcd', 'oldjmcd', 'newjmcd'];
    const codeEntries = Object.keys(selectedData).filter(function (key) {
        const normalized = String(key).replace(/[_-]/g, '').toLowerCase();
        if (normalized === 'corpgr' || normalized === 'corpgroup') return false;
        return normalized.endsWith('cd') || normalized === 'rcd';
    }).map(function (key) {
        const normalized = String(key).replace(/[_-]/g, '').toLowerCase();
        return { key: key, normalized: normalized, value: selectedData[key] };
    }).filter(function (entry) {
        return entry.value !== null && entry.value !== undefined && String(entry.value).trim() !== '' && String(entry.value).trim() !== '%';
    }).sort(function (a, b) {
        const ai = preferredOrder.indexOf(a.normalized);
        const bi = preferredOrder.indexOf(b.normalized);
        const ar = ai < 0 ? preferredOrder.length : ai;
        const br = bi < 0 ? preferredOrder.length : bi;
        return ar === br ? a.key.localeCompare(b.key) : ar - br;
    });

    const usedValues = new Set();
    const parts = [];
    for (const entry of codeEntries) {
        const rawValue = String(entry.value).trim();
        if (usedValues.has(rawValue)) continue;
        usedValues.add(rawValue);
        const safeKey = String(entry.key).replace(/[^a-zA-Z0-9_-]/g, '');
        const safeValue = rawValue.replace(/[\\/:*?"<>|\s]/g, '_').slice(0, 40);
        if (safeValue) parts.push((safeKey ? safeKey + '-' : '') + safeValue);
        if (parts.length >= 4) break;
    }

    return parts.join('_').slice(0, 140);
}

function onGridNavSave(btn) {
    const pane = getActiveTabPane(btn);
    if (typeof pane?.onDetailSave === 'function') return pane.onDetailSave(btn);
    return onToolbarSave(btn);
}

function onGridNavLoad(btn) {
    const pane = getActiveTabPane(btn);
    if (typeof pane?.onDetailLoad === 'function') return pane.onDetailLoad(btn);
    return onToolbarSearch(btn);
}

function onGridNavExcel(btn) {
    if (btn && (btn.disabled || btn.classList.contains('disabled'))) return;
    const pane = (typeof getActiveTabPane === 'function')
        ? getActiveTabPane(btn)
        : (btn ? (btn.closest('.tab-pane') || btn.closest('.view-container')) : null);
    if (!pane) return;

    if (!btn.closest('[data-grid-nav-local]') && typeof pane.onDetailExcel === 'function') {
        pane.onDetailExcel(btn);
        return;
    }

    const grid = getGridFromNavBtn(btn);
    if (grid && typeof grid.download === 'function') {
        const fileName = getNavFileName(btn);
        const safeFileName = String(fileName || '상세목록').trim().replace(/[\\/:*?"<>|]/g, '_') || '상세목록';
        const keySuffix = getGridNavKeySuffix(btn, pane, grid);
        const ymd = (typeof getFilterYmd === 'function') ? getFilterYmd(pane, 'YYYYMMDD') : '';
        const downloadName = safeFileName + (keySuffix ? '_' + keySuffix : '') + (ymd ? '_' + ymd : '');
        try {
            grid.download('xlsx', downloadName + '.xlsx');
        } catch (e) {
            grid.download('csv', downloadName + '.csv');
        }
        return;
    }

    if (typeof window.onDetailExcel === 'function' && window.onDetailExcel !== onGridNavExcel) {
        window.onDetailExcel(btn);
        return;
    }

    console.warn('[onGridNavExcel] 대상 DETAIL 그리드를 찾을 수 없습니다.');
}

function onGridNavAdd(btn) {
    if (btn && (btn.disabled || btn.classList.contains('disabled'))) return;
    const pane = (typeof getActiveTabPane === 'function') ? getActiveTabPane(btn) : null;
    if (pane && window.AamsPastDateLock && typeof window.AamsPastDateLock.guardMutation === 'function' && window.AamsPastDateLock.guardMutation(pane)) return;
    if (pane && typeof pane.onDetailInput === 'function') {
        pane.onDetailInput(btn);
        return;
    }
    if (pane && typeof pane.onDetailAdd === 'function') {
        pane.onDetailAdd(btn);
        return;
    }
    const grid = getGridFromNavBtn(btn);
    if (!grid) return;
    
    // 합계행이 존재하는지 확인하여 합계행 바로 위에 추가
    const rows = grid.getRows();
    const summaryRow = rows.find(r => r.getData() && r.getData().isSummaryRow);
    const newRowData = { isNew: true, _isNew: true };
    
    return (grid._cudManager || grid).addRow(newRowData, !!summaryRow, summaryRow).then(newRow => {
        if (!newRow) return;
        grid.deselectRow();
        newRow.select();
        window.AamsNewRow.finish(newRow.getData());
        newRow.scrollTo();
    });
}

function onGridNavCopy(btn) {
    if (btn && (btn.disabled || btn.classList.contains('disabled'))) return;
    const pane = (typeof getActiveTabPane === 'function') ? getActiveTabPane(btn) : null;
    if (pane && window.AamsPastDateLock && typeof window.AamsPastDateLock.guardMutation === 'function' && window.AamsPastDateLock.guardMutation(pane)) return;
    if (pane && typeof pane.onDetailCopy === 'function') {
        pane.onDetailCopy(btn);
        return;
    }
    const grid = getGridFromNavBtn(btn);
    if (!grid) return;
    
    const selectedRows = grid.getSelectedRows();
    if (!selectedRows || selectedRows.length === 0) {
        if (typeof showToast === 'function') showToast('복사할 행을 먼저 선택해주세요.', 'warning');
        return;
    }
    const targetRow = selectedRows[0];
    const srcData = targetRow.getData();
    if (srcData && srcData.isSummaryRow) return;
    
    const copiedData = Object.assign({}, srcData, { isNew: true, _isNew: true, isUpdated: false, isDeleted: false });
    delete copiedData._rowId;
    (grid._cudManager || grid).addRow(copiedData, false, targetRow).then(newRow => {
        if (newRow) {
            window.AamsNewRow.markCopied(newRow.getData());
            grid.deselectRow();
            newRow.select();
            newRow.scrollTo();
            if (typeof showToast === 'function') showToast('행이 복사되었습니다.', 'info');
        }
    });
}

function onGridNavDelete(btn) {
    if (btn && (btn.disabled || btn.classList.contains('disabled'))) return;
    const pane = (typeof getActiveTabPane === 'function') ? getActiveTabPane(btn) : null;
    if (pane && window.AamsPastDateLock && typeof window.AamsPastDateLock.guardMutation === 'function' && window.AamsPastDateLock.guardMutation(pane)) return;
    if (pane && typeof pane.onDetailDelete === 'function') {
        pane.onDetailDelete(btn);
        return;
    }
    const grid = getGridFromNavBtn(btn);
    if (!grid) return;
    
    const selectedRows = grid.getSelectedRows();
    if (!selectedRows || selectedRows.length === 0) {
        if (typeof showToast === 'function') showToast('삭제할 행을 먼저 선택해주세요.', 'warning');
        return;
    }
    const targetRow = selectedRows[0];
    const data = targetRow.getData();
    if (data && data.isSummaryRow) return;
    
    if (data.isNew || data._isNew) {
        if (grid._cudManager) grid._cudManager.deleteRow(targetRow);
        else targetRow.delete();
        if (typeof showToast === 'function') showToast('신규 행이 삭제되었습니다.', 'info');
    } else {
        targetRow.update({ isDeleted: true, _isDeleted: true });
        targetRow.getElement().classList.add('row-deleted');
        if (typeof showToast === 'function') showToast('삭제 플래그가 설정되었습니다. 저장 시 반영됩니다.', 'info');
    }
}

function onGridNavFirst(btn) {
    const pane = (typeof getActiveTabPane === 'function') ? getActiveTabPane(btn) : null;
    if (!btn.closest('[data-grid-nav-local]') && pane && typeof pane.onDetailFirst === 'function') {
        pane.onDetailFirst(btn);
        return;
    }
    const grid = getGridFromNavBtn(btn);
    if (!grid) return;
    const rows = grid.getRows();
    const normalRows = rows.filter(r => r.getData() && !r.getData().isSummaryRow);
    if (normalRows.length > 0) {
        grid.deselectRow();
        normalRows[0].select();
        normalRows[0].scrollTo();
    }
}

function onGridNavPrev(btn) {
    const pane = (typeof getActiveTabPane === 'function') ? getActiveTabPane(btn) : null;
    if (pane && typeof pane.onDetailPrev === 'function') {
        pane.onDetailPrev(btn);
        return;
    }
    const grid = getGridFromNavBtn(btn);
    if (!grid) return;
    const rows = grid.getRows();
    const normalRows = rows.filter(r => r.getData() && !r.getData().isSummaryRow);
    if (normalRows.length === 0) return;

    const selectedRows = grid.getSelectedRows();
    let targetIndex = 0;
    if (selectedRows && selectedRows.length > 0) {
        const currentSelected = selectedRows[0];
        const currIdx = normalRows.indexOf(currentSelected);
        if (currIdx > 0) {
            targetIndex = currIdx - 1;
        } else {
            targetIndex = 0;
        }
    }
    grid.deselectRow();
    const targetRow = normalRows[targetIndex];
    targetRow.select();
    targetRow.scrollTo();
}

function onGridNavNext(btn) {
    const pane = (typeof getActiveTabPane === 'function') ? getActiveTabPane(btn) : null;
    if (pane && typeof pane.onDetailNext === 'function') {
        pane.onDetailNext(btn);
        return;
    }
    const grid = getGridFromNavBtn(btn);
    if (!grid) return;
    const rows = grid.getRows();
    const normalRows = rows.filter(r => r.getData() && !r.getData().isSummaryRow);
    if (normalRows.length === 0) return;

    const selectedRows = grid.getSelectedRows();
    let targetIndex = 0;
    if (selectedRows && selectedRows.length > 0) {
        const currentSelected = selectedRows[0];
        const currIdx = normalRows.indexOf(currentSelected);
        if (currIdx >= 0 && currIdx < normalRows.length - 1) {
            targetIndex = currIdx + 1;
        } else {
            targetIndex = normalRows.length - 1;
        }
    }
    grid.deselectRow();
    const targetRow = normalRows[targetIndex];
    targetRow.select();
    targetRow.scrollTo();
}

function onGridNavLast(btn) {
    const pane = (typeof getActiveTabPane === 'function') ? getActiveTabPane(btn) : null;
    if (!btn.closest('[data-grid-nav-local]') && pane && typeof pane.onDetailLast === 'function') {
        pane.onDetailLast(btn);
        return;
    }
    const grid = getGridFromNavBtn(btn);
    if (!grid) return;
    const rows = grid.getRows();
    const normalRows = rows.filter(r => r.getData() && !r.getData().isSummaryRow);
    if (normalRows.length > 0) {
        grid.deselectRow();
        const lastRow = normalRows[normalRows.length - 1];
        lastRow.select();
        lastRow.scrollTo();
    }
}

/**
 * 파워빌더 DataWindow 서브버튼(fw_u_dw2subbtn) 동적 마스크 제어 함수
 * @param {HTMLElement|string} targetEl .grid-nav-group 또는 그 컨테이너
 * @param {string} [mask] 10-bit PowerBuilder mask
 */
function applyGridNavMask(targetEl, mask) {
    const groups = (typeof targetEl === 'string')
        ? document.querySelectorAll(targetEl)
        : (targetEl && targetEl.classList && targetEl.classList.contains('grid-nav-group'))
            ? [targetEl]
            : (targetEl ? targetEl.querySelectorAll('.grid-nav-group') : document.querySelectorAll('.grid-nav-group'));

    const actions = ['save', 'load', 'excel', 'add', 'copy', 'delete', 'first', 'prev', 'next', 'last'];
    groups.forEach(group => {
        const allowed = group.dataset.buttons || '';
        const active = mask == null ? allowed : String(mask).trim();
        const valid = /^[01]{10}$/.test(allowed) && /^[01]{10}$/.test(active);
        actions.forEach((name, index) => {
            const button = group.querySelector('.nav-' + name);
            if (button) button.style.display = valid && allowed[index] === '1' && active[index] === '1' ? '' : 'none';
        });
    });
}

// DOM 로드 시 자동 초기화
if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', () => applyGridNavMask(document));
} else {
    applyGridNavMask(document);
}

// 전역 바인딩
window.onGridNavExcel = onGridNavExcel;
window.onGridNavAdd = onGridNavAdd;
window.onGridNavCopy = onGridNavCopy;
window.onGridNavDelete = onGridNavDelete;
window.onGridNavFirst = onGridNavFirst;
window.onGridNavPrev = onGridNavPrev;
window.onGridNavNext = onGridNavNext;
window.onGridNavLast = onGridNavLast;
window.applyGridNavMask = applyGridNavMask;
