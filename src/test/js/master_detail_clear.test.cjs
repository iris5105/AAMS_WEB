const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const test = require('node:test');

function screen(id, functions) {
    const html = fs.readFileSync(path.resolve(__dirname,
        '../../main/resources/templates/views/dailyadvisory/w_' + id + '.html'), 'utf8');
    const pending = [];
    const grid = () => ({
        rows: ['old'],
        clearData() { this.rows = []; },
        setData(rows) { this.rows = rows; return Promise.resolve(); },
        redraw() {}
    });
    const context = vm.createContext({
        gridComment: grid(), gridDetail: grid(), gridIo: grid(),
        lastLoadedProposalKey: null, lastLoadedMasterKey: null,
        cudManagerComment: null, cudManagerDetail: null, cudManagerIo: null,
        pane: {querySelector: () => null}, setTimeout,
        console: {error: (...args) => assert.fail(args.join(' '))},
        fetch: () => new Promise(resolve => pending.push(resolve))
    });
    for (const name of functions) {
        const start = html.indexOf('function ' + name + '(');
        assert.ok(start >= 0, name);
        const indent = html.slice(html.lastIndexOf('\n', start) + 1, start);
        const end = html.indexOf('\n' + indent + '}', start);
        assert.ok(end > start);
        vm.runInContext(html.slice(start, end) + '\n}', context);
    }
    context.finish = async count => {
        assert.equal(pending.length, count);
        for (const resolve of pending) resolve({ok:true, json: async () => ['stale']});
        await new Promise(resolve => setImmediate(resolve));
    };
    return context;
}

test('proposal insert with same date and proposer clears existing comments', async () => {
    const s = screen('proposal', ['fetchProposalComments', 'clearComments', 'updateDetailPanel']);
    const data = {corpGr:'2402', ymd:'20261218', proposer:'user'};
    s.updateDetailPanel(data);
    s.updateDetailPanel({...data, isNew:true});
    assert.equal(s.gridComment.rows.length, 0);
    await s.finish(1);
    assert.equal(s.gridComment.rows.length, 0);
    assert.equal(s.lastLoadedProposalKey, null);
});

test('null company clears details and invalidates the pending response', async () => {
    const s = screen('ja010a', ['fetchJa010aDetail']);
    s.fetchJa010aDetail('2402');
    s.fetchJa010aDetail(null);
    await s.finish(1);
    assert.equal(s.gridDetail.rows.length, 0);
});

test('new fund clears both child grids even with a generated fund code', async () => {
    const s = screen('ja010b', ['fetchJa010bSubGrids']);
    s.fetchJa010bSubGrids('A', {corpGr:'2402'});
    s.fetchJa010bSubGrids('B', {corpGr:'2402', isNew:true});
    await s.finish(2);
    assert.equal(s.gridDetail.rows.length, 0);
    assert.equal(s.gridIo.rows.length, 0);
});
