/**
 * AAMS Pure JavaScript Highlight Calendar Component
 * Dynamically constructs input wrapper, calendar icon button, and PowerBuilder-style calendar popover DOM entirely via JS.
 */
window.AamsCalendar = (function() {
    const instances = (window.AamsCalendar && window.AamsCalendar.instances) ? window.AamsCalendar.instances : {};
    const holidayCache = {};
    const holidayPromises = {};
    let calPaneSeq = 0;
    let outsideClickBound = false;

    // PB dw_c::ue_getdate returns 0 or 1 in these windows. The inherited -1 uses a plain Today button.
    const getDateWindows = new Set([
        'w_ja010d', 'w_ja010e', 'w_ja010f', 'w_ja020b', 'w_ja020c',
        'w_ja020d', 'w_ja021a', 'w_ja021e', 'w_ja021j', 'w_ja030a',
        'w_ja030c', 'w_ja030c_un', 'w_ja030d', 'w_ja030d_un', 'w_ja030f',
        'w_ja030h', 'w_ja031a', 'w_ja031c', 'w_ja031d', 'w_ja031m',
        'w_ja035b', 'w_ja035b1', 'w_ja035b2', 'w_ja035b3', 'w_ja035c',
        'w_ja035d', 'w_ja035e', 'w_ja035f', 'w_ja035g', 'w_ja035h',
        'w_ja035j', 'w_ja035k', 'w_ja035m', 'w_ja035n', 'w_ja035q',
        'w_ja036b', 'w_ja036c', 'w_ja036d', 'w_ja040c', 'w_ja040d',
        'w_ja050b', 'w_skkr040', 'w_skkr056_mc', 'w_skkr057', 'w_sonik_flow',
        'w_szze370', 'w_uznr041'
    ]);

    function todayButtonStyle(anchor) {
        // PB ue_getdate belongs to dw_c (search criteria), not the detail or grid editors.
        const owner = anchor.closest('.filter-bar')?.closest('[data-pgm-id]');
        const id = owner?.getAttribute('data-pgm-id')?.trim().toLowerCase() || '';
        const enabled = getDateWindows.has(id.startsWith('w_') ? id : 'w_' + id);
        const color = enabled ? '#16a34a' : '#475569';
        // Range calendar styles also set important colors on mobile.
        return `border: 1px solid ${color} !important; color: ${color} !important;`;
    }

    function getPaneId(pane) {
        if (!pane || !pane.dataset) return null;
        if (!pane.dataset.aamsCalPaneId) {
            calPaneSeq += 1;
            pane.dataset.aamsCalPaneId = 'calp_' + calPaneSeq;
        }
        return pane.dataset.aamsCalPaneId;
    }

    function getScopedKey(inputId, pane) {
        if (typeof inputId === 'string' && instances[inputId] && inputId.includes('::')) {
            return inputId;
        }
        const rawId = (inputId && typeof inputId === 'object' && inputId.nodeType === 1)
            ? (inputId.id || inputId.getAttribute('name') || 'filterYmd')
            : String(inputId || 'filterYmd');
        let resolvedPane = pane || null;
        if (!resolvedPane && inputId && typeof inputId === 'object' && inputId.nodeType === 1 && typeof inputId.closest === 'function') {
            resolvedPane = inputId.closest('.tab-pane') || inputId.closest('.view-container');
        }
        const paneId = getPaneId(resolvedPane);
        return paneId ? (paneId + '::' + rawId) : rawId;
    }

    function resolveInstanceKey(inputId, paneOrEl) {
        if (typeof inputId === 'string' && instances[inputId] && inputId.includes('::')) {
            return inputId;
        }
        let pane = null;
        if (paneOrEl && typeof paneOrEl.closest === 'function') {
            pane = (paneOrEl.classList && (paneOrEl.classList.contains('tab-pane') || paneOrEl.classList.contains('view-container')))
                ? paneOrEl
                : (paneOrEl.closest('.tab-pane') || paneOrEl.closest('.view-container'));
        }
        if (!pane && typeof document !== 'undefined') {
            pane = document.querySelector('.tab-pane.active');
        }
        const scopedKey = getScopedKey(inputId, pane);
        if (instances[scopedKey]) return scopedKey;
        const rawId = (inputId && typeof inputId === 'object' && inputId.nodeType === 1)
            ? (inputId.id || inputId.getAttribute('name') || 'filterYmd')
            : String(inputId || 'filterYmd');
        return instances[rawId] ? rawId : scopedKey;
    }

    function normalizeHolidayYmd(ymd) {
        if (!ymd) return '';
        const digits = String(ymd).replace(/[^0-9]/g, '');
        if (digits.length < 8) return '';
        return digits.substring(0, 4) + '-' + digits.substring(4, 6) + '-' + digits.substring(6, 8);
    }

    function isUsHolidayText(text) {
        if (!text) return false;
        const lower = String(text).toLowerCase();
        return lower.includes('us portfolio model')
            || lower.includes('외화자산운용')
            || lower.includes('usportfoliomodel')
            || lower.includes('foreignassetmanagement')
            || lower.includes('uspm');
    }

    const US_MONTH_NAMES = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
    const US_WEEKDAY_NAMES = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
    const KR_WEEKDAY_NAMES = ['일', '월', '화', '수', '목', '금', '토'];

    function getCalendarLocale(nationCd) {
        const isUs = String(nationCd || '').trim().toUpperCase() === 'US';
        return {
            isUs: isUs,
            weekdays: isUs ? US_WEEKDAY_NAMES : KR_WEEKDAY_NAMES,
            todayLabel: isUs ? 'Today' : '오늘',
            thisMonthLabel: isUs ? 'This Month' : '이번달',
            prevYearTitle: isUs ? 'Prev Year' : '이전 년도',
            prevMonthTitle: isUs ? 'Prev Month' : '이전 월',
            nextMonthTitle: isUs ? 'Next Month' : '다음 월',
            nextYearTitle: isUs ? 'Next Year' : '다음 년도',
            holidayTitle: isUs ? 'Holiday' : '휴무일',
            formatYearTitle: function(y) { return isUs ? String(y) : (y + '년'); },
            formatYearMonthTitle: function(y, m) {
                return isUs ? (US_MONTH_NAMES[m] + ' ' + y) : (y + '년 ' + (m + 1) + '월');
            },
            formatMonthCell: function(m, padZero) {
                if (isUs) return US_MONTH_NAMES[m];
                return (padZero ? String(m + 1).padStart(2, '0') : String(m + 1)) + '월';
            }
        };
    }

    function resolveNationCd(paneOrEl) {
        let pane = null;
        if (paneOrEl && typeof paneOrEl.closest === 'function') {
            pane = paneOrEl.classList && paneOrEl.classList.contains('tab-pane')
                ? paneOrEl
                : (paneOrEl.closest('.tab-pane') || paneOrEl.closest('.view-container'));
        } else if (paneOrEl && paneOrEl.nodeType === 1) {
            pane = paneOrEl;
        }

        if (pane) {
            const explicitNation = pane.getAttribute('data-nation-cd')
                || (pane.querySelector('.view-container') && pane.querySelector('.view-container').getAttribute('data-nation-cd'));
            if (explicitNation && explicitNation.trim()) {
                return explicitNation.trim().toUpperCase();
            }

            const breadcrumb = pane.querySelector('.breadcrumb');
            if (breadcrumb) {
                const bcText = (breadcrumb.dataset && breadcrumb.dataset.breadcrumbFull)
                    || breadcrumb.getAttribute('title')
                    || breadcrumb.textContent
                    || '';
                if (isUsHolidayText(bcText)) return 'US';
            }

            const tabKey = pane.getAttribute('data-tab-key') || pane.getAttribute('data-pgm-no');
            if (window.AamsTabManager && Array.isArray(window.AamsTabManager.openTabs)) {
                const tab = window.AamsTabManager.openTabs.find(function(t) {
                    return t.tabKey === tabKey || t.pgmNo === tabKey;
                });
                if (tab) {
                    if (isUsHolidayText(tab.breadcrumb) || isUsHolidayText(tab.url)) return 'US';
                    if (tab.topPgmNo) {
                        const topNavEl = document.querySelector('.top-nav-item[data-pgm-no="' + tab.topPgmNo + '"]');
                        if (topNavEl && isUsHolidayText(topNavEl.textContent)) return 'US';
                    }
                }
            }
        }

        const activeTopNav = document.querySelector('.top-nav-item.active');
        if (activeTopNav && isUsHolidayText(activeTopNav.textContent)) {
            return 'US';
        }

        return 'KR';
    }

    function loadHolidays(nationCd, onLoaded) {
        const code = (nationCd && String(nationCd).trim().toUpperCase() === 'US') ? 'US' : 'KR';
        if (holidayCache[code]) {
            if (typeof onLoaded === 'function') onLoaded(holidayCache[code]);
            return;
        }
        if (!holidayPromises[code]) {
            holidayPromises[code] = fetch('/api/common/holidays?nationCd=' + encodeURIComponent(code), {
                credentials: 'same-origin'
            })
                .then(function(res) { return res.ok ? res.json() : []; })
                .then(function(list) {
                    const set = new Set();
                    if (Array.isArray(list)) {
                        list.forEach(function(item) {
                            const norm = normalizeHolidayYmd(item);
                            if (norm) set.add(norm);
                        });
                    }
                    holidayCache[code] = set;
                    return set;
                })
                .catch(function(err) {
                    console.error('AamsCalendar error loading holidays (' + code + '):', err);
                    delete holidayPromises[code];
                    return new Set();
                });
        }
        holidayPromises[code].then(function(set) {
            if (typeof onLoaded === 'function') onLoaded(set);
        });
    }

    function isHolidayDate(nationCd, ymd) {
        const code = (nationCd && String(nationCd).trim().toUpperCase() === 'US') ? 'US' : 'KR';
        const set = holidayCache[code];
        if (!set) return false;
        const norm = normalizeHolidayYmd(ymd);
        return norm ? set.has(norm) : false;
    }

    /**
     * Converts an 8-digit date or a dot/dash separated date to yyyy.mm.dd.
     * Invalid or incomplete values are left untouched so the caller can correct them.
     */
    function normalizeDateInput(value) {
        const raw = value == null ? '' : String(value).trim();
        if (!raw) return '';

        const digits = raw.replace(/\D/g, '');
        if (digits.length !== 8) return raw;

        const year = Number(digits.substring(0, 4));
        const month = Number(digits.substring(4, 6));
        const day = Number(digits.substring(6, 8));
        const date = new Date(year, month - 1, day);
        if (date.getFullYear() !== year || date.getMonth() !== month - 1 || date.getDate() !== day) {
            return raw;
        }
        return year + '.' + String(month).padStart(2, '0') + '.' + String(day).padStart(2, '0');
    }

    function bindManualDateInput(inputEl) {
        if (!inputEl || inputEl.dataset.aamsManualDateBound === 'true') return;
        inputEl.dataset.aamsManualDateBound = 'true';

        const normalize = function() {
            const normalized = normalizeDateInput(inputEl.value);
            if (normalized && normalized !== inputEl.value) inputEl.value = normalized;
        };
        inputEl.addEventListener('blur', normalize);
        inputEl.addEventListener('keydown', function(e) {
            if (e.key === 'Enter') {
                normalize();
                inputEl.dispatchEvent(new Event('change', { bubbles: true }));
                return;
            }
            if (e.ctrlKey || e.metaKey || e.altKey) return;

            const val = inputEl.value || '';
            const start = inputEl.selectionStart;
            const end = inputEl.selectionEnd;
            if (start == null || end == null || start !== end) return;
            if (!/^\d{4}[.-]\d{2}[.-]\d{2}$/.test(val)) return;

            // 구분자(., -) 위치에서 '.' 또는 '-' 입력 시 다음 숫자 위치로 이동
            if ((e.key === '.' || e.key === '-') && (start === 4 || start === 7)) {
                e.preventDefault();
                inputEl.setSelectionRange(start + 1, start + 1);
                return;
            }

            // yyyy.mm.dd 형식에서 숫자 입력 시 현재 위치 숫자를 덮어쓰기 (EditMask 방식)
            if (/^[0-9]$/.test(e.key)) {
                let pos = start;
                if (pos === 4 || pos === 7) {
                    pos += 1;
                }
                if (pos < val.length && /\d/.test(val[pos])) {
                    e.preventDefault();
                    inputEl.value = val.slice(0, pos) + e.key + val.slice(pos + 1);
                    let nextPos = pos + 1;
                    if (nextPos === 4 || nextPos === 7) {
                        nextPos += 1;
                    }
                    inputEl.setSelectionRange(nextPos, nextPos);
                }
            }
        });
    }

    return {
        instances: instances,
        normalizeDateInput: normalizeDateInput,

        /**
         * Attach/Initialize calendar instance on an input element ID (Highlight Mode / General Mode)
         */
        init: function(inputId, options) {
            // [방어 코드 1] inputId가 DOM Element인 경우 ID 및 pane 자동 추출
            if (inputId && typeof inputId === 'object' && inputId.nodeType === 1) {
                options = options || {};
                if (!options.pane) {
                    options.pane = (typeof inputId.closest === 'function') ? inputId.closest('.tab-pane') : null;
                }
                inputId = inputId.id || inputId.getAttribute('name') || 'filterYmd';
            }

            // [방어 코드 2] options가 문자열(초기 날짜)로 전달된 경우 정규화
            if (typeof options === 'string') {
                options = { initialYmd: options };
            }
            options = options || {};
            const isMonthMode = (options.mode === 'month' || options.type === 'month' || options.isMonth === true);
            const initialYmd = options.initialYm || options.initialYmd || "";
            let initialYear = new Date().getFullYear();
            let initialMonth = new Date().getMonth(); // 0-indexed (0=1월, 11=12월)

            if (initialYmd && initialYmd.length >= 6) {
                const parts = initialYmd.split(/[-.]/);
                if (parts.length >= 2) {
                    initialYear = parseInt(parts[0], 10);
                    initialMonth = parseInt(parts[1], 10) - 1;
                }
            }

            const isSimple = !!(options.isSimple || options.simple || options.highlight === false || isMonthMode);
            const rawInputId = String(inputId || 'filterYmd');
            const targetPane = options.pane || null;
            const instKey = getScopedKey(rawInputId, targetPane);

            instances[instKey] = {
                instanceKey: instKey,
                inputId: rawInputId,
                pane: targetPane,
                popoverId: instKey + "_popover",
                titleId: instKey + "_title",
                monthsGridId: instKey + "_monthsGrid",
                daysGridId: instKey + "_daysGrid",
                mode: isMonthMode ? 'month' : 'date',
                calYear: initialYear,
                calMonth: initialMonth,
                isSimple: isSimple,
                trDatesSet: isSimple ? new Set() : new Set(options.highlightDates || []),
                datesApiUrl: isSimple ? null : (options.datesApiUrl || null),
                historyTitle: options.historyTitle || "데이터 존재",
                onSelect: options.onSelect || null,
                clickBound: false
            };

            this.buildDOM(instKey, initialYmd);
            this.render(instKey);
            this.bindOutsideClick(instKey);

            if (!isSimple && options.datesApiUrl && (!options.highlightDates || options.highlightDates.length === 0)) {
                this.loadHighlightDates(instKey, options.datesApiUrl, options.corpGr, targetPane);
            }
        },

        /**
         * 순정 상태의 달력 초기화 (데이터 존재 여부 파악/하이라이트 없이 날짜 선택만 지원)
         * @param {string|HTMLElement} inputId - 날짜 input 요소 ID 또는 DOM Element
         * @param {object|string} options - { initialYmd, pane, onSelect } 또는 initialYmd 문자열
         */
        initSimple: function(inputId, options) {
            if (typeof options === 'string') {
                options = { initialYmd: options };
            }
            options = options || {};
            options.isSimple = true;
            options.highlight = false;
            options.datesApiUrl = null;
            options.highlightDates = [];
            this.init(inputId, options);
        },

        /**
         * 연월 전용 달력 초기화 (YYYY-MM 모드)
         * @param {string|HTMLElement} inputId - 날짜 input 요소 ID 또는 DOM Element
         * @param {object|string} options - { initialYm, pane, onSelect } 또는 initialYm 문자열
         */
        initMonth: function(inputId, options) {
            if (typeof options === 'string') {
                options = { initialYmd: options };
            }
            options = options || {};
            options.mode = 'month';
            options.isSimple = true;
            this.init(inputId, options);
        },

        /**
         * 캘린더 인스턴스 제거 및 DOM 정리
         */
        destroy: function(inputId, pane) {
            const instKey = resolveInstanceKey(inputId, pane);
            const inst = instances[instKey];
            if (!inst) return;
            const popover = this.getElement(inst.popoverId, inst.pane);
            if (popover) popover.remove();
            delete instances[instKey];
        },

        getElement: function(inputId, pane) {
            if (!inputId) return null;
            if (typeof inputId === 'object' && inputId.nodeType === 1) return inputId;
            if (typeof inputId !== 'string') return null;

            try {
                if (pane && typeof pane.querySelector === 'function') {
                    const el = pane.querySelector('#' + inputId);
                    if (el) return el;

                    // MDI tab isolation: Check wrapper context inside pane
                    const wrapperEl = pane.querySelector('.aams-calendar-wrapper');
                    if (wrapperEl) {
                        if (inputId.includes('popover')) {
                            const p = wrapperEl.querySelector('.calendar-popover');
                            if (p) return p;
                        }
                        if (inputId.includes('title')) {
                            const t = wrapperEl.querySelector('.calendar-title');
                            if (t) return t;
                        }
                        if (inputId.includes('monthsGrid')) {
                            const m = wrapperEl.querySelector('.calendar-months-grid');
                            if (m) return m;
                        }
                        if (inputId.includes('daysGrid')) {
                            const d = wrapperEl.querySelector('.calendar-days-grid');
                            if (d) return d;
                        }
                    }
                    return null;
                }
            } catch (e) {
                // Ignore querySelector syntax errors
            }
            return document.getElementById(inputId);
        },

        buildDOM: function(inputId, initialYmd) {
            const inst = instances[inputId];
            if (!inst) return;

            const inputEl = this.getElement(inst.inputId, inst.pane);
            if (!inputEl) return;

            // 1. Create or ensure input wrapper
            let wrapper = inputEl.closest('.aams-calendar-wrapper');
            if (!wrapper) {
                wrapper = document.createElement('div');
                wrapper.className = 'aams-calendar-wrapper';
                wrapper.style.cssText = 'position: relative; display: inline-flex; align-items: center;';

                inputEl.parentNode.insertBefore(wrapper, inputEl);
                wrapper.appendChild(inputEl);

                // Style input element
                try { inputEl.type = 'text'; } catch(e) {}
                inputEl.className = 't-input aams-calendar-input';
                inputEl.style.cssText = 'width: 110px; padding: 4px 8px; font-size: 13px; text-align: center; border: 1px solid #cbd5e1; border-radius: 4px 0 0 4px; cursor: pointer; background: #ffffff;';
                inputEl.readOnly = false;
                const rawDateVal = initialYmd || inputEl.value;
                if (rawDateVal) {
                    inputEl.value = (inst.mode === 'month') ? rawDateVal : normalizeDateInput(rawDateVal);
                }
                bindManualDateInput(inputEl);

                // Create calendar icon button
                const btn = document.createElement('button');
                btn.type = 'button';
                btn.className = 't-btn btn-calendar';
                btn.style.cssText = 'padding: 5px 10px; border-radius: 0 4px 4px 0; border-left: none; background-color: #3b82f6; color: #ffffff; border: 1px solid #3b82f6; cursor: pointer;';
                btn.innerHTML = '<i class="fa-regular fa-calendar-days"></i>';
                btn.onclick = function(e) {
                    if (e) e.stopPropagation();
                    AamsCalendar.toggle(inputId, e);
                };
                wrapper.appendChild(btn);
            } else {
                inputEl.readOnly = false;
                const rawDateVal = inputEl.value || initialYmd;
                if (rawDateVal) {
                    inputEl.value = (inst.mode === 'month') ? rawDateVal : normalizeDateInput(rawDateVal);
                }
                bindManualDateInput(inputEl);
                const btn = wrapper.querySelector('.btn-calendar');
                if (btn) {
                    btn.onclick = function(e) {
                        if (e) e.stopPropagation();
                        AamsCalendar.toggle(inputId, e);
                    };
                }
            }

            // 2. Create or recreate Popover DOM *only within this specific wrapper*
            let popover = wrapper.querySelector('.calendar-popover');
            if (!popover) {
                popover = document.createElement('div');
                popover.className = 'calendar-popover' + (inst.mode === 'month' ? ' aams-month-popover' : '');
                popover.style.cssText = 'display: none; position: absolute; top: 100%; left: 0; margin-top: 6px; z-index: 9999; background: #ffffff; border: 1px solid #708090; box-shadow: 0 4px 15px rgba(0, 0, 0, 0.2); width: ' + (inst.mode === 'month' ? '210px' : '235px') + '; padding: 4px; font-family: "맑은 고딕", sans-serif; border-radius: 4px;';
                wrapper.appendChild(popover);
            }
            popover.id = inst.popoverId;

            const locale = getCalendarLocale(resolveNationCd(inst.pane || inputEl));
            const weekdayColors = ['#ef4444', '#334155', '#334155', '#334155', '#334155', '#334155', '#2563eb'];
            const weekdayHtml = locale.weekdays.map(function(w, idx) {
                return `<span style="color: ${weekdayColors[idx]};">${w}</span>`;
            }).join('');

            if (inst.mode === 'month') {
                popover.innerHTML = `
                    <div style="display: flex; align-items: center; justify-content: space-between; padding: 4px 2px; border-bottom: 1px solid #e2e8f0; font-size: 13px;">
                        <div style="display: flex; align-items: center; gap: 4px;">
                            <button type="button" class="cal-nav-btn" onclick="AamsCalendar.prevYear('${inputId}', event)" title="${locale.prevYearTitle}" style="background: none; border: none; cursor: pointer; color: #2563eb; font-weight: 800; font-size: 16px; padding: 0 4px; min-width: 22px; height: 24px; display: inline-flex; align-items: center; justify-content: center; line-height: 1;">«</button>
                            <span id="${inst.titleId}" class="calendar-title" style="font-weight: 700; font-size: 14px; color: #1e293b; margin: 0 4px;"></span>
                            <button type="button" class="cal-nav-btn" onclick="AamsCalendar.nextYear('${inputId}', event)" title="${locale.nextYearTitle}" style="background: none; border: none; cursor: pointer; color: #2563eb; font-weight: 800; font-size: 16px; padding: 0 4px; min-width: 22px; height: 24px; display: inline-flex; align-items: center; justify-content: center; line-height: 1;">»</button>
                        </div>
                        <button type="button" onclick="AamsCalendar.setThisMonth('${inputId}', event)" style="background: #ffffff; border: 1px solid #16a34a; color: #16a34a; font-weight: bold; padding: 1px 7px; font-size: 11px; cursor: pointer; border-radius: 2px;">${locale.thisMonthLabel}</button>
                    </div>
                    <div id="${inst.monthsGridId}" class="calendar-months-grid" style="display: grid; grid-template-columns: repeat(3, 1fr); gap: 6px; padding: 8px 4px; text-align: center;"></div>
                `;
            } else {
                popover.innerHTML = `
                    <div style="display: flex; align-items: center; justify-content: space-between; padding: 4px 2px; border-bottom: 1px solid #e2e8f0; font-size: 13px;">
                        <div style="display: flex; align-items: center; gap: 3px;">
                            <button type="button" class="cal-nav-btn" onclick="AamsCalendar.prevYear('${inputId}', event)" title="${locale.prevYearTitle}" style="background: none; border: none; cursor: pointer; color: #2563eb; font-weight: 800; font-size: 16px; padding: 0 4px; min-width: 22px; height: 24px; display: inline-flex; align-items: center; justify-content: center; line-height: 1;">«</button>
                            <button type="button" class="cal-nav-btn" onclick="AamsCalendar.prevMonth('${inputId}', event)" title="${locale.prevMonthTitle}" style="background: none; border: none; cursor: pointer; color: #2563eb; font-weight: 800; font-size: 16px; padding: 0 4px; min-width: 22px; height: 24px; display: inline-flex; align-items: center; justify-content: center; line-height: 1;">‹</button>
                            <span id="${inst.titleId}" class="calendar-title" style="font-weight: 700; font-size: 13px; color: #1e293b; margin: 0 4px;"></span>
                            <button type="button" class="cal-nav-btn" onclick="AamsCalendar.nextMonth('${inputId}', event)" title="${locale.nextMonthTitle}" style="background: none; border: none; cursor: pointer; color: #2563eb; font-weight: 800; font-size: 16px; padding: 0 4px; min-width: 22px; height: 24px; display: inline-flex; align-items: center; justify-content: center; line-height: 1;">›</button>
                            <button type="button" class="cal-nav-btn" onclick="AamsCalendar.nextYear('${inputId}', event)" title="${locale.nextYearTitle}" style="background: none; border: none; cursor: pointer; color: #2563eb; font-weight: 800; font-size: 16px; padding: 0 4px; min-width: 22px; height: 24px; display: inline-flex; align-items: center; justify-content: center; line-height: 1;">»</button>
                        </div>
                        <button type="button" onclick="AamsCalendar.setToday('${inputId}', event)" style="background: #ffffff; ${todayButtonStyle(inputEl)} font-weight: bold; padding: 1px 7px; font-size: 11px; cursor: pointer; border-radius: 2px;">${locale.todayLabel}</button>
                    </div>
                    <div style="background-color: #3b4859; color: #ffffff; padding: 4px 3px; margin: 3px 0;">
                        <div id="${inst.monthsGridId}" class="calendar-months-grid" style="display: grid; grid-template-columns: repeat(6, 1fr); gap: 2px; text-align: center; font-size: 11px;"></div>
                    </div>
                    <div style="display: grid; grid-template-columns: repeat(7, 1fr); text-align: center; font-weight: 600; font-size: 12px; padding: 3px 0; background: #fafafa;">
                        ${weekdayHtml}
                    </div>
                    <div id="${inst.daysGridId}" class="calendar-days-grid" style="display: grid; grid-template-columns: repeat(7, 1fr); gap: 1px; text-align: center; font-size: 12px; padding: 2px 0;"></div>
                `;
            }
        },

        setHighlightDates: function(inputId, dates, pane) {
            const instKey = resolveInstanceKey(inputId, pane);
            const inst = instances[instKey];
            if (!inst || inst.isSimple) return;
            inst.trDatesSet = new Set(Array.isArray(dates) ? dates : []);
            this.render(instKey);
        },

        loadHighlightDates: function(inputId, apiUrl, paramCorpGr, pane) {
            const instKey = resolveInstanceKey(inputId, pane);
            const inst = instances[instKey];
            if (!inst || inst.isSimple) return;
            const baseUrl = apiUrl || inst.datesApiUrl;
            if (!baseUrl) return;
            const separator = baseUrl.includes('?')
                ? (baseUrl.endsWith('?') || baseUrl.endsWith('&') ? '' : '&')
                : '?';
            const targetUrl = baseUrl + (paramCorpGr ? separator + 'corpGr=' + encodeURIComponent(paramCorpGr) : '');
            fetch(targetUrl)
                .then(res => res.json())
                .then(dates => {
                    if (Array.isArray(dates)) {
                        inst.trDatesSet = new Set(dates);
                        this.render(instKey);
                    }
                })
                .catch(err => console.error("AamsCalendar error loading dates:", err));
        },

        toggle: function(inputId, e) {
            // disabled 또는 filter-disabled 상태인 경우 달력 열기 방지
            if (e && e.target) {
                const triggerEl = e.target.closest ? (e.target.closest('button') || e.target.closest('input')) : e.target;
                if (triggerEl && (triggerEl.disabled || triggerEl.classList.contains('disabled') || triggerEl.classList.contains('filter-disabled'))) {
                    return;
                }
            }

            if (inputId && typeof inputId === 'object' && inputId.nodeType === 1) {
                inputId = inputId.id || inputId.getAttribute('name') || 'filterYmd';
            }

            // 1) 이벤트 발생 위치로부터 현재 wrapper 및 tab-pane 감지
            const currentWrapper = (e && e.target && typeof e.target.closest === 'function') ? e.target.closest('.aams-calendar-wrapper') : null;
            const eventPane = (currentWrapper && typeof currentWrapper.closest === 'function')
                ? (currentWrapper.closest('.tab-pane') || currentWrapper.closest('.view-container'))
                : ((e && e.target && typeof e.target.closest === 'function')
                    ? (e.target.closest('.tab-pane') || e.target.closest('.view-container'))
                    : null);

            const scopedKey = eventPane ? getScopedKey(inputId, eventPane) : resolveInstanceKey(inputId, null);
            let inst = instances[scopedKey];

            if (eventPane) {
                if (!inst) {
                    const paneInput = (currentWrapper ? currentWrapper.querySelector('input') : null) || eventPane.querySelector('#' + inputId);
                    this.initSimple(inputId, { pane: eventPane, initialYmd: paneInput ? paneInput.value : "" });
                    inst = instances[getScopedKey(inputId, eventPane)];
                } else {
                    inst.pane = eventPane;
                }
            }

            if (!inst) {
                const inputEl = this.getElement(inputId, null);
                if (inputEl) {
                    const fallbackPane = (typeof inputEl.closest === 'function') ? (inputEl.closest('.tab-pane') || inputEl.closest('.view-container')) : null;
                    this.initSimple(inputId, { pane: fallbackPane, initialYmd: inputEl.value });
                    inst = instances[getScopedKey(inputId, fallbackPane)];
                }
            }
            if (!inst) {
                console.warn("[AamsCalendar] No calendar instance registered for:", inputId);
                return;
            }
            const activeKey = inst.instanceKey || scopedKey;

            // 2) 현재 wrapper 내부에서 popover 찾기 (없으면 현재 wrapper에 즉시 생성)
            let popover = null;
            if (currentWrapper) {
                popover = currentWrapper.querySelector('.calendar-popover');
                if (!popover) {
                    const inputVal = (currentWrapper.querySelector('input') ? currentWrapper.querySelector('input').value : "") || inst.initialYmd || "";
                    this.buildDOM(activeKey, inputVal);
                    popover = currentWrapper.querySelector('.calendar-popover');
                }
            }
            if (!popover) {
                popover = this.getElement(inst.popoverId, inst.pane);
                if (!popover) {
                    this.buildDOM(activeKey, inst.initialYmd || "");
                    popover = this.getElement(inst.popoverId, inst.pane);
                }
            }
            if (!popover) return;

            // 3) 다른 열려있는 모든 popover 닫기
            document.querySelectorAll('.calendar-popover').forEach(function(p) {
                if (p !== popover) p.style.display = 'none';
            });

            // 4) 현재 팝오버 토글
            if (popover.style.display === "none" || popover.style.display === "") {
                const currentInput = (currentWrapper ? currentWrapper.querySelector('input') : null) || this.getElement(inst.inputId, inst.pane);
                if (currentInput && currentInput.value) {
                    const parts = currentInput.value.replace(/[^0-9]/g, '');
                    if (parts.length >= 6) {
                        inst.calYear = parseInt(parts.substring(0, 4), 10);
                        inst.calMonth = parseInt(parts.substring(4, 6), 10) - 1;
                    }
                }
                inst.nationCd = resolveNationCd(inst.pane || eventPane || (e && e.target));
                this.render(activeKey, popover);
                popover.style.display = "block";
                const selfCal = this;
                loadHolidays(inst.nationCd, function() {
                    if (popover && popover.style.display === "block") {
                        selfCal.render(activeKey, popover);
                    }
                });
            } else {
                popover.style.display = "none";
            }
        },

        close: function(inputId, targetPopover) {
            if (targetPopover) {
                targetPopover.style.display = "none";
                return;
            }
            const inst = instances[inputId];
            if (!inst) return;
            const popover = this.getElement(inst.popoverId, inst.pane);
            if (popover) popover.style.display = "none";
        },

        prevYear: function(inputId, e) {
            const inst = instances[inputId];
            if (!inst) return;
            inst.calYear--;
            const popover = (e && e.target) ? e.target.closest('.calendar-popover') : null;
            this.render(inputId, popover);
        },

        nextYear: function(inputId, e) {
            const inst = instances[inputId];
            if (!inst) return;
            inst.calYear++;
            const popover = (e && e.target) ? e.target.closest('.calendar-popover') : null;
            this.render(inputId, popover);
        },

        prevMonth: function(inputId, e) {
            const inst = instances[inputId];
            if (!inst) return;
            inst.calMonth--;
            if (inst.calMonth < 0) {
                inst.calMonth = 11;
                inst.calYear--;
            }
            const popover = (e && e.target) ? e.target.closest('.calendar-popover') : null;
            this.render(inputId, popover);
        },

        nextMonth: function(inputId, e) {
            const inst = instances[inputId];
            if (!inst) return;
            inst.calMonth++;
            if (inst.calMonth > 11) {
                inst.calMonth = 0;
                inst.calYear++;
            }
            const popover = (e && e.target) ? e.target.closest('.calendar-popover') : null;
            this.render(inputId, popover);
        },

        selectMonth: function(inputId, mIndex, e) {
            const inst = instances[inputId];
            if (!inst) return;
            inst.calMonth = mIndex;
            const popover = (e && e.target) ? e.target.closest('.calendar-popover') : null;
            this.render(inputId, popover);
        },

        setThisMonth: function(inputId, e) {
            const inst = instances[inputId];
            if (!inst) return;
            const now = new Date();
            const y = now.getFullYear();
            const m = String(now.getMonth() + 1).padStart(2, '0');
            const ymStr = `${y}-${m}`;

            const popover = (e && e.target) ? e.target.closest('.calendar-popover') : null;
            const wrapper = popover ? popover.closest('.aams-calendar-wrapper') : null;
            const inputEl = (wrapper ? wrapper.querySelector('input') : null) || this.getElement(inst.inputId, inst.pane);
            if (inputEl) {
                inputEl.value = ymStr;
                try {
                    inputEl.dispatchEvent(new Event('input', { bubbles: true }));
                    inputEl.dispatchEvent(new Event('change', { bubbles: true }));
                } catch(err) {}
            }

            inst.calYear = y;
            inst.calMonth = now.getMonth();
            this.close(inputId, popover);

            if (typeof inst.onSelect === 'function') {
                inst.onSelect(ymStr);
            }
        },

        setToday: function(inputId, e) {
            const inst = instances[inputId];
            if (!inst) return;
            const now = new Date();
            const y = now.getFullYear();
            const m = String(now.getMonth() + 1).padStart(2, '0');
            const d = String(now.getDate()).padStart(2, '0');
            const todayStr = `${y}-${m}-${d}`;
            
            const popover = (e && e.target) ? e.target.closest('.calendar-popover') : null;
            const wrapper = popover ? popover.closest('.aams-calendar-wrapper') : null;
            const inputEl = (wrapper ? wrapper.querySelector('input') : null) || this.getElement(inst.inputId, inst.pane);
            if (inputEl) {
                inputEl.value = normalizeDateInput(todayStr);
                try {
                    inputEl.dispatchEvent(new Event('input', { bubbles: true }));
                    inputEl.dispatchEvent(new Event('change', { bubbles: true }));
                } catch(err) {}
            }

            inst.calYear = y;
            inst.calMonth = now.getMonth();
            this.close(inputId, popover);

            if (typeof inst.onSelect === 'function') {
                inst.onSelect(todayStr);
            }
        },

        render: function(inputId, targetPopover) {
            const inst = instances[inputId];
            if (!inst) return;

            const popover = targetPopover || this.getElement(inst.popoverId, inst.pane) || (inst.pane ? inst.pane.querySelector('.calendar-popover') : document.getElementById(inst.popoverId));
            if (!popover) return;

            const titleEl = popover.querySelector('.calendar-title') || this.getElement(inst.titleId, inst.pane);
            const monthsGridEl = popover.querySelector('.calendar-months-grid') || this.getElement(inst.monthsGridId, inst.pane);
            const daysGridEl = popover.querySelector('.calendar-days-grid') || this.getElement(inst.daysGridId, inst.pane);

            const inputElForLocale = this.getElement(inst.inputId, inst.pane);
            const locale = getCalendarLocale(resolveNationCd(inst.pane || inputElForLocale));

            // [연월(Month) 달력 모드 렌더링]
            if (inst.mode === 'month') {
                if (titleEl) titleEl.textContent = locale.formatYearTitle(inst.calYear);
                if (!monthsGridEl) return;
                monthsGridEl.innerHTML = "";

                const inputEl = inputElForLocale;
                const selectedVal = inputEl ? inputEl.value.trim() : "";
                const cleanDigits = selectedVal.replace(/\D/g, "");
                const selectedYear = cleanDigits.length >= 4 ? parseInt(cleanDigits.substring(0, 4), 10) : -1;
                const selectedMonth = cleanDigits.length >= 6 ? parseInt(cleanDigits.substring(4, 6), 10) - 1 : -1;

                const now = new Date();
                const nowYear = now.getFullYear();
                const nowMonth = now.getMonth();

                const self = this;
                for (let m = 0; m < 12; m++) {
                    const btn = document.createElement("button");
                    btn.type = "button";
                    btn.textContent = locale.formatMonthCell(m, false);
                    btn.style.cssText = "padding: 8px 0; font-size: 13px; font-weight: 500; border: 1px solid #e2e8f0; border-radius: 4px; background: #ffffff; color: #1e293b; cursor: pointer; transition: all 0.15s ease;";

                    const isSelected = (inst.calYear === selectedYear && m === selectedMonth);
                    const isThisMonth = (inst.calYear === nowYear && m === nowMonth);

                    if (isSelected) {
                        btn.style.background = "#2563eb";
                        btn.style.borderColor = "#2563eb";
                        btn.style.color = "#ffffff";
                        btn.style.fontWeight = "700";
                    } else if (isThisMonth) {
                        btn.style.borderColor = "#3b82f6";
                        btn.style.color = "#2563eb";
                        btn.style.fontWeight = "700";
                    }

                    btn.onmouseenter = function() {
                        if (!isSelected) {
                            btn.style.background = "#f1f5f9";
                            btn.style.borderColor = "#cbd5e1";
                        }
                    };
                    btn.onmouseleave = function() {
                        if (!isSelected) {
                            btn.style.background = "#ffffff";
                            btn.style.borderColor = isThisMonth ? "#3b82f6" : "#e2e8f0";
                        }
                    };

                    btn.onclick = function(e) {
                        e.stopPropagation();
                        const ymStr = `${inst.calYear}-${String(m + 1).padStart(2, '0')}`;
                        if (inputEl) {
                            inputEl.value = ymStr;
                            try {
                                inputEl.dispatchEvent(new Event('input', { bubbles: true }));
                                inputEl.dispatchEvent(new Event('change', { bubbles: true }));
                            } catch(err) {}
                        }
                        inst.calMonth = m;
                        self.close(inputId, popover);

                        if (typeof inst.onSelect === 'function') {
                            inst.onSelect(ymStr);
                        }
                    };

                    monthsGridEl.appendChild(btn);
                }
                return;
            }

            if (!titleEl || !monthsGridEl || !daysGridEl) return;

            // 1. Header Title
            titleEl.textContent = locale.formatYearMonthTitle(inst.calYear, inst.calMonth);

            // 2. Month Selector Band
            monthsGridEl.innerHTML = "";
            for (let m = 0; m < 12; m++) {
                const mNum = locale.formatMonthCell(m, true);
                const mSpan = document.createElement("span");
                mSpan.textContent = mNum;
                mSpan.style.cursor = "pointer";
                mSpan.style.padding = "1px 0";

                if (m === inst.calMonth) {
                    mSpan.style.color = "#ffff00";
                    mSpan.style.fontWeight = "bold";
                    mSpan.style.textDecoration = "underline";
                } else {
                    mSpan.style.color = "#e2e8f0";
                }

                mSpan.onclick = (function(monthIdx) {
                    return function(e) {
                        e.stopPropagation();
                        AamsCalendar.selectMonth(inputId, monthIdx, e);
                    };
                })(m);
                monthsGridEl.appendChild(mSpan);
            }

            // 3. Days Grid (42 Cells)
            daysGridEl.innerHTML = "";

            const wrapper = popover.closest('.aams-calendar-wrapper');
            const inputEl = (wrapper ? wrapper.querySelector('input') : null) || inputElForLocale;
            const selectedYmd = normalizeHolidayYmd(inputEl ? inputEl.value : "");

            const firstDayOfWeek = new Date(inst.calYear, inst.calMonth, 1).getDay();
            const prevMonthLastDate = new Date(inst.calYear, inst.calMonth, 0).getDate();
            const currentMonthLastDate = new Date(inst.calYear, inst.calMonth + 1, 0).getDate();
            const totalCells = 42;

            // Prev month overflow
            for (let i = firstDayOfWeek - 1; i >= 0; i--) {
                const day = prevMonthLastDate - i;
                const prevM = (inst.calMonth - 1 < 0) ? 11 : inst.calMonth - 1;
                const prevY = (inst.calMonth - 1 < 0) ? inst.calYear - 1 : inst.calYear;
                const ymd = `${prevY}-${String(prevM + 1).padStart(2, '0')}-${String(day).padStart(2, '0')}`;

                const btn = this.createDayButton(inputId, day, ymd, true, false, false, false);
                daysGridEl.appendChild(btn);
            }

            // Current month days
            for (let day = 1; day <= currentMonthLastDate; day++) {
                const ymd = `${inst.calYear}-${String(inst.calMonth + 1).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
                const hasHistory = !inst.isSimple && inst.trDatesSet.has(ymd);
                const isSelected = (selectedYmd !== "" && ymd === selectedYmd);
                const dayOfWeek = new Date(inst.calYear, inst.calMonth, day).getDay();

                const btn = this.createDayButton(inputId, day, ymd, false, hasHistory, isSelected, dayOfWeek);
                daysGridEl.appendChild(btn);
            }

            // Next month overflow
            const renderedCount = daysGridEl.children.length;
            const remainingCells = totalCells - renderedCount;
            for (let day = 1; day <= remainingCells; day++) {
                const nextM = (inst.calMonth + 1 > 11) ? 0 : inst.calMonth + 1;
                const nextY = (inst.calMonth + 1 > 11) ? inst.calYear + 1 : inst.calYear;
                const ymd = `${nextY}-${String(nextM + 1).padStart(2, '0')}-${String(day).padStart(2, '0')}`;

                const btn = this.createDayButton(inputId, day, ymd, true, false, false, false);
                daysGridEl.appendChild(btn);
            }
        },

        createDayButton: function(inputId, dayNumber, ymd, isOverflow, hasHistory, isSelected, dayOfWeek) {
            const btn = document.createElement("button");
            btn.type = "button";
            btn.textContent = dayNumber;
            btn.style.cssText = "width: 100%; padding: 3px 0; border: none; background: none; cursor: pointer; font-size: 12px; line-height: 1.2; border-radius: 2px;";

            if (isOverflow) {
                btn.style.color = "#94a3b8";
            } else {
                const inst = instances[inputId];
                const isHoliday = isHolidayDate(inst && inst.nationCd, ymd);
                if (hasHistory) {
                    btn.style.color = "#00cc00"; // Bright vivid green
                    btn.style.fontWeight = "900";
                    btn.style.fontSize = "13px";
                    btn.title = (inst && inst.historyTitle) ? inst.historyTitle : "데이터 존재";
                } else if (dayOfWeek === 0 || isHoliday) {
                    btn.style.color = "#ef4444"; // Sunday & Holiday red
                    if (isHoliday) btn.title = getCalendarLocale(inst.nationCd).holidayTitle;
                } else if (dayOfWeek === 6) {
                    btn.style.color = "#2563eb"; // Saturday blue
                } else {
                    btn.style.color = "#1e293b";
                }

                if (isSelected) {
                    btn.style.fontWeight = "900";
                    btn.style.fontSize = "13px";
                    btn.style.textDecoration = "underline";
                    btn.style.backgroundColor = "#bfdbfe";
                    btn.style.outline = "1px solid #3b82f6";
                    if (!hasHistory && dayOfWeek !== 0 && !isHoliday) {
                        btn.style.color = "#1d4ed8";
                    }
                }
            }

            btn.onmouseenter = function() {
                if (!isSelected) {
                    btn.style.backgroundColor = "#f1f5f9";
                }
            };
            btn.onmouseleave = function() {
                if (!isSelected) {
                    btn.style.backgroundColor = "transparent";
                }
            };

            const self = this;
            btn.onclick = function(e) {
                e.stopPropagation();
                const popover = btn.closest('.calendar-popover');
                const wrapper = popover ? popover.closest('.aams-calendar-wrapper') : null;
                const inst = instances[inputId];
                const inputEl = (wrapper ? wrapper.querySelector('input') : null) || self.getElement(inst ? inst.inputId : inputId, inst ? inst.pane : null);
                if (inputEl) {
                    inputEl.value = normalizeDateInput(ymd);
                    try {
                        inputEl.dispatchEvent(new Event('input', { bubbles: true }));
                        inputEl.dispatchEvent(new Event('change', { bubbles: true }));
                    } catch(err) {}
                }
                self.close(inputId, popover);

                if (inst && typeof inst.onSelect === 'function') {
                    inst.onSelect(ymd);
                }
            };

            return btn;
        },

        bindOutsideClick: function(inputId) {
            const inst = instances[inputId];
            if (!inst || inst.clickBound) return;
            inst.clickBound = true;
            if (outsideClickBound) return;
            outsideClickBound = true;

            document.addEventListener("click", function(e) {
                const openPopovers = document.querySelectorAll('.calendar-popover');
                openPopovers.forEach(function(popover) {
                    if (popover.style.display === "block") {
                        const wrapper = popover.closest(".aams-calendar-wrapper");
                        if (wrapper && !wrapper.contains(e.target)) {
                            popover.style.display = "none";
                        }
                    }
                });
            });
        },

        // =========================================================================
        // AAMS Range Calendar (From-To w_calendar4day2 implementation)
        // =========================================================================
        rangeInstances: {},

        calcMonthsBefore: function(dateStr, months, sep) {
            months = (typeof months === 'number') ? months : 3;
            if (!dateStr) {
                const today = new Date();
                dateStr = this.formatDate(today.getFullYear(), today.getMonth() + 1, today.getDate(), '.');
            }
            const clean = String(dateStr).replace(/\D/g, '');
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
            const delimiter = sep || (dateStr.includes('-') ? '-' : '.');
            return this.formatDate(targetY, targetM, targetD, delimiter);
        },

        /**
         * Initialize dual From-To Range Calendar
         * @param {string} fromInputId - ID of start date input (e.g. 'filterFYmd')
         * @param {string} toInputId   - ID of end date input (e.g. 'filterTYmd')
         * @param {object} options     - { initialFYmd, initialTYmd, pane, onSelect, separator }
         */
        initRange: function(fromInputId, toInputId, options) {
            options = options || {};
            const rangeId = fromInputId + "_" + toInputId;
            const pane = options.pane || null;

            const fromEl = this.getElement(fromInputId, pane);
            const toEl = this.getElement(toInputId, pane);
            if (!fromEl || !toEl) {
                console.warn("[AamsCalendar] initRange: Inputs not found", fromInputId, toInputId);
                return;
            }

            // Determine initial dates
            const today = new Date();
            const todayStr = this.formatDate(today.getFullYear(), today.getMonth() + 1, today.getDate(), '.');

            let curTYmd = options.initialTYmd || toEl.value || todayStr;
            let curFYmd = options.initialFYmd || fromEl.value;
            // preserveSameDay retains an explicit one-day range; other screens keep the 3-month default.
            if (!curFYmd || (curFYmd === curTYmd && !options.preserveSameDay)) {
                curFYmd = this.calcMonthsBefore(curTYmd, 3, curTYmd.includes('-') ? '-' : '.');
            }

            // Normalize format with dot '.' if hyphens were used
            curFYmd = normalizeDateInput(curFYmd);
            curTYmd = normalizeDateInput(curTYmd);

            fromEl.value = curFYmd;
            toEl.value = curTYmd;

            const fParsed = this.parseDateStr(curFYmd);
            const tParsed = this.parseDateStr(curTYmd);

            this.rangeInstances[rangeId] = {
                rangeId: rangeId,
                fromInputId: fromInputId,
                toInputId: toInputId,
                pane: pane,
                curFYmd: curFYmd,
                curTYmd: curTYmd,
                backupFYmd: curFYmd,
                backupTYmd: curTYmd,
                calYearF: fParsed.year,
                calMonthF: fParsed.month,
                calYearT: tParsed.year,
                calMonthT: tParsed.month,
                onSelect: options.onSelect || null,
                popoverId: "range_popover_" + rangeId
            };

            this.buildRangeDOM(rangeId);
            this.renderRange(rangeId);
            this.bindRangeOutsideClick(rangeId);
        },

        parseDateStr: function(dateStr) {
            const today = new Date();
            if (!dateStr) {
                return { year: today.getFullYear(), month: today.getMonth(), day: today.getDate() };
            }
            const clean = dateStr.replace(/\D/g, '');
            if (clean.length === 8) {
                return {
                    year: parseInt(clean.substring(0, 4), 10),
                    month: parseInt(clean.substring(4, 6), 10) - 1,
                    day: parseInt(clean.substring(6, 8), 10)
                };
            }
            return { year: today.getFullYear(), month: today.getMonth(), day: today.getDate() };
        },

        formatDate: function(year, month, day, sep) {
            sep = sep || '.';
            const m = month < 10 ? '0' + month : '' + month;
            const d = day < 10 ? '0' + day : '' + day;
            return year + sep + m + sep + d;
        },

        buildRangeDOM: function(rangeId) {
            const inst = this.rangeInstances[rangeId];
            if (!inst) return;

            const fromEl = this.getElement(inst.fromInputId, inst.pane);
            const toEl = this.getElement(inst.toInputId, inst.pane);
            if (!fromEl || !toEl) return;

            // Ensure wrapper
            let wrapper = fromEl.closest('.range-calendar-wrapper');
            if (!wrapper) {
                wrapper = document.createElement('div');
                wrapper.className = 'range-calendar-wrapper';

                // Check if separator already exists between them
                let separator = fromEl.nextElementSibling;
                const hasExistingSep = separator && (separator.classList.contains('filter-separator') || separator.textContent.trim() === '~');

                fromEl.parentNode.insertBefore(wrapper, fromEl);
                wrapper.appendChild(fromEl);

                if (hasExistingSep) {
                    separator.className = 'range-calendar-separator';
                    wrapper.appendChild(separator);
                } else {
                    const sep = document.createElement('span');
                    sep.className = 'range-calendar-separator';
                    sep.textContent = '~';
                    wrapper.appendChild(sep);
                }

                wrapper.appendChild(toEl);

                // Add Calendar Popup Button
                const btn = document.createElement('button');
                btn.type = 'button';
                btn.className = 'btn-range-calendar';
                btn.title = '기간 선택 달력';
                btn.innerHTML = '<i class="fa-regular fa-calendar-days"></i>';
                btn.onclick = function(e) {
                    e.stopPropagation();
                    AamsCalendar.toggleRange(rangeId);
                };
                wrapper.appendChild(btn);
            }

            // Input element styling & click events
            try { fromEl.type = 'text'; } catch(e) {}
            try { toEl.type = 'text'; } catch(e) {}

            fromEl.className = 'filter-input range-calendar-input';
            toEl.className = 'filter-input range-calendar-input';
            fromEl.readOnly = false;
            toEl.readOnly = false;
            bindManualDateInput(fromEl);
            bindManualDateInput(toEl);

            // Remove existing popover if present
            const oldPopover = document.getElementById(inst.popoverId);
            if (oldPopover) oldPopover.remove();

            // Create Popover Window
            const popover = document.createElement('div');
            popover.id = inst.popoverId;
            popover.className = 'range-calendar-popover';

            const rangeLocale = getCalendarLocale(resolveNationCd(inst.pane || fromEl));
            const rangeWeekdayColors = ['#ef4444', '#334155', '#334155', '#334155', '#334155', '#334155', '#2563eb'];
            const rangeWeekdayHtml = rangeLocale.weekdays.map(function(w, idx) {
                return `<span style="color: ${rangeWeekdayColors[idx]};">${w}</span>`;
            }).join('');

            popover.innerHTML = `
                <div class="range-calendar-content">
                    <!-- 1. Left Calendar (From) -->
                    <div class="range-calendar-pane" id="pane_from_${rangeId}">
                        <div class="range-cal-header">
                            <div class="range-cal-nav">
                                <button type="button" class="btn-range-cal-nav" onclick="AamsCalendar.rangeNav('${rangeId}', 'F', 'prevYear')" title="${rangeLocale.prevYearTitle}" style="font-size: 20px !important; font-weight: 900 !important; width: 28px !important; height: 28px !important; min-width: 28px !important; line-height: 1 !important; color: #2563eb; background: none; border: none; cursor: pointer; padding: 0 3px; display: inline-flex; align-items: center; justify-content: center;">«</button>
                                <button type="button" class="btn-range-cal-nav" onclick="AamsCalendar.rangeNav('${rangeId}', 'F', 'prevMonth')" title="${rangeLocale.prevMonthTitle}" style="font-size: 20px !important; font-weight: 900 !important; width: 28px !important; height: 28px !important; min-width: 28px !important; line-height: 1 !important; color: #2563eb; background: none; border: none; cursor: pointer; padding: 0 3px; display: inline-flex; align-items: center; justify-content: center;">‹</button>
                                <span class="range-cal-title" id="title_from_${rangeId}"></span>
                                <button type="button" class="btn-range-cal-nav" onclick="AamsCalendar.rangeNav('${rangeId}', 'F', 'nextMonth')" title="${rangeLocale.nextMonthTitle}" style="font-size: 20px !important; font-weight: 900 !important; width: 28px !important; height: 28px !important; min-width: 28px !important; line-height: 1 !important; color: #2563eb; background: none; border: none; cursor: pointer; padding: 0 3px; display: inline-flex; align-items: center; justify-content: center;">›</button>
                                <button type="button" class="btn-range-cal-nav" onclick="AamsCalendar.rangeNav('${rangeId}', 'F', 'nextYear')" title="${rangeLocale.nextYearTitle}" style="font-size: 20px !important; font-weight: 900 !important; width: 28px !important; height: 28px !important; min-width: 28px !important; line-height: 1 !important; color: #2563eb; background: none; border: none; cursor: pointer; padding: 0 3px; display: inline-flex; align-items: center; justify-content: center;">»</button>
                            </div>
                            <button type="button" class="range-cal-btn-today" style="${todayButtonStyle(fromEl)}" onclick="AamsCalendar.rangeToday('${rangeId}', 'F')">${rangeLocale.todayLabel}</button>
                        </div>
                        <div class="range-cal-months-bar">
                            <div class="range-cal-months-grid" id="months_from_${rangeId}"></div>
                        </div>
                        <div class="range-cal-weekdays">
                            ${rangeWeekdayHtml}
                        </div>
                        <div class="range-cal-days-grid" id="days_from_${rangeId}"></div>
                    </div>

                    <!-- 2. Middle Control Center (3 Buttons matching PowerBuilder w_calendar4day2) -->
                    <div class="range-calendar-center">
                        <!-- Top: 중지하고 나가기 (btn_calender_stop.jpg / ■) -->
                        <button type="button" class="btn-range-center btn-range-stop" onclick="AamsCalendar.cancelRange('${rangeId}')" title="${rangeLocale.isUs ? 'Cancel' : '중지하고 나가기'}">
                            <i class="fa-solid fa-square"></i>
                        </button>

                        <!-- Middle: 좌측 달력의 날짜 기준으로 당일 조회 (btn_calender_from.jpg / ↦) -->
                        <button type="button" class="btn-range-center btn-range-sync-from" onclick="AamsCalendar.syncFrom('${rangeId}')" title="${rangeLocale.isUs ? 'Use start date for both dates' : '좌측 달력의 날짜 기준으로 당일 조회'}">
                            <i class="fa-solid fa-arrow-right"></i>
                        </button>

                        <!-- Bottom: 우측 달력의 날짜 기준으로 당일 조회 (btn_calender_to.jpg / ↤) -->
                        <button type="button" class="btn-range-center btn-range-sync-to" onclick="AamsCalendar.syncTo('${rangeId}')" title="${rangeLocale.isUs ? 'Use end date for both dates' : '우측 달력의 날짜 기준으로 당일 조회'}">
                            <i class="fa-solid fa-arrow-left"></i>
                        </button>
                    </div>

                    <!-- 3. Right Calendar (To) -->
                    <div class="range-calendar-pane" id="pane_to_${rangeId}">
                        <div class="range-cal-header">
                            <div class="range-cal-nav">
                                <button type="button" class="btn-range-cal-nav" onclick="AamsCalendar.rangeNav('${rangeId}', 'T', 'prevYear')" title="${rangeLocale.prevYearTitle}" style="font-size: 20px !important; font-weight: 900 !important; width: 28px !important; height: 28px !important; min-width: 28px !important; line-height: 1 !important; color: #2563eb; background: none; border: none; cursor: pointer; padding: 0 3px; display: inline-flex; align-items: center; justify-content: center;">«</button>
                                <button type="button" class="btn-range-cal-nav" onclick="AamsCalendar.rangeNav('${rangeId}', 'T', 'prevMonth')" title="${rangeLocale.prevMonthTitle}" style="font-size: 20px !important; font-weight: 900 !important; width: 28px !important; height: 28px !important; min-width: 28px !important; line-height: 1 !important; color: #2563eb; background: none; border: none; cursor: pointer; padding: 0 3px; display: inline-flex; align-items: center; justify-content: center;">‹</button>
                                <span class="range-cal-title" id="title_to_${rangeId}"></span>
                                <button type="button" class="btn-range-cal-nav" onclick="AamsCalendar.rangeNav('${rangeId}', 'T', 'nextMonth')" title="${rangeLocale.nextMonthTitle}" style="font-size: 20px !important; font-weight: 900 !important; width: 28px !important; height: 28px !important; min-width: 28px !important; line-height: 1 !important; color: #2563eb; background: none; border: none; cursor: pointer; padding: 0 3px; display: inline-flex; align-items: center; justify-content: center;">›</button>
                                <button type="button" class="btn-range-cal-nav" onclick="AamsCalendar.rangeNav('${rangeId}', 'T', 'nextYear')" title="${rangeLocale.nextYearTitle}" style="font-size: 20px !important; font-weight: 900 !important; width: 28px !important; height: 28px !important; min-width: 28px !important; line-height: 1 !important; color: #2563eb; background: none; border: none; cursor: pointer; padding: 0 3px; display: inline-flex; align-items: center; justify-content: center;">»</button>
                            </div>
                            <button type="button" class="range-cal-btn-today" style="${todayButtonStyle(fromEl)}" onclick="AamsCalendar.rangeToday('${rangeId}', 'T')">${rangeLocale.todayLabel}</button>
                        </div>
                        <div class="range-cal-months-bar">
                            <div class="range-cal-months-grid" id="months_to_${rangeId}"></div>
                        </div>
                        <div class="range-cal-weekdays">
                            ${rangeWeekdayHtml}
                        </div>
                        <div class="range-cal-days-grid" id="days_to_${rangeId}"></div>
                    </div>
                </div>
            `;

            wrapper.appendChild(popover);
        },

        renderRange: function(rangeId) {
            const inst = this.rangeInstances[rangeId];
            if (!inst) return;

            // Render Left Calendar (From)
            this.renderSinglePane(rangeId, 'F', inst.calYearF, inst.calMonthF, inst.curFYmd);

            // Render Right Calendar (To)
            this.renderSinglePane(rangeId, 'T', inst.calYearT, inst.calMonthT, inst.curTYmd);
        },

        renderSinglePane: function(rangeId, side, year, month, selectedYmd) {
            const inst = this.rangeInstances[rangeId];
            const suffix = side === 'F' ? '_from_' + rangeId : '_to_' + rangeId;

            const rangePaneLocale = getCalendarLocale(resolveNationCd(inst && (inst.pane || this.getElement(inst.fromInputId, inst.pane))));

            // Title
            const titleEl = (inst && inst.pane && inst.pane.querySelector('#title' + suffix)) || document.getElementById('title' + suffix);
            if (titleEl) {
                titleEl.textContent = rangePaneLocale.formatYearMonthTitle(year, month);
            }

            // Months Bar (01월 ~ 12월)
            const monthsEl = (inst && inst.pane && inst.pane.querySelector('#months' + suffix)) || document.getElementById('months' + suffix);
            if (monthsEl) {
                monthsEl.innerHTML = '';
                for (let m = 0; m < 12; m++) {
                    const mSpan = document.createElement('span');
                    mSpan.className = 'range-cal-month-item' + (m === month ? ' active' : '');
                    mSpan.textContent = rangePaneLocale.formatMonthCell(m, true);
                    mSpan.onclick = function(e) {
                        e.stopPropagation();
                        AamsCalendar.rangeSelectMonth(rangeId, side, m);
                    };
                    monthsEl.appendChild(mSpan);
                }
            }

            // Days Grid (42 cells: 6 weeks x 7 days)
            const daysEl = (inst && inst.pane && inst.pane.querySelector('#days' + suffix)) || document.getElementById('days' + suffix);
            if (daysEl) {
                daysEl.innerHTML = '';

                const firstDay = new Date(year, month, 1);
                let startDayOfWeek = firstDay.getDay(); // 0(일) ~ 6(토)
                const daysInMonth = new Date(year, month + 1, 0).getDate();
                const daysInPrevMonth = new Date(year, month, 0).getDate();

                const normalizedSelectedYmd = normalizeHolidayYmd(selectedYmd);

                // Prev month days
                for (let i = startDayOfWeek - 1; i >= 0; i--) {
                    const prevDay = daysInPrevMonth - i;
                    const cellDate = new Date(year, month - 1, prevDay);
                    const ymdStr = this.formatDate(cellDate.getFullYear(), cellDate.getMonth() + 1, cellDate.getDate(), '.');
                    const isSel = normalizedSelectedYmd !== '' && normalizeHolidayYmd(ymdStr) === normalizedSelectedYmd;
                    daysEl.appendChild(this.createRangeDayCell(rangeId, side, prevDay, ymdStr, true, isSel));
                }

                // Current month days
                for (let d = 1; d <= daysInMonth; d++) {
                    const ymdStr = this.formatDate(year, month + 1, d, '.');
                    const dow = new Date(year, month, d).getDay();
                    const isSel = normalizedSelectedYmd !== '' && normalizeHolidayYmd(ymdStr) === normalizedSelectedYmd;
                    daysEl.appendChild(this.createRangeDayCell(rangeId, side, d, ymdStr, false, isSel, dow));
                }

                // Next month days to fill 42 cells (or 35)
                const totalRendered = startDayOfWeek + daysInMonth;
                const nextDaysNeeded = totalRendered > 35 ? (42 - totalRendered) : (35 - totalRendered);
                for (let n = 1; n <= nextDaysNeeded; n++) {
                    const cellDate = new Date(year, month + 1, n);
                    const ymdStr = this.formatDate(cellDate.getFullYear(), cellDate.getMonth() + 1, cellDate.getDate(), '.');
                    const isSel = normalizedSelectedYmd !== '' && normalizeHolidayYmd(ymdStr) === normalizedSelectedYmd;
                    daysEl.appendChild(this.createRangeDayCell(rangeId, side, n, ymdStr, true, isSel));
                }
            }
        },

        createRangeDayCell: function(rangeId, side, dayNum, ymdStr, isOtherMonth, isSelected, dayOfWeek) {
            const cell = document.createElement('div');
            cell.className = 'range-cal-day-cell' + (isOtherMonth ? ' other-month' : '') + (isSelected ? ' selected' : '');
            cell.textContent = dayNum;

            const inst = this.rangeInstances[rangeId];
            const isHoliday = isHolidayDate(inst && inst.nationCd, ymdStr);

            if (!isOtherMonth) {
                if (dayOfWeek === 0 || isHoliday) {
                    cell.style.color = '#ef4444'; // 일요일 및 휴무일 빨강
                    if (isHoliday) cell.title = getCalendarLocale(inst.nationCd).holidayTitle;
                }
                else if (dayOfWeek === 6) cell.style.color = '#2563eb'; // 토요일 파랑
                else cell.style.color = '#1e293b';
            }

            // Click: change date on this side
            cell.onclick = function(e) {
                e.stopPropagation();
                AamsCalendar.rangeSelectDate(rangeId, side, ymdStr);
            };

            // Double Click: confirm and choose both dates, trigger search & close
            cell.ondblclick = function(e) {
                e.stopPropagation();
                AamsCalendar.rangeSelectDate(rangeId, side, ymdStr);
                AamsCalendar.confirmRange(rangeId);
            };

            return cell;
        },

        rangeSelectDate: function(rangeId, side, ymdStr) {
            const inst = this.rangeInstances[rangeId];
            if (!inst) return;

            const fromEl = this.getElement(inst.fromInputId, inst.pane);
            const toEl = this.getElement(inst.toInputId, inst.pane);

            if (side === 'F') {
                inst.curFYmd = ymdStr;
                if (fromEl) fromEl.value = normalizeDateInput(ymdStr);
                // If From is after To, adjust To as well
                if (inst.curFYmd > inst.curTYmd) {
                    inst.curTYmd = ymdStr;
                    if (toEl) toEl.value = normalizeDateInput(ymdStr);
                }
            } else {
                inst.curTYmd = ymdStr;
                if (toEl) toEl.value = normalizeDateInput(ymdStr);
                // If To is before From, adjust From as well
                if (inst.curTYmd < inst.curFYmd) {
                    inst.curFYmd = ymdStr;
                    if (fromEl) fromEl.value = normalizeDateInput(ymdStr);
                }
            }

            this.renderRange(rangeId);
        },

        confirmRange: function(rangeId) {
            const inst = this.rangeInstances[rangeId];
            if (!inst) return;
            const fromEl = this.getElement(inst.fromInputId, inst.pane);
            const toEl = this.getElement(inst.toInputId, inst.pane);
            inst.backupFYmd = inst.curFYmd;
            inst.backupTYmd = inst.curTYmd;
            this.closeRange(rangeId);
            if (fromEl) fromEl.dispatchEvent(new Event('change', { bubbles: true }));
            if (toEl) toEl.dispatchEvent(new Event('change', { bubbles: true }));
            if (typeof inst.onSelect === 'function') {
                inst.onSelect(inst.curFYmd, inst.curTYmd);
            }
        },

        // Navigation for single side
        rangeNav: function(rangeId, side, action) {
            const inst = this.rangeInstances[rangeId];
            if (!inst) return;

            let year = side === 'F' ? inst.calYearF : inst.calYearT;
            let month = side === 'F' ? inst.calMonthF : inst.calMonthT;

            switch (action) {
                case 'prevYear': year--; break;
                case 'nextYear': year++; break;
                case 'prevMonth':
                    month--;
                    if (month < 0) { month = 11; year--; }
                    break;
                case 'nextMonth':
                    month++;
                    if (month > 11) { month = 0; year++; }
                    break;
            }

            if (side === 'F') {
                inst.calYearF = year;
                inst.calMonthF = month;
            } else {
                inst.calYearT = year;
                inst.calMonthT = month;
            }

            this.renderRange(rangeId);
        },

        rangeSelectMonth: function(rangeId, side, m) {
            const inst = this.rangeInstances[rangeId];
            if (!inst) return;
            if (side === 'F') inst.calMonthF = m;
            else inst.calMonthT = m;
            this.renderRange(rangeId);
        },

        rangeToday: function(rangeId, side) {
            const inst = this.rangeInstances[rangeId];
            if (!inst) return;
            const today = new Date();
            const todayStr = this.formatDate(today.getFullYear(), today.getMonth() + 1, today.getDate(), '.');

            if (side === 'F') {
                inst.calYearF = today.getFullYear();
                inst.calMonthF = today.getMonth();
                this.rangeSelectDate(rangeId, 'F', todayStr);
            } else {
                inst.calYearT = today.getFullYear();
                inst.calMonthT = today.getMonth();
                this.rangeSelectDate(rangeId, 'T', todayStr);
            }
        },

        // Middle button 1: Close / Stop without revert
        closeRange: function(rangeId) {
            const inst = this.rangeInstances[rangeId];
            if (!inst) return;
            const popover = (inst.pane && inst.pane.querySelector('#' + inst.popoverId)) || document.getElementById(inst.popoverId);
            if (popover) popover.style.display = 'none';
        },

        // Middle button 1: 중지하고 나가기 / 취소 (■ 버튼) - 기존 값으로 되돌리고 닫기
        cancelRange: function(rangeId) {
            const inst = this.rangeInstances[rangeId];
            if (!inst) return;

            const fromEl = this.getElement(inst.fromInputId, inst.pane);
            const toEl = this.getElement(inst.toInputId, inst.pane);

            // 기존 백업 값으로 복원
            const revertF = inst.backupFYmd || inst.curFYmd;
            const revertT = inst.backupTYmd || inst.curTYmd;

            inst.curFYmd = revertF;
            inst.curTYmd = revertT;

            if (fromEl) fromEl.value = revertF;
            if (toEl) toEl.value = revertT;

            const parsedF = this.parseDateStr(revertF);
            inst.calYearF = parsedF.year;
            inst.calMonthF = parsedF.month;

            const parsedT = this.parseDateStr(revertT);
            inst.calYearT = parsedT.year;
            inst.calMonthT = parsedT.month;

            this.renderRange(rangeId);

            const popover = (inst.pane && inst.pane.querySelector('#' + inst.popoverId)) || document.getElementById(inst.popoverId);
            if (popover) popover.style.display = 'none';
        },

        toggleRange: function(rangeId, e) {
            const evt = e || (typeof window !== 'undefined' ? window.event : null);
            let triggerEl = null;
            if (evt && evt.target) {
                triggerEl = evt.target.closest ? (evt.target.closest('button') || evt.target.closest('input')) : evt.target;
                if (triggerEl && (triggerEl.disabled || triggerEl.classList.contains('disabled') || triggerEl.classList.contains('filter-disabled'))) {
                    return;
                }
            }

            if (evt && typeof evt.stopPropagation === 'function') {
                evt.stopPropagation();
            }

            const wrapper = triggerEl && triggerEl.closest ? triggerEl.closest('.range-calendar-wrapper') : null;
            const targetPane = triggerEl && triggerEl.closest ? (triggerEl.closest('.tab-pane') || triggerEl.closest('.view-container')) : null;

            let inst = this.rangeInstances[rangeId];
            let popover = wrapper ? wrapper.querySelector('.range-calendar-popover') : null;

            // 인스턴스가 없거나 현재 DOM에 popover가 없거나 pane이 변경된 경우 재초기화
            if (!inst || !popover || (targetPane && inst.pane !== targetPane)) {
                const parts = rangeId.split('_');
                if (parts.length === 2) {
                    this.initRange(parts[0], parts[1], { pane: targetPane });
                    inst = this.rangeInstances[rangeId];
                }
            }
            if (!inst) return;

            if (!popover) {
                popover = (inst.pane && inst.pane.querySelector('#' + inst.popoverId))
                       || (wrapper ? wrapper.querySelector('.range-calendar-popover') : null)
                       || document.getElementById(inst.popoverId);
            }
            if (!popover) {
                this.buildRangeDOM(rangeId);
                this.renderRange(rangeId);
                popover = (inst.pane && inst.pane.querySelector('#' + inst.popoverId))
                       || (wrapper ? wrapper.querySelector('.range-calendar-popover') : null)
                       || document.getElementById(inst.popoverId);
            }
            if (!popover) return;

            if (popover.style.display === 'none' || popover.style.display === '') {
                // Sync current input values into cal and backup
                const fromEl = (wrapper ? wrapper.querySelector("input[id*='FYmd'], input[name='fYmd']") : null) || this.getElement(inst.fromInputId, inst.pane);
                const toEl = (wrapper ? wrapper.querySelector("input[id*='TYmd'], input[name='tYmd']") : null) || this.getElement(inst.toInputId, inst.pane);
                if (fromEl && fromEl.value) {
                    inst.curFYmd = fromEl.value.replace(/-/g, '.');
                    const parsed = this.parseDateStr(inst.curFYmd);
                    inst.calYearF = parsed.year;
                    inst.calMonthF = parsed.month;
                }
                if (toEl && toEl.value) {
                    inst.curTYmd = toEl.value.replace(/-/g, '.');
                    const parsed = this.parseDateStr(inst.curTYmd);
                    inst.calYearT = parsed.year;
                    inst.calMonthT = parsed.month;
                }
                // 팝오버 열리는 시점의 원래 값 백업
                inst.backupFYmd = inst.curFYmd;
                inst.backupTYmd = inst.curTYmd;

                inst.nationCd = resolveNationCd(inst.pane || targetPane || triggerEl);
                this.renderRange(rangeId);
                popover.style.display = 'block';
                const selfRangeCal = this;
                loadHolidays(inst.nationCd, function() {
                    if (popover && popover.style.display === 'block') {
                        selfRangeCal.renderRange(rangeId);
                    }
                });

                // 모바일/좁은 화면에서 팝오버가 화면 우측을 벗어나지 않도록 자동 보정
                try {
                    popover.style.left = '0';
                    const rect = popover.getBoundingClientRect();
                    if (rect.right > (window.innerWidth - 8)) {
                        const overflow = rect.right - (window.innerWidth - 8);
                        popover.style.left = (-overflow) + 'px';
                    }
                } catch(e) {}
            } else {
                // 열려있는 상태에서 다시 호출 시 원래 값으로 되돌리고 닫음
                this.cancelRange(rangeId);
            }
        },

        // Middle button 2: 좌측 달력 날짜 기준으로 당일 조회 (↦)
        syncFrom: function(rangeId) {
            const inst = this.rangeInstances[rangeId];
            if (!inst) return;
            const date = inst.curFYmd;
            const fromEl = this.getElement(inst.fromInputId, inst.pane);
            const toEl = this.getElement(inst.toInputId, inst.pane);

            if (fromEl) fromEl.value = date;
            if (toEl) toEl.value = date;
            inst.curTYmd = date;

            // 확정되었으므로 백업값 갱신
            inst.backupFYmd = date;
            inst.backupTYmd = date;

            this.closeRange(rangeId);
            if (fromEl) fromEl.dispatchEvent(new Event('change', { bubbles: true }));
            if (toEl) toEl.dispatchEvent(new Event('change', { bubbles: true }));
            if (typeof inst.onSelect === 'function') {
                inst.onSelect(date, date);
            }
        },

        // Middle button 3: 우측 달력 날짜 기준으로 당일 조회 (↤)
        syncTo: function(rangeId) {
            const inst = this.rangeInstances[rangeId];
            if (!inst) return;
            const date = inst.curTYmd;
            const fromEl = this.getElement(inst.fromInputId, inst.pane);
            const toEl = this.getElement(inst.toInputId, inst.pane);

            if (fromEl) fromEl.value = date;
            if (toEl) toEl.value = date;
            inst.curFYmd = date;

            // 확정되었으므로 백업값 갱신
            inst.backupFYmd = date;
            inst.backupTYmd = date;

            this.closeRange(rangeId);
            if (fromEl) fromEl.dispatchEvent(new Event('change', { bubbles: true }));
            if (toEl) toEl.dispatchEvent(new Event('change', { bubbles: true }));
            if (typeof inst.onSelect === 'function') {
                inst.onSelect(date, date);
            }
        },

        bindRangeOutsideClick: function(rangeId) {
            const inst = this.rangeInstances[rangeId];
            if (!inst || inst.clickBound) return;

            const self = this;
            document.addEventListener('click', function(e) {
                const currentInst = self.rangeInstances[rangeId];
                if (!currentInst) return;
                const popover = (currentInst.pane && currentInst.pane.querySelector('#' + currentInst.popoverId)) || document.getElementById(currentInst.popoverId);
                const fromEl = self.getElement(currentInst.fromInputId, currentInst.pane);
                const wrapper = popover ? popover.closest('.range-calendar-wrapper') : (fromEl ? fromEl.closest('.range-calendar-wrapper') : null);

                if (popover && popover.style.display === 'block') {
                    if (wrapper && !wrapper.contains(e.target)) {
                        self.cancelRange(rangeId);
                    }
                }
            });

            document.addEventListener('keydown', function(e) {
                if (e.key === 'Escape') {
                    self.cancelRange(rangeId);
                }
            });

            inst.clickBound = true;
        },

        /**
         * Auto initialize all range calendar pairs in DOM (matching fYmd and tYmd)
         */
        autoInitRanges: function(scopeEl) {
            const scope = scopeEl || document;
            const fromInputs = scope.querySelectorAll(".range-calendar-wrapper input[id*='FYmd'], .range-calendar-wrapper input[name='fYmd'], input[name='fYmd'], input[id*='FYmd'], input[id*='fromYmd']");
            fromInputs.forEach(fromInput => {
                const wrapper = fromInput.closest('.range-calendar-wrapper') || fromInput.closest('.filter-item') || fromInput.parentElement;
                if (!wrapper) return;
                const toInput = wrapper.querySelector("input[name='tYmd'], input[id*='TYmd'], input[id*='toYmd'], .range-calendar-input:last-of-type");
                if (toInput && fromInput.id && toInput.id) {
                    const rangeId = fromInput.id + "_" + toInput.id;
                    const hasPopover = wrapper.querySelector('.range-calendar-popover');
                    const curPane = (scope.closest && scope.closest('.tab-pane')) ? scope.closest('.tab-pane') : (fromInput.closest ? fromInput.closest('.tab-pane') : null);
                    if (!AamsCalendar.rangeInstances[rangeId] || !hasPopover) {
                        AamsCalendar.initRange(fromInput.id, toInput.id, {
                            pane: curPane
                        });
                    }
                }
            });
        },

        /**
         * Standalone / Grid-cell DatePicker Popup (p_dd_ buttons)
         * @param {Object} options
         *   - anchorEl: DOM element (cell or button) to position the popup next to
         *   - initialYmd: initial date string (e.g. '2026.09.09' or '20260909' or '2026-09-09')
         *   - onSelect: function(formattedYmd, rawYmd, dotYmd)
         *   - format: 'dot' ('YYYY.MM.DD') | 'dash' ('YYYY-MM-DD') | 'raw' ('YYYYMMDD')
         */
        pickDate: function(initialYmd, onSelect, anchorEl, options) {
            let opts = {};
            if (options && typeof options === 'object') {
                opts = Object.assign({}, options);
            }
            opts.initialYmd = initialYmd;
            opts.onSelect = onSelect;
            opts.anchorEl = anchorEl || (typeof window !== 'undefined' && window.event ? (window.event.target || window.event.srcElement) : document.body);
            this.openDatePicker(opts);
        },

        openGridCell: function(anchorEl, options) {
            this.openDatePicker({ ...options, anchorEl });
        },

        openDatePicker: function(options) {
            options = options || {};
            const anchorEl = options.anchorEl;
            if (!anchorEl) return;

            if (anchorEl.closest && !anchorEl.closest('.filter-bar')
                && window.AamsPastDateLock
                && typeof window.AamsPastDateLock.isPaneLocked === 'function'
                && window.AamsPastDateLock.isPaneLocked(anchorEl)) {
                return;
            }

            const existing = document.getElementById("aams_grid_datepicker_popover");
            if (existing) existing.remove();

            let calYear = new Date().getFullYear();
            let calMonth = new Date().getMonth();
            let selectedYmd = options.initialYmd || "";

            const cleanYmd = String(selectedYmd).replace(/\D/g, "");
            if (cleanYmd.length >= 8) {
                calYear = parseInt(cleanYmd.substring(0, 4), 10);
                calMonth = parseInt(cleanYmd.substring(4, 6), 10) - 1;
            }

            const popover = document.createElement("div");
            popover.id = "aams_grid_datepicker_popover";
            popover.className = "calendar-popover aams-grid-datepicker";
            popover.style.cssText = "position: fixed; z-index: 10000; background: #ffffff; border: 1px solid #708090; box-shadow: 0 4px 15px rgba(0,0,0,0.25); width: 235px; padding: 4px; font-family: '맑은 고딕', sans-serif; border-radius: 4px;";

            const rect = anchorEl.getBoundingClientRect();
            let top = rect.bottom + 4;
            let left = rect.left;
            if (top + 260 > window.innerHeight) {
                top = Math.max(10, rect.top - 265);
            }
            if (left + 240 > window.innerWidth) {
                left = Math.max(10, window.innerWidth - 245);
            }
            popover.style.top = top + "px";
            popover.style.left = left + "px";

            function renderPicker() {
                const pickerLocale = getCalendarLocale(gridNationCd);
                const pickerWeekdayColors = ['#ef4444', '#334155', '#334155', '#334155', '#334155', '#334155', '#2563eb'];
                const pickerWeekdayHtml = pickerLocale.weekdays.map(function(w, idx) {
                    return `<span style="color: ${pickerWeekdayColors[idx]};">${w}</span>`;
                }).join('');

                popover.innerHTML = `
                    <div style="display: flex; align-items: center; justify-content: space-between; padding: 4px 2px; border-bottom: 1px solid #e2e8f0; font-size: 13px;">
                        <div style="display: flex; align-items: center; gap: 3px;">
                            <button type="button" class="btn-picker-nav prev-year" title="${pickerLocale.prevYearTitle}" style="background: none; border: none; cursor: pointer; color: #2563eb; font-weight: 800; font-size: 16px; padding: 0 4px; min-width: 22px; height: 24px; display: inline-flex; align-items: center; justify-content: center; line-height: 1;">«</button>
                            <button type="button" class="btn-picker-nav prev-month" title="${pickerLocale.prevMonthTitle}" style="background: none; border: none; cursor: pointer; color: #2563eb; font-weight: 800; font-size: 16px; padding: 0 4px; min-width: 22px; height: 24px; display: inline-flex; align-items: center; justify-content: center; line-height: 1;">‹</button>
                            <span style="font-weight: 700; font-size: 13px; color: #1e293b; margin: 0 4px;">${pickerLocale.formatYearMonthTitle(calYear, calMonth)}</span>
                            <button type="button" class="btn-picker-nav next-month" title="${pickerLocale.nextMonthTitle}" style="background: none; border: none; cursor: pointer; color: #2563eb; font-weight: 800; font-size: 16px; padding: 0 4px; min-width: 22px; height: 24px; display: inline-flex; align-items: center; justify-content: center; line-height: 1;">›</button>
                            <button type="button" class="btn-picker-nav next-year" title="${pickerLocale.nextYearTitle}" style="background: none; border: none; cursor: pointer; color: #2563eb; font-weight: 800; font-size: 16px; padding: 0 4px; min-width: 22px; height: 24px; display: inline-flex; align-items: center; justify-content: center; line-height: 1;">»</button>
                        </div>
                        <button type="button" class="btn-picker-today" style="background: #ffffff; ${todayButtonStyle(anchorEl)} font-weight: bold; padding: 1px 7px; font-size: 11px; cursor: pointer; border-radius: 2px;">${pickerLocale.todayLabel}</button>
                    </div>
                    <div style="background-color: #3b4859; color: #ffffff; padding: 4px 3px; margin: 3px 0;">
                        <div class="picker-months" style="display: grid; grid-template-columns: repeat(6, 1fr); gap: 2px; text-align: center; font-size: 11px;"></div>
                    </div>
                    <div style="display: grid; grid-template-columns: repeat(7, 1fr); text-align: center; font-weight: 600; font-size: 12px; padding: 3px 0; background: #fafafa;">
                        ${pickerWeekdayHtml}
                    </div>
                    <div class="picker-days" style="display: grid; grid-template-columns: repeat(7, 1fr); gap: 1px; text-align: center; font-size: 12px; padding: 2px 0;"></div>
                `;

                popover.querySelector(".prev-year").onclick = (e) => { e.stopPropagation(); calYear--; renderPicker(); };
                popover.querySelector(".next-year").onclick = (e) => { e.stopPropagation(); calYear++; renderPicker(); };
                popover.querySelector(".prev-month").onclick = (e) => {
                    e.stopPropagation();
                    calMonth--;
                    if (calMonth < 0) { calMonth = 11; calYear--; }
                    renderPicker();
                };
                popover.querySelector(".next-month").onclick = (e) => {
                    e.stopPropagation();
                    calMonth++;
                    if (calMonth > 11) { calMonth = 0; calYear++; }
                    renderPicker();
                };
                popover.querySelector(".btn-picker-today").onclick = (e) => {
                    e.stopPropagation();
                    const now = new Date();
                    const y = now.getFullYear();
                    const m = String(now.getMonth() + 1).padStart(2, '0');
                    const d = String(now.getDate()).padStart(2, '0');
                    returnSelected(`${y}${m}${d}`, `${y}.${m}.${d}`, `${y}-${m}-${d}`);
                };

                const monthsContainer = popover.querySelector(".picker-months");
                for (let m = 0; m < 12; m++) {
                    const mSpan = document.createElement("span");
                    mSpan.textContent = pickerLocale.formatMonthCell(m, true);
                    mSpan.style.cursor = "pointer";
                    mSpan.style.padding = "1px 0";
                    if (m === calMonth) {
                        mSpan.style.color = "#ffff00";
                        mSpan.style.fontWeight = "bold";
                        mSpan.style.textDecoration = "underline";
                    } else {
                        mSpan.style.color = "#e2e8f0";
                    }
                    mSpan.onclick = (e) => { e.stopPropagation(); calMonth = m; renderPicker(); };
                    monthsContainer.appendChild(mSpan);
                }

                const daysContainer = popover.querySelector(".picker-days");
                const firstDayOfWeek = new Date(calYear, calMonth, 1).getDay();
                const prevMonthLastDate = new Date(calYear, calMonth, 0).getDate();
                const currentMonthLastDate = new Date(calYear, calMonth + 1, 0).getDate();

                for (let i = firstDayOfWeek - 1; i >= 0; i--) {
                    const day = prevMonthLastDate - i;
                    const prevM = (calMonth - 1 < 0) ? 11 : calMonth - 1;
                    const prevY = (calMonth - 1 < 0) ? calYear - 1 : calYear;
                    daysContainer.appendChild(createDayBtn(prevY, prevM, day, false));
                }

                for (let d = 1; d <= currentMonthLastDate; d++) {
                    daysContainer.appendChild(createDayBtn(calYear, calMonth, d, true));
                }

                const renderedCount = daysContainer.children.length;
                for (let i = 1; i <= 42 - renderedCount; i++) {
                    const nextM = (calMonth + 1 > 11) ? 0 : calMonth + 1;
                    const nextY = (calMonth + 1 > 11) ? calYear + 1 : calYear;
                    daysContainer.appendChild(createDayBtn(nextY, nextM, i, false));
                }
            }

            function createDayBtn(y, m, d, isCurrentMonth) {
                const btn = document.createElement("button");
                btn.type = "button";
                btn.textContent = String(d);
                btn.style.cssText = "background: none; border: none; padding: 3px 0; cursor: pointer; border-radius: 2px; font-size: 12px; width: 100%;";

                const dayOfWeek = new Date(y, m, d).getDay();
                const rawYmd = `${y}${String(m + 1).padStart(2, '0')}${String(d).padStart(2, '0')}`;
                const isHoliday = isCurrentMonth && isHolidayDate(gridNationCd, rawYmd);
                if (!isCurrentMonth) {
                    btn.style.color = "#94a3b8";
                } else if (dayOfWeek === 0 || isHoliday) {
                    btn.style.color = "#ef4444";
                    if (isHoliday) btn.title = getCalendarLocale(gridNationCd).holidayTitle;
                } else if (dayOfWeek === 6) {
                    btn.style.color = "#2563eb";
                } else {
                    btn.style.color = "#1e293b";
                }

                if (cleanYmd && rawYmd === cleanYmd) {
                    btn.style.backgroundColor = "#bfdbfe";
                    btn.style.fontWeight = "bold";
                    btn.style.fontSize = "14px";
                }

                btn.onmouseover = () => { if (btn.style.backgroundColor !== "rgb(191, 219, 254)") btn.style.backgroundColor = "#f1f5f9"; };
                btn.onmouseout = () => { if (btn.style.backgroundColor !== "rgb(191, 219, 254)") btn.style.backgroundColor = "transparent"; };

                btn.onclick = (e) => {
                    e.stopPropagation();
                    const dotYmd = `${y}.${String(m + 1).padStart(2, '0')}.${String(d).padStart(2, '0')}`;
                    const dashYmd = `${y}-${String(m + 1).padStart(2, '0')}-${String(d).padStart(2, '0')}`;
                    returnSelected(rawYmd, dotYmd, dashYmd);
                };
                return btn;
            }

            function returnSelected(rawYmd, dotYmd, dashYmd) {
                closePicker();
                if (typeof options.onSelect === 'function') {
                    const fmt = options.format || (options.initialYmd && options.initialYmd.includes('.') ? 'dot' : (options.initialYmd && options.initialYmd.includes('-') ? 'dash' : 'raw'));
                    if (fmt === 'dot') options.onSelect(dotYmd, rawYmd, dashYmd);
                    else if (fmt === 'dash') options.onSelect(dashYmd, rawYmd, dotYmd);
                    else options.onSelect(rawYmd, dotYmd, dashYmd);
                }
            }

            function closePicker() {
                if (popover && popover.parentElement) {
                    popover.remove();
                }
                document.removeEventListener("click", onDocClick, true);
            }

            function onDocClick(e) {
                if (!popover.contains(e.target) && e.target !== anchorEl && !anchorEl.contains(e.target)) {
                    closePicker();
                }
            }

            const gridNationCd = resolveNationCd(anchorEl);
            document.body.appendChild(popover);
            renderPicker();
            loadHolidays(gridNationCd, function() {
                if (popover && popover.parentElement) {
                    renderPicker();
                }
            });
            setTimeout(() => {
                document.addEventListener("click", onDocClick, true);
            }, 50);
        }
    };

    if (typeof document !== 'undefined') {
        if (document.readyState === 'loading') {
            document.addEventListener('DOMContentLoaded', function() {
                AamsCalendar.autoInitRanges();
            });
        } else {
            setTimeout(function() {
                AamsCalendar.autoInitRanges();
            }, 50);
        }
    }
})();


