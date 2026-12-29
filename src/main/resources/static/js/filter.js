/**
 * Common Filter Bar Manager & Event Delegation (filter.js)
 * Handles all 24 PowerBuilder dc_* condition filter controls and event bindings
 */
// pb_recource의 eb_direct_retrieve 선언 및 상속값 (기본값 FALSE)
const PB_DIRECT_RETRIEVE = new Set([
    'w_admin_table', 'w_api_params', 'w_batch', 'w_batch_run', 'w_batch_run_approval', 'w_comp_check_inp',
    'w_comp_check_list', 'w_cron_q', 'w_cron_recvfile_look', 'w_dblink', 'w_dimension_mst', 'w_fencode',
    'w_fostkcode', 'w_fw_user_mst', 'w_history_prt', 'w_ibs10k', 'w_ibs10k_approval', 'w_ibs20b_comp',
    'w_ibs20c', 'w_ibs20d', 'w_ibs20d_approval', 'w_ibs20e', 'w_ibs20g', 'w_ibs21a',
    'w_ibs21b_approval', 'w_ibs21c_approval', 'w_ibs21d', 'w_ibs21d_approval', 'w_ibs21e', 'w_ibs21f_approval',
    'w_ibs21f_approval2', 'w_ibs21g', 'w_ibs21h', 'w_ibs21j', 'w_ibs21k', 'w_ibs21m',
    'w_ibs22c', 'w_ibs22d', 'w_ibs22e', 'w_ibs22f', 'w_ibs22g', 'w_ibs22g_approval',
    'w_ibs22i', 'w_ibs22i_approval', 'w_ibs23a', 'w_ibs23b', 'w_ibs23c', 'w_ibs23d',
    'w_ibs23e', 'w_ibs23f', 'w_ibs23f_approval', 'w_import_sjt1jg', 'w_ja010a', 'w_ja010b',
    'w_ja010h', 'w_ja010h1', 'w_ja010j', 'w_ja010m1', 'w_ja010m3', 'w_ja010n',
    'w_ja010p', 'w_ja010p1', 'w_ja010q', 'w_ja015a', 'w_ja015d', 'w_ja020a',
    'w_ja020k1', 'w_ja020q', 'w_ja021c', 'w_ja021f', 'w_ja021g', 'w_ja021h',
    'w_ja030b', 'w_ja030b1', 'w_ja030e', 'w_ja030g', 'w_ja030j', 'w_ja030k',
    'w_ja030m', 'w_ja031b', 'w_ja031e', 'w_ja032a', 'w_ja032b_dd', 'w_ja032b_fund',
    'w_ja032b_opt', 'w_ja032b_ya', 'w_ja032c', 'w_ja032d', 'w_ja032e_call', 'w_ja032e_put',
    'w_ja032f', 'w_ja032f_krx', 'w_ja032g', 'w_ja032h', 'w_ja032j', 'w_ja032k',
    'w_ja032m', 'w_ja032n', 'w_ja032o', 'w_ja032p', 'w_ja033a', 'w_ja033b',
    'w_ja033c', 'w_ja033e', 'w_ja035', 'w_ja035a', 'w_ja035g', 'w_ja035j',
    'w_ja035r', 'w_ja036', 'w_ja036a', 'w_ja036b', 'w_ja036c', 'w_ja036e',
    'w_ja036f', 'w_ja036h', 'w_ja036i', 'w_ja036j2', 'w_ja040a', 'w_ja040c',
    'w_ja040d', 'w_ja050', 'w_ja050a', 'w_ja050d', 'w_ja050e', 'w_ja050f',
    'w_ja051a', 'w_ja051b', 'w_ja051c', 'w_ja051d', 'w_ja051e', 'w_ja060a',
    'w_ja060b', 'w_ja060d', 'w_ja990a', 'w_ja990b', 'w_ja990c', 'w_ja990d',
    'w_ja990e', 'w_ja990f', 'w_ja990g', 'w_ja990j', 'w_ja990k', 'w_ja990m',
    'w_ja990z', 'w_ja991a', 'w_ja999a', 'w_ksdcode', 'w_mon2task', 'w_pgm_mst_all',
    'w_plan4calendar', 'w_plan4u', 'w_planuser', 'w_proposal', 'w_run', 'w_scm1pg',
    'w_shm1pg', 'w_sjt0sc', 'w_sjt1tg', 'w_skkr040', 'w_skkr056_mc', 'w_skkr057',
    'w_sonik_flow', 'w_sqlrun', 'w_syx1hy', 'w_syx2mm', 'w_szt0ck', 'w_szx0se',
    'w_szx0wa', 'w_szx0ym', 'w_szze170', 'w_ujnr200', 'w_uzm0hy', 'w_uznr041',
    'w_wdcs01m_manage', 'w_wdddwctl_manage', 'w_wfrm04m_manage', 'w_whlp00m_help_list', 'w_wlog01m_log_table', 'w_wmsg01m_manage'
]);

class FilterManager {
    constructor() {
        this.pendingSearch = new WeakMap();
        this.initEventListeners();
    }

    // PB p_retrieve.POST EVENT clicked(). 기간 선택 시 두 change를 한 번으로 묶는다.
    postDirectRetrieve(target) {
        if (!target.matches('input:not([type="hidden"]), select, textarea') ||
            target.disabled || target.closest('.tabulator, .filter-actions')) return;
        const pane = target.closest('.tab-pane.active');
        if (!pane) return;
        const pgm = pane.dataset.pgmId || target.closest('[data-pgm-id]')?.dataset?.pgmId || '';
        if (pane.initialRetrieveOnly || !PB_DIRECT_RETRIEVE.has(pgm.trim().toLowerCase())) return;
        if (this.pendingSearch.has(pane)) return;

        const timer = setTimeout(() => {
            this.pendingSearch.delete(pane);
            if (!pane.isConnected || !pane.classList.contains('active')) return;
            const button = pane.querySelector('.toolbar-buttons .btn-search');
            if (!button || button.disabled || button.classList.contains('disabled') ||
                button.closest('.btn-auth-hidden, .d-none, [hidden]') || !button.getClientRects().length) return;
            button.click();
        }, 0);
        this.pendingSearch.set(pane, timer);
    }

    initEventListeners() {
        // 화면별 처리에서 이미 조회 버튼을 클릭했다면 예약된 중복 조회를 취소한다.
        document.addEventListener('click', (e) => {
            const pane = e.target.closest?.('.toolbar-buttons .btn-search')?.closest('.tab-pane');
            if (!pane || !this.pendingSearch.has(pane)) return;
            clearTimeout(this.pendingSearch.get(pane));
            this.pendingSearch.delete(pane);
        }, true);

        document.addEventListener('change', (e) => {
            if (e.target.closest?.('.filter-bar')) this.postDirectRetrieve(e.target);
        }, true);

        // Global Unobtrusive 'change' Event Delegation for Filter Bar Controls
        document.addEventListener('change', (e) => {
            if (!e.target) return;
            const target = e.target;
            const filterBar = target.closest('.filter-bar');
            if (!filterBar) return;

            const name = target.name || target.id;
            const val = target.value;

            // 1. Check custom data-onchange attribute
            const customHandler = target.getAttribute('data-onchange');
            if (customHandler && typeof window[customHandler] === 'function') {
                window[customHandler](val, e, target);
                return;
            }

            // 2. Corp Group Select Change (운용사 선택 변경)
            if (name === 'corpGr' || target.id === 'filterCorpGr' || target.id === 'corpGrSelect') {
                if (typeof window.onCorpGrChange === 'function') {
                    window.onCorpGrChange(val, e);
                } else if (typeof window.onJa010bCorpGrChange === 'function') {
                    window.onJa010bCorpGrChange(val, e);
                }
            }

            // 3. Date / Month / Year Filter Change
            if (name === 'ymd' || name === 'fYmd' || name === 'tYmd' || name === 'ym' || name === 'fMm' || name === 'tMm' || name === 'yyyy') {
                if (typeof window.onFilterDateChange === 'function') {
                    window.onFilterDateChange(name, val, e);
                }
            }

            // 4. DDDW / Select Filter Change
            if (name.startsWith('dddw') || name === 'fundKind' || name === 'planKind' || name === 'taskKind') {
                if (typeof window.onFilterSelectChange === 'function') {
                    window.onFilterSelectChange(name, val, e);
                }
            }

            // 5. Generic page-level filter change callback
            if (typeof window.onFilterChange === 'function') {
                window.onFilterChange(name, val, e);
            }
        });

        // Global Unobtrusive 'keyup/Enter' Event Delegation for Text Filter Inputs
        document.addEventListener('keyup', (e) => {
            if (!e.target || e.key !== 'Enter') return;
            const target = e.target;
            const filterBar = target.closest('.filter-bar');
            if (!filterBar) return;

            const name = target.name || target.id;
            const val = target.value;

            if (typeof window.onFilterEnter === 'function') {
                window.onFilterEnter(name, val, e);
            } else if (typeof window.onSearch === 'function') {
                window.onSearch();
            } else if (typeof window.loadJa010bMaster === 'function') {
                window.loadJa010bMaster();
            }
        });
    }

    /**
     * Get all filter values from a given filter bar container element or active view
     */
    getValues(container) {
        const root = container || document.querySelector('.tab-pane.active .filter-bar') || document.querySelector('.filter-bar');
        if (!root) return {};

        const data = {};
        root.querySelectorAll('input, select, textarea').forEach(el => {
            const key = el.name || el.id;
            if (key) {
                data[key] = el.value;
            }
        });
        return data;
    }

    /**
     * Set filter values in a container
     */
    setValues(container, data) {
        const root = container || document.querySelector('.tab-pane.active .filter-bar') || document.querySelector('.filter-bar');
        if (!root || !data) return;

        Object.keys(data).forEach(key => {
            const el = root.querySelector(`[name="${key}"], #${key}`);
            if (el) {
                el.value = data[key];
            }
        });
        if (window.AamsPastDateLock && typeof window.AamsPastDateLock.applyToPane === 'function') {
            window.AamsPastDateLock.applyToPane(root, { notify: false });
        }
    }

    /**
     * Dynamically change a filter input's label text
     * @param {string} inputId - ID of the filter input/select (e.g. 'filterYmd', 'filterDddw')
     * @param {string} newText - New label text (e.g. 'LOAD기일', '거래구분')
     * @param {HTMLElement|string} [scope] - Optional container or selector to isolate (e.g. current tab pane)
     */
    setLabel(inputId, newText, scope) {
        const root = (typeof scope === 'string' ? document.querySelector(scope) : scope) || 
                     document.querySelector('.tab-pane.active') || document;
        const label = root.querySelector(`label[for="${inputId}"]`);
        if (label) {
            label.textContent = newText;
        }
    }
}

// Global Singleton Instance
window.filterManager = new FilterManager();

/**
 * Global helper function to dynamically set filter label text
 */
window.setFilterLabel = function(inputId, newText, scope) {
    if (window.filterManager) {
        window.filterManager.setLabel(inputId, newText, scope);
    }
};
