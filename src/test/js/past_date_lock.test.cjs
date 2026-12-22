'use strict';

const assert = require('assert');
const PastDateLock = require('../../main/resources/static/js/past_date_lock.js');

function createClassList(initial) {
    const set = new Set(initial || []);
    return {
        add(...names) { names.forEach(n => set.add(n)); },
        remove(...names) { names.forEach(n => set.delete(n)); },
        contains(name) { return set.has(name); },
        toggle(name, force) {
            if (force === undefined) {
                if (set.has(name)) { set.delete(name); return false; }
                set.add(name); return true;
            }
            if (force) { set.add(name); return true; }
            set.delete(name); return false;
        }
    };
}

function createButton(classes, disabled = false) {
    return {
        tagName: 'BUTTON',
        disabled,
        dataset: {},
        attrs: {},
        classList: createClassList(classes),
        setAttribute(k, v) { this.attrs[k] = v; },
        removeAttribute(k) { delete this.attrs[k]; }
    };
}

function createInput({ tagName = 'INPUT', type = 'text', name = '', id = '', value = '', inFilterBar = false, disabled = false, readOnly = false }) {
    return {
        tagName,
        type,
        name,
        id,
        value,
        disabled,
        readOnly,
        dataset: {},
        classList: createClassList([]),
        getAttribute(k) {
            if (k === 'name') return this.name;
            if (k === 'data-field') return '';
            return null;
        },
        closest(sel) {
            if (inFilterBar && sel === '.filter-bar') return {};
            return null;
        }
    };
}

function createMockPane({ buttonAuth, filterInputs = [], detailControls = [], toolbarButtons = [], detailNavButtons = [] }) {
    const pane = {
        buttonAuth,
        isSearched: true,
        dataset: {},
        classList: createClassList(['tab-pane']),
        closest(sel) {
            if (sel === '.tab-pane') return pane;
            return null;
        },
        querySelector(sel) {
            if (sel === '.filter-bar') return null;
            return null;
        },
        querySelectorAll(sel) {
            if (sel === '.filter-bar input') return filterInputs;
            if (sel.includes('.toolbar-buttons')) return toolbarButtons;
            if (sel.includes('.grid-nav-group')) return detailNavButtons;
            if (sel === 'input, select, textarea, .btn-grid-addon') {
                return [...filterInputs, ...detailControls];
            }
            return [];
        },
        dispatchEvent() {}
    };
    return pane;
}

const NOW = new Date(2026, 11, 17, 15, 30, 0); // 2026-12-17

// 1. parseYmd 테스트
assert.strictEqual(PastDateLock.parseYmd('2026-12-09').iso, '2026-12-09');
assert.strictEqual(PastDateLock.parseYmd('2026.12.09').iso, '2026-12-09');
assert.strictEqual(PastDateLock.parseYmd('2026/12/9').iso, '2026-12-09');
assert.strictEqual(PastDateLock.parseYmd('20261209').iso, '2026-12-09');
assert.strictEqual(PastDateLock.parseYmd('2026-12'), null, 'YYYY-MM은 일자 필터로 취급하지 않아야 함');
assert.strictEqual(PastDateLock.parseYmd('2026-02-30'), null, '존재하지 않는 날짜는 null 반환');

// 2. 과거 일자 경계값 판별 테스트 (2026-12-17 기준 cutoff = 2026-12-17)
assert.strictEqual(PastDateLock.getCutoffIso(NOW), '2026-12-17');
assert.strictEqual(PastDateLock.isPastDate('2026-12-18', NOW), false, '미래 일자는 허용');
assert.strictEqual(PastDateLock.isPastDate('2026-12-17', NOW), false, '당일은 허용');
assert.strictEqual(PastDateLock.isPastDate('2026-12-16', NOW), true, '어제(과거 일자)는 잠금');

// 3. 조건 1 미충족 (inputAuthYn = false) -> 과거 일자여도 잠금 대상 아님
{
    const pane = createMockPane({
        buttonAuth: { commBtnAuthYn: true, inputAuthYn: false, updateAuthYn: true },
        filterInputs: [createInput({ name: 'ymd', id: 'filterYmd', value: '2020-01-01', inFilterBar: true })]
    });
    const result = PastDateLock.evaluatePane(pane, NOW);
    assert.strictEqual(result.applicable, false);
    assert.strictEqual(result.locked, false);
}

// 4. 조건 2 미충족 (ym 연월 필터만 존재) -> 잠금 대상 아님
{
    const pane = createMockPane({
        buttonAuth: { commBtnAuthYn: true, inputAuthYn: true, updateAuthYn: true },
        filterInputs: [createInput({ name: 'ym', id: 'filterYm', value: '2020-01', inFilterBar: true })]
    });
    const result = PastDateLock.evaluatePane(pane, NOW);
    assert.strictEqual(result.applicable, false);
    assert.strictEqual(result.locked, false);
}

// 5. 두 조건 모두 충족 + ymd가 과거 일자 -> 버튼/폼 잠금 -> 오늘 날짜로 복구 시 해제
{
    const ymdInput = createInput({ name: 'ymd', id: 'filterYmd', value: '2026-12-16', inFilterBar: true });
    const detailText = createInput({ name: 'rmk', id: 'detailRmk', value: '메모', inFilterBar: false });
    const detailSelect = createInput({ tagName: 'SELECT', name: 'trCd', id: 'detailTrCd', value: '01', inFilterBar: false });
    const btnInput = createButton(['t-btn', 'btn-input']);
    const btnSave = createButton(['t-btn', 'btn-save']);
    const btnDelete = createButton(['t-btn', 'btn-delete']);
    const navAdd = createButton(['btn-grid-nav', 'nav-add']);
    const navDelete = createButton(['btn-grid-nav', 'nav-delete']);

    const pane = createMockPane({
        buttonAuth: { commBtnAuthYn: true, inputAuthYn: true, updateAuthYn: true, deleteAuthYn: true },
        filterInputs: [ymdInput],
        detailControls: [detailText, detailSelect],
        toolbarButtons: [btnInput, btnSave, btnDelete],
        detailNavButtons: [navAdd, navDelete]
    });

    const lockedState = PastDateLock.applyToPane(pane, { nowDate: NOW });
    assert.strictEqual(lockedState.applicable, true);
    assert.strictEqual(lockedState.locked, true);
    assert.strictEqual(pane._aamsPastDateLocked, true);
    assert.strictEqual(pane.classList.contains('aams-past-date-locked'), true);
    assert.strictEqual(btnInput.disabled, true);
    assert.strictEqual(btnSave.disabled, true);
    assert.strictEqual(btnDelete.disabled, true);
    assert.strictEqual(navAdd.disabled, true);
    assert.strictEqual(navDelete.disabled, true);
    assert.strictEqual(detailText.readOnly, true);
    assert.strictEqual(detailSelect.disabled, true);
    assert.strictEqual(ymdInput.readOnly, false, '필터 일자 입력칸은 계속 수정 가능해야 함');
    assert.strictEqual(ymdInput.disabled, false);

    // 날짜를 오늘(2026-12-17)로 변경하면 잠금 해제 및 상태 복원
    ymdInput.value = '2026-12-17';
    const unlockedState = PastDateLock.applyToPane(pane, { nowDate: NOW });
    assert.strictEqual(unlockedState.locked, false);
    assert.strictEqual(pane._aamsPastDateLocked, false);
    assert.strictEqual(pane.classList.contains('aams-past-date-locked'), false);
    assert.strictEqual(btnInput.disabled, false);
    assert.strictEqual(btnSave.disabled, false);
    assert.strictEqual(navAdd.disabled, false);
    assert.strictEqual(detailText.readOnly, false);
    assert.strictEqual(detailSelect.disabled, false);
}

// 6. 기간 필터(fYmd, tYmd) 및 fetch 헤더 부착 테스트
{
    const fYmdInput = createInput({ name: 'fYmd', id: 'filterFYmd', value: '2026.12.16', inFilterBar: true });
    const tYmdInput = createInput({ name: 'tYmd', id: 'filterTYmd', value: '2026.12.17', inFilterBar: true });
    const pane = createMockPane({
        buttonAuth: { commBtnAuthYn: true, inputAuthYn: true },
        filterInputs: [fYmdInput, tYmdInput]
    });

    const state = PastDateLock.evaluatePane(pane, NOW);
    assert.strictEqual(state.locked, true, 'fYmd가 과거 일자이면 잠금');

    const map = new Map();
    const headers = {
        has: k => map.has(k),
        set: (k, v) => map.set(k, v)
    };
    PastDateLock.applyFetchHeaders(headers, pane);
    assert.strictEqual(map.get('X-AAMS-Filter-FYmd'), '2026-12-16');
    assert.strictEqual(map.get('X-AAMS-Filter-TYmd'), '2026-12-17');
    assert.strictEqual(map.get('X-AAMS-Filter-Dates'), 'fYmd=2026-12-16,tYmd=2026-12-17');
}

// 7. W_HISTORY 및 data-past-date-lock="false" 예외 화면은 1달 전 일자여도 편집 가능 유지
{
    const ymdInput = createInput({ name: 'ymd', id: 'filterYmd', value: '2026-11-17', inFilterBar: true });
    const pane = createMockPane({
        buttonAuth: { commBtnAuthYn: true, inputAuthYn: true, updateAuthYn: true },
        filterInputs: [ymdInput]
    });
    pane.dataset.pgmId = 'W_HISTORY';
    const state = PastDateLock.evaluatePane(pane, NOW);
    assert.strictEqual(state.exempt, true);
    assert.strictEqual(state.applicable, false);
    assert.strictEqual(state.locked, false, 'W_HISTORY는 과거 일자 잠금 예외여야 함');
}

{
    const input = createInput({ name: 'trYmd', value: '2026-12-09', inFilterBar: true });
    const pane = createMockPane({ buttonAuth: { inputAuthYn: true }, filterInputs: [input] });
    pane.querySelector = sel => sel === '.toolbar-button-group[data-edit-from]' ? pane : null;
    pane.dataset.editFrom = '2026-12-10';
    pane.dataset.workDate = '2026-12-21';
    assert.strictEqual(PastDateLock.canManageDate(pane, '20261209'), false);
    assert.strictEqual(PastDateLock.canManageDate(pane, '2026.12.10'), true);
    assert.strictEqual(PastDateLock.evaluatePane(pane, NOW).locked, true);
    input.value = '2026-12-10';
    assert.strictEqual(PastDateLock.evaluatePane(pane, NOW).locked, false);
    input.value = '2026-12-11';
    assert.strictEqual(PastDateLock.evaluatePane(pane, NOW).locked, false);
    const secondary = createInput({ name: 'baedGisanYmd', value: '2025-12-01', inFilterBar: true });
    pane.querySelectorAll = sel => sel === '.filter-bar input' ? [input, secondary] : [];
    assert.strictEqual(PastDateLock.evaluatePane(pane, NOW).locked, false);
    pane.dataset.editFrom = 'unavailable';
    assert.strictEqual(PastDateLock.evaluatePane(pane, NOW).locked, true);
    pane.dataset.editFrom = 'admin';
    assert.strictEqual(PastDateLock.canManageDate(pane, '2025-01-01'), true);
    assert.strictEqual(PastDateLock.evaluatePane(pane, NOW).locked, false);
}

{
    const from = createInput({name:'fYmd', value:'2026.12.09', inFilterBar:true});
    const to = createInput({name:'tYmd', value:'2026.12.17', inFilterBar:true});
    const pane = createMockPane({filterInputs:[from, to]});
    pane.querySelector = sel => sel === '.toolbar-button-group[data-edit-from]' ? pane : null;
    pane.dataset.editFrom = '2026-12-10';
    assert.strictEqual(PastDateLock.evaluatePane(pane, NOW).locked, true);
    from.value = '2026.12.10';
    assert.strictEqual(PastDateLock.evaluatePane(pane, NOW).locked, false);
    pane.dataset.editFrom = '2026-12-11';
    assert.strictEqual(PastDateLock.evaluatePane(pane, NOW).locked, true);
    pane.dataset.editFrom = 'admin';
    assert.strictEqual(PastDateLock.evaluatePane(pane, NOW).locked, false);
}
{
    const date = createInput({name:'ymd', value:'2026-12-09', inFilterBar:true});
    const pane = createMockPane({filterInputs:[date]});
    pane.querySelector = sel => sel === '.toolbar-button-group[data-edit-from]' ? pane : null;
    pane.dataset.editFrom = '2026-12-10';
    PastDateLock.setManageDataForSearch(pane, false);
    assert.strictEqual(pane.ibManageData, false);
    PastDateLock.setManageDataForSearch(pane, true);
    assert.strictEqual(pane.ibManageData, false);
    date.value = '2026-12-10';
    PastDateLock.applyToPane(pane);
    assert.strictEqual(PastDateLock.guardMutation(pane, true), true);
    PastDateLock.setManageDataForSearch(pane, true);
    assert.strictEqual(pane.ibManageData, true);
    assert.strictEqual(PastDateLock.guardMutation(pane, true), false);
    date.value = '2026-12-11';
    assert.strictEqual(PastDateLock.guardMutation(pane, true), true);
    pane.canManageSearch = () => false;
    PastDateLock.setManageDataForSearch(pane, true);
    assert.strictEqual(pane.ibManageData, false);
}
{
    for (const [id, expected] of [['W_ADMIN_TABLE', false], ['w_ja031j', false],
        ['W_JA990A', true], ['w_ja010b', true], ['fw_w_btn_assign', undefined]]) {
        const pane = createMockPane({detailControls:[createInput({name:'ymd',value:'2000-01-01'})]});
        pane.dataset.pgmId = id;
        PastDateLock.setManageDataForSearch(pane, true);
        assert.strictEqual(pane.ibManageData, expected, id);
        assert.strictEqual(PastDateLock.isPaneLocked(pane), expected === false, id);
    }
    const pane = createMockPane({});
    pane.dataset.pgmId = 'W_MANUAL';
    pane.ibManageData = false;
    PastDateLock.setManageDataForSearch(pane, true);
    assert.strictEqual(pane.ibManageData, false);
}
{
    const day = createInput({name:'ymd', value:'2026-12-18', inFilterBar:true});
    const secondary = createInput({name:'krakYmd', value:'2020-01-01', inFilterBar:true});
    const pane = createMockPane({buttonAuth:{inputAuthYn:true}, filterInputs:[day,secondary]});
    pane.dataset.pgmId = 'W_JA021E';
    pane.dataset.workDate = '20261218';
    PastDateLock.setManageDataForSearch(pane, true);
    assert.strictEqual(pane.ibManageData, true);
    assert.deepStrictEqual(PastDateLock.collectFilterDates(pane).allIsoDates, ['2026-12-18']);
    for (const [value, expected] of [['20261217',false], ['',false], ['20261219',true]]) {
        day.value = value;
        PastDateLock.setManageDataForSearch(pane, true);
        assert.strictEqual(pane.ibManageData, expected);
    }
    pane.dataset.pgmId = 'W_JA032A';
    assert.strictEqual(PastDateLock.canManageDate(pane, '20261219'), false);
    assert.strictEqual(PastDateLock.canManageDate(pane, '20261218'), true);
}
for (const pgmId of ['W_WEEKLY', 'W_SHM0HJ']) {
    const day = createInput({name:'ymd', value:'20261210', inFilterBar:true});
    const detail = createInput({tagName:'TEXTAREA'});
    const save = createButton(['btn-save']);
    const pane = createMockPane({buttonAuth:{inputAuthYn:true}, filterInputs:[day],
        detailControls:[detail], toolbarButtons:[save]});
    Object.assign(pane.dataset, {pgmId, editFrom:'2026-12-11', workDate:'20261222'});
    pane.querySelector = sel => sel === '.toolbar-button-group[data-edit-from]' ? pane : null;
    for (const [date, editable] of [['20261210',false], ['20261211',true], ['20261210',false], ['20261214',true]]) {
        day.value = date;
        PastDateLock.setManageDataForSearch(pane, false);
        assert.strictEqual(PastDateLock.guardMutation(pane, true), true);
        PastDateLock.setManageDataForSearch(pane, true);
        assert.strictEqual(pane.ibManageData, editable);
        assert.strictEqual(save.disabled, !editable);
        assert.strictEqual(detail.readOnly, !editable);
        assert.strictEqual(PastDateLock.guardMutation(pane, true), !editable);
    }
}
console.log('ALL past_date_lock.test.cjs assertions passed!');
