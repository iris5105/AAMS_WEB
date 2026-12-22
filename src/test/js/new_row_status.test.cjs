const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');

const read = file => fs.readFileSync('src/main/resources/static/js/' + file, 'utf8');
const common = read('common.js');
const buttons = read('button.js');
const rows = [];
const listeners = {};
const grid = {
    on(name, fn) { (listeners[name] ||= []).push(fn); },
    getRows: () => rows,
    getData: () => rows.map(row => ({...row.getData()})),
    addRow(data) {
        const row = {
            getData: () => data,
            delete() { rows.splice(rows.indexOf(row), 1); },
            update(patch) {
                Object.assign(data, patch);
                listeners.rowUpdated.forEach(fn => fn(row));
            },
            edit(value) {
                data.name = value;
                listeners.cellEdited.forEach(fn => fn({getRow: () => row}));
            }
        };
        rows.push(row);
        listeners.rowAdded.forEach(fn => fn(row));
        return row;
    }
};
const context = {window: {}, collectTabulatorsInPane: () => [grid]};
vm.runInNewContext(common.slice(common.indexOf('window.AamsNewRow ='),
    common.indexOf('window.sanitizeGridRowData =')), context);
vm.runInNewContext(buttons.slice(buttons.indexOf('function hasUnsavedChangesInPane'),
    buttons.indexOf('function clearAllTabulatorsInPane')), context);
const {AamsNewRow, AamsCudManager} = context.window;
const dirty = () => context.hasUnsavedChangesInPane({});
AamsNewRow.bind(grid);

// 템플릿이 관리하는 행과 getData() 복사본도 동일한 변경 이력을 사용한다.
const plain = grid.addRow({isNew: true, name: 'default', no: 2});
plain.update({no: 1, rowStatus: 'C'});
assert.equal(dirty(), false);
plain.edit('changed');
plain.edit('default');
assert.equal(dirty(), true);
assert.equal(grid.getData().filter(AamsNewRow.isModified).length, 1);
plain.delete();

const manager = AamsCudManager.create(grid);
const untouched = manager.addRow({name: 'initial'});
const detail = manager.addRow({name: '', tel: null});
detail.update({name: 'company'});
manager.finishInsertStart(detail, ['name', 'tel']);
detail.update({tel: ''});
assert.equal(dirty(), false);
assert.equal(manager.getChanges().count, 0);
detail.update({tel: '123'});
detail.update({tel: null});
assert.equal(dirty(), true);
assert.equal(manager.getChangedRows().length, 1);
assert.equal(manager.getChangedRows()[0].rowStatus, 'C');
manager.deleteRow(detail);
assert.equal(dirty(), false);
const copy = manager.addRow(AamsNewRow.markCopied({name: 'initial'}));
assert.equal(dirty(), true);
manager.deleteRow(copy);
manager.deleteRow(untouched);
assert.equal(dirty(), false);
const existing = grid.addRow(manager.formatData([{name: 'saved'}])[0]);
existing.edit('updated');
assert.equal(manager.getChangedRows()[0].rowStatus, 'U');
manager.deleteRow(existing);
assert.equal(manager.getChangedRows()[0].rowStatus, 'D');
manager.reset();
assert.equal(dirty(), false);
console.log('PASS: New, NewModified, restore, mixed rows, copy, update, delete, reset');
