const fs = require('node:fs');
const vm = require('node:vm');
const assert = require('node:assert/strict');

const commonSrc = fs.readFileSync('src/main/resources/static/js/common.js', 'utf8');
const startIdx = commonSrc.indexOf('const AamsFundSync = (function() {');
const endMarker = 'window.AamsFundSync = AamsFundSync;';
const endIdx = commonSrc.indexOf(endMarker);
assert.ok(startIdx >= 0 && endIdx > startIdx, 'AamsFundSync block must exist in common.js');

const fundSyncSrc = commonSrc.slice(startIdx, endIdx + endMarker.length);

function makeEl({ id = '', className = '', parent = null, attrs = {} } = {}) {
    const children = [];
    const el = {
        nodeType: 1,
        id,
        className,
        dataset: { pgmId: attrs.pgmId || 'W_JA010B' },
        parent,
        attrs,
        children,
        classList: {
            contains(c) { return className.split(/\s+/).includes(c); }
        },
        addEventListener() {},
        contains(target) {
            let cur = target;
            while (cur) {
                if (cur === el) return true;
                cur = cur.parent;
            }
            return false;
        },
        matches(selector) {
            const parts = selector.split(',').map(s => s.trim());
            for (const p of parts) {
                if (p.startsWith('.') && className.split(/\s+/).includes(p.slice(1))) return true;
                if (p === '[role="dialog"]' && attrs.role === 'dialog') return true;
                if (p === '[id*="Modal"]' && id.includes('Modal')) return true;
                if (p === '[id*="modal"]' && id.includes('modal')) return true;
                if (p === '[id*="Popup"]' && id.includes('Popup')) return true;
                if (p === '[id*="popup"]' && id.includes('popup')) return true;
            }
            return false;
        },
        closest(selector) {
            let cur = el;
            while (cur) {
                if (cur.matches(selector)) return cur;
                cur = cur.parent;
            }
            return null;
        }
    };
    if (parent) parent.children.push(el);
    return el;
}

class CustomEventMock {
    constructor(type, init) {
        this.type = type;
        this.detail = init ? init.detail : undefined;
    }
}

function createMockTable(el, columns, dataRows) {
    const listeners = {};
    let selectedRows = [];
    const selectHistory = [];
    const rows = dataRows.map((d) => {
        const row = {
            getData() { return d; },
            isSelected() { return selectedRows.includes(row); },
            select() {
                selectedRows = [row];
                selectHistory.push(d);
                (listeners.rowSelected || []).forEach(fn => fn(row));
            },
            deselect() { selectedRows = selectedRows.filter(r => r !== row); },
            scrollTo() {}
        };
        return row;
    });
    return {
        element: el,
        selectHistory,
        getColumnDefinitions() { return columns; },
        getRows() { return rows; },
        getSelectedRows() { return selectedRows; },
        deselectRow() { selectedRows = []; },
        on(ev, fn) { (listeners[ev] ||= []).push(fn); },
        emit(ev, ...args) { (listeners[ev] || []).forEach(fn => fn(...args)); },
        _aamsRowSelectionHelper: {
            selectRow(row) {
                selectedRows = [row];
                selectHistory.push(row.getData());
            },
            focusRow() {},
            hasReportViewer() { return false; }
        }
    };
}

function createRuntime({ blockStorage = false, initialLocalStorageFundCd = null } = {}) {
    const sessionMap = new Map();
    const localMap = new Map();
    if (initialLocalStorageFundCd !== null) {
        localMap.set('fundCd', initialLocalStorageFundCd);
    }

    const throwSecurity = () => {
        const err = new Error('Storage access denied by security policy');
        err.name = 'SecurityError';
        throw err;
    };

    const sessionStorageMock = blockStorage
        ? { getItem: throwSecurity, setItem: throwSecurity, removeItem: throwSecurity, clear: throwSecurity }
        : {
            getItem(k) { return sessionMap.has(k) ? sessionMap.get(k) : null; },
            setItem(k, v) { sessionMap.set(k, String(v)); },
            removeItem(k) { sessionMap.delete(k); },
            clear() { sessionMap.clear(); }
        };

    const localStorageMock = blockStorage
        ? { getItem: throwSecurity, setItem: throwSecurity, removeItem: throwSecurity, clear: throwSecurity }
        : {
            getItem(k) { return localMap.has(k) ? localMap.get(k) : null; },
            setItem(k, v) { localMap.set(k, String(v)); },
            removeItem(k) { localMap.delete(k); },
            clear() { localMap.clear(); }
        };

    const dispatchedEvents = [];
    const bodyEl = makeEl({ id: 'body' });

    const sandbox = {
        sessionStorage: sessionStorageMock,
        localStorage: localStorageMock,
        CustomEvent: CustomEventMock,
        document: { body: bodyEl, querySelector() { return null; } },
        window: {
            innerWidth: 1440,
            matchMedia() { return { matches: false }; },
            addEventListener() {},
            dispatchEvent(ev) { dispatchedEvents.push(ev); },
            isAamsSummaryRow(rowOrData) {
                const d = typeof rowOrData.getData === 'function' ? rowOrData.getData() : rowOrData;
                return !!(d && d.isSummaryRow);
            }
        },
        console, Date, Set, Array, String, Math
    };
    sandbox.window.window = sandbox.window;

    vm.runInNewContext(fundSyncSrc, sandbox);
    return {
        AamsFundSync: sandbox.window.AamsFundSync,
        sessionStorageMock,
        localStorageMock,
        dispatchedEvents,
        bodyEl
    };
}

const fundCols = [{ title: '펀드번호', field: 'fundCd' }, { title: '항목', field: 'seq' }];

// =========================================================================
// Suite 1: Standard sessionStorage mode + legacy localStorage cleanup
// =========================================================================
{
    const { AamsFundSync, sessionStorageMock, localStorageMock, dispatchedEvents, bodyEl } = createRuntime({
        blockStorage: false,
        initialLocalStorageFundCd: 'OLD_LEGACY'
    });

    assert.equal(localStorageMock.getItem('fundCd'), null, 'Legacy localStorage.fundCd must be cleaned up');
    assert.equal(sessionStorageMock.getItem('fundCd'), '', 'sessionStorage.fundCd key must be initialized');

    const paneA = makeEl({ id: 'tab-pane-A', className: 'tab-pane active', parent: bodyEl });
    const topA = makeEl({ className: 'pane-top master-section', parent: paneA });
    const masterElA = makeEl({ id: 'gridMasterA', className: 'tabulator-aams-grid', parent: topA });

    const bottomA = makeEl({ className: 'pane-bottom detail-section', parent: paneA });
    const nestedLeftA = makeEl({ className: 'pane-left master-section', parent: bottomA });
    const detailElA = makeEl({ id: 'gridDetailA', className: 'tabulator-aams-grid', parent: nestedLeftA });

    const modalA = makeEl({ className: 'modal', parent: paneA });
    const modalGridElA = makeEl({ id: 'gridModalA', parent: modalA });

    const tableMasterA = createMockTable(masterElA, fundCols, [
        { fundCd: 'F001', seq: 1 },
        { fundCd: 'F002', seq: 2 },
        { fundCd: 'F002', seq: 3 },
        { fundCd: 'F003', seq: 4 }
    ]);
    const tableDetailA = createMockTable(detailElA, fundCols, [{ fundCd: 'F999', seq: 1 }]);
    const tableModalA = createMockTable(modalGridElA, fundCols, [{ fundCd: 'F888', seq: 1 }]);

    AamsFundSync.registerTable(tableMasterA);
    AamsFundSync.registerTable(tableDetailA);
    AamsFundSync.registerTable(tableModalA);

    assert.equal(AamsFundSync.isFundSyncMasterGrid(tableMasterA), true);
    assert.equal(AamsFundSync.isFundSyncMasterGrid(tableDetailA), false);
    assert.equal(AamsFundSync.isFundSyncMasterGrid(tableModalA), false);

    const paneB = makeEl({ id: 'tab-pane-B', className: 'tab-pane', parent: bodyEl });
    const viewB = makeEl({ className: 'view-container layout-single', parent: paneB });
    const gridElB = makeEl({ id: 'detail-grid', parent: viewB });
    const tableMasterB = createMockTable(gridElB, fundCols, [
        { isSummaryRow: true, fundCd: 'TOTAL', seq: 0 },
        { fundCd: 'F001', seq: 10 },
        { fundCd: 'F003', seq: 20 },
        { fundCd: 'F003', seq: 21 }
    ]);
    AamsFundSync.registerTable(tableMasterB);
    assert.equal(AamsFundSync.isFundSyncMasterGrid(tableMasterB), true);

    const paneC = makeEl({ id: 'tab-pane-C', className: 'tab-pane', parent: bodyEl });
    const viewC = makeEl({ className: 'view-container layout-single', parent: paneC });
    const gridElC = makeEl({ id: 'master-grid-c', parent: viewC });
    const tableMasterC = createMockTable(gridElC, fundCols, [
        { fundCd: 'F010', seq: 1 },
        { fundCd: 'F020', seq: 2 }
    ]);
    AamsFundSync.registerTable(tableMasterC);

    // Empty storage -> first non-summary row
    let resolvedB = AamsFundSync.resolveAutoSelectRow(tableMasterB);
    assert.equal(resolvedB.row.getData().fundCd, 'F001');

    // User selects F002 -> sessionStorage updated; detail/modal ignored
    AamsFundSync.markUserInteraction(tableMasterA);
    tableMasterA.getRows()[1].select();
    assert.equal(sessionStorageMock.getItem('fundCd'), 'F002');
    assert.equal(dispatchedEvents.length, 1);

    AamsFundSync.markUserInteraction(tableDetailA);
    tableDetailA.getRows()[0].select();
    AamsFundSync.markUserInteraction(tableModalA);
    tableModalA.getRows()[0].select();
    assert.equal(sessionStorageMock.getItem('fundCd'), 'F002');

    // First matching row picked on enter
    let resolvedA = AamsFundSync.resolveAutoSelectRow(tableMasterA);
    assert.equal(resolvedA.matched, true);
    assert.equal(resolvedA.row.getData().seq, 2);

    // User selects F003 -> switching to open Tab B syncs to first F003 (seq 20)
    AamsFundSync.markUserInteraction(tableMasterA);
    tableMasterA.getRows()[3].select();
    assert.equal(sessionStorageMock.getItem('fundCd'), 'F003');

    assert.equal(AamsFundSync.syncPane(paneB), true);
    assert.equal(tableMasterB.getSelectedRows()[0].getData().seq, 20);
    assert.equal(AamsFundSync.syncPane(paneB), false, 'No re-sync when fundCd unchanged');

    // Tab C without F003 falls back to first row and preserves sessionStorage.fundCd
    assert.equal(AamsFundSync.syncPane(paneC), true);
    assert.equal(tableMasterC.getSelectedRows()[0].getData().fundCd, 'F010');
    assert.equal(sessionStorageMock.getItem('fundCd'), 'F003');

    // Post-load auto rows[0].select() must not overwrite sessionStorage.fundCd
    tableMasterC.emit('dataLoaded');
    tableMasterC._aamsLastUserInputAt = 0;
    tableMasterC.getRows()[0].select();
    assert.equal(sessionStorageMock.getItem('fundCd'), 'F003');
}

// =========================================================================
// Suite 2: Storage completely blocked (SecurityError) -> In-Memory Fallback
// =========================================================================
{
    const { AamsFundSync, bodyEl } = createRuntime({ blockStorage: true });

    assert.equal(AamsFundSync.getFundCd(), '', 'Blocked storage must gracefully return empty string initially');

    const pane1 = makeEl({ id: 'tab-pane-1', className: 'tab-pane active', parent: bodyEl });
    const view1 = makeEl({ className: 'view-container layout-single', parent: pane1 });
    const el1 = makeEl({ id: 'master-grid-1', parent: view1 });
    const table1 = createMockTable(el1, fundCols, [
        { fundCd: 'M001', seq: 1 },
        { fundCd: 'M002', seq: 2 }
    ]);
    AamsFundSync.registerTable(table1);

    const pane2 = makeEl({ id: 'tab-pane-2', className: 'tab-pane', parent: bodyEl });
    const view2 = makeEl({ className: 'view-container layout-single', parent: pane2 });
    const el2 = makeEl({ id: 'master-grid-2', parent: view2 });
    const table2 = createMockTable(el2, fundCols, [
        { fundCd: 'M001', seq: 10 },
        { fundCd: 'M002', seq: 20 },
        { fundCd: 'M002', seq: 21 }
    ]);
    AamsFundSync.registerTable(table2);

    // User selects M002 in Tab 1 -> stored in memory without throwing
    AamsFundSync.markUserInteraction(table1);
    table1.getRows()[1].select();
    assert.equal(AamsFundSync.getFundCd(), 'M002', 'In-memory fallback must retain selected fundCd');

    // Switch to Tab 2 -> selects first M002 row (seq 20) via memory fallback
    assert.equal(AamsFundSync.syncPane(pane2), true, 'Tab 2 must sync using in-memory fallback');
    assert.equal(table2.getSelectedRows()[0].getData().fundCd, 'M002');
    assert.equal(table2.getSelectedRows()[0].getData().seq, 20);
}

{
    const { AamsFundSync: sync, bodyEl } = createRuntime();
    function list(pgmId, data) {
        const pane = makeEl({ className: 'tab-pane', parent: bodyEl, attrs: { pgmId } });
        const table = createMockTable(makeEl({ id: 'master-grid', parent: pane }), [], data);
        sync.registerTable(table);
        return { pane, table };
    }
    const source = list('w_ja010b', [{ fund_cd: ' 0012 ' }]);
    sync.handleRowSelected(source.table, source.table.getRows()[0], true);
    assert.equal(sync.getFundCd(), '0012');
    const other = list('w_run', [{ fundCd: 'OTHER' }]);
    sync.handleRowSelected(other.table, other.table.getRows()[0], true);
    assert.equal(sync.syncPane(other.pane), false);
    assert.equal(sync.getFundCd(), '0012');
    const dest = list('W_JA032E_CALL', [
        { FUND_CD: '0001' }, { FUND_CD: '0012' }, { FUND_CD: '0012' }
    ]);
    const rows = dest.table.getRows();
    assert.equal(sync.initialRow(dest.table), rows[1]);
    rows[0].select();
    assert.equal(sync.getFundCd(), '0012');
    assert.equal(sync.syncPane(dest.pane, {force: true}), true);
    assert.equal(dest.table.getSelectedRows()[0], rows[1]);
    rows[0].select();
    assert.equal(sync.syncPane(dest.pane, {force: true}), true);
    sync.setFundCd('NOT_FOUND');
    assert.equal(sync.syncPane(dest.pane, {force: true}), false);
    assert.equal(dest.table.getSelectedRows()[0], rows[1]);
    assert.equal(sync.getFundCd(), 'NOT_FOUND');
    const noCode = list('w_ja010j', [{corpGr: 'A'}]);
    assert.equal(sync.syncPane(noCode.pane, {force: true}), false);
}

console.log('ALL AamsFundSync TESTS PASSED (sessionStorage + memory fallback)');
