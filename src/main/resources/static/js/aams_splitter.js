/**
 * ==========================================================================
 * AAMS Interactive Splitter Module
 * File: aams_splitter.js
 * Description: Draggable resizer gutters for .layout-split-h and .layout-split-v
 *              Maintains default 60:40 ratio with user localStorage persistence
 * ==========================================================================
 */

(function (global) {
    'use strict';

    const AamsSplitter = {
        DEFAULT_RATIO_H: 60, // 60% Left : 40% Right
        DEFAULT_RATIO_V: 60, // 60% Top : 40% Bottom
        MIN_PANEL_PERCENT: 15,
        MAX_PANEL_PERCENT: 85,
        MIN_PANEL_PX: 200,

        /**
         * 드래그 조절 중 iframe(ReportViewer 등)이 마우스 이벤트를 가로채지 못하도록 차단
         */
        disableIframePointerEvents: function () {
            document.body.classList.add('is-splitter-resizing');
            const iframes = document.querySelectorAll('iframe');
            iframes.forEach(iframe => {
                iframe.dataset.origPointerEvents = iframe.style.pointerEvents || '';
                iframe.style.pointerEvents = 'none';
            });
        },

        /**
         * 드래그 종료 후 iframe 마우스 이벤트 복원
         */
        enableIframePointerEvents: function () {
            document.body.classList.remove('is-splitter-resizing');
            const iframes = document.querySelectorAll('iframe');
            iframes.forEach(iframe => {
                if (iframe.dataset.origPointerEvents !== undefined) {
                    iframe.style.pointerEvents = iframe.dataset.origPointerEvents;
                    delete iframe.dataset.origPointerEvents;
                } else {
                    iframe.style.pointerEvents = '';
                }
            });
        },

        /**
         * Initialize all split layouts inside a given container (or document)
         * @param {HTMLElement|Document} rootEl Root DOM element to search within
         */
        init: function (rootEl) {
            const root = rootEl || document;

            // 1. Initialize Horizontal Splits (.layout-split-h)
            const hSplits = root.querySelectorAll ? root.querySelectorAll('.layout-split-h') : [];
            hSplits.forEach(container => this.setupHorizontal(container));

            // 2. Initialize Vertical Splits (.layout-split-v)
            const vSplits = root.querySelectorAll ? root.querySelectorAll('.layout-split-v') : [];
            vSplits.forEach(container => this.setupVertical(container));
        },

        /**
         * Resolve unique storage key for a split container (by screen/tab ID)
         */
        getStorageKey: function (container) {
            if (container.dataset.splitKey) return 'aams_split_' + container.dataset.splitKey;

            const tabPane = container.closest('.tab-pane');
            if (tabPane && tabPane.id) {
                return 'aams_split_' + tabPane.id.replace('tab-pane-', '');
            }

            const viewContainer = container.closest('.view-container') || container;
            if (viewContainer.id) {
                return 'aams_split_' + viewContainer.id;
            }

            const match = viewContainer.className.match(/([a-zA-Z0-9_-]+-container)/);
            if (match) {
                return 'aams_split_' + match[1];
            }

            return 'aams_split_default';
        },

        /**
         * Parse custom default ratio from container (e.g. data-default-ratio="40:60")
         */
        getDefaultRatio: function (container, isVertical) {
            const defaultAttr = container.dataset.defaultRatio;
            if (defaultAttr && defaultAttr.includes(':')) {
                const parts = defaultAttr.split(':');
                const parsed = parseFloat(parts[0]);
                if (!isNaN(parsed) && parsed > 5 && parsed < 95) {
                    return parsed;
                }
            }
            return isVertical ? this.DEFAULT_RATIO_V : this.DEFAULT_RATIO_H;
        },

        /**
         * Trigger Tabulator Grid Redraw inside elements
         */
        redrawGrids: function (container) {
            if (!container) return;
            const tabulatorEls = container.querySelectorAll('.tabulator');
            tabulatorEls.forEach(el => {
                if (el.tabulator && typeof el.tabulator.redraw === 'function') {
                    el.tabulator.redraw();
                }
            });
        },

        setupHorizontal(container) {
            this.setup(container, false);
        },

        setupVertical(container) {
            this.setup(container, true);
        },

        // A PB object group is normally one flex pane. Its children move with it,
        // including nested splitters. Independently positioned controls keep their gaps.
        dragObjects(container, side) {
            const names = (container.dataset[side + 'DragObject'] ||
                container.getAttribute(side + 'dragobject') || '').toLowerCase().split(';')
                .map(name => name.trim()).filter(Boolean);
            if (!names.length) return [];
            const objects = [...container.querySelectorAll('[data-pb-object], [id], [name]')];
            return names.map(name => objects.find(el =>
                [el.dataset.pbObject, el.id, el.getAttribute('name')].some(key => key?.toLowerCase() === name)
            )).filter(Boolean);
        },

        fixedWidth(container, side, pane, objects) {
            const flag = container.dataset[side + 'MaxSizeFixed'] ?? container.getAttribute(side + 'maxsizefixed');
            if (String(flag).toLowerCase() !== 'true') return 0;
            // u_dw.of_getmax4xpos(): original column/header extent incl. PB allowance.
            // SRD max(x + width) + (processing 148 ? 127 : 240), converted at 7/32 px per PBU.
            // Never measure the stretched fitColumns width as the default.
            const declared = Number(container.dataset[side + 'DwWidth']);
            if (declared > 0) return declared;
            const dw = objects[0] || pane;
            const grid = dw.matches('.tabulator') ? dw : dw.querySelector('.tabulator');
            const table = grid?.tabulator || (grid && global.Tabulator?.findTable?.(grid)?.[0]);
            const columns = table?.getColumns?.() || [];
            const width = columns.filter(col => col.isVisible()).reduce((sum, col) => {
                const def = col.getDefinition();
                return sum + (Number(def.width) || Number(def.minWidth) || col.getWidth());
            }, 0);
            return width ? width + 28 : 0;
        },

        setup(container, vertical) {
            if (container._aamsSplitterInit) return;
            const sides = vertical ? ['top','bottom'] : ['left','right'];
            const [before, after] = sides.map(side => this.dragObjects(container, side));
            const findPane = (selector, objects) => {
                let node = objects[0];
                while (node && node.parentElement !== container) node = node.parentElement;
                return [...container.children].find(el => el.matches(selector)) || node;
            };
            const first = findPane(vertical ? '.pane-top,.top-pane,.split-top-section' :
                '.pane-left,.left-pane,.master-section', before);
            const last = findPane(vertical ? '.pane-bottom,.bottom-pane,.split-bottom-section' :
                '.pane-right,.right-pane,.detail-section', after);
            if (!first || !last || first === last) return;
            container._aamsSplitterInit = true;
            const axis = vertical ? 'v' : 'h';
            const size = vertical ? 'height' : 'width';
            const pos = vertical ? 'top' : 'left';
            const coord = vertical ? 'clientY' : 'clientX';
            const limit = vertical ? 'maxHeight' : 'maxWidth';
            const variable = vertical ? '--top-size' : '--left-size';
            let gutter = container.querySelector(':scope > .split-gutter-' + axis);
            if (!gutter) {
                gutter = document.createElement('div');
                gutter.className = 'split-gutter-' + axis;
                gutter.title = '드래그하여 ' + (vertical ? '상하' : '좌우') + ' 비율 조절 (더블클릭 시 기본 비율로 복원)';
                container.insertBefore(gutter, last);
            }

            const initial = this.getDefaultRatio(container, vertical);
            const fixed = !vertical && sides.some(side =>
                (container.dataset[side+'MaxSizeFixed'] || container.getAttribute(side+'maxsizefixed'))?.toLowerCase() === 'true');
            // Fixed DataWindows keep manual changes only for the lifetime of this tab.
            const key = fixed ? null : this.getStorageKey(container);
            const minPercent = vertical && container.dataset.minTop ? 5 : this.MIN_PANEL_PERCENT;
            const saved = key ? Number(localStorage.getItem(key)) : NaN;
            let ratio = saved >= minPercent && saved <= this.MAX_PANEL_PERCENT ? saved : null;
            let drag = null;
            const extras = [];
            for (const [items, prop] of [[before, size], [after, pos]]) {
                for (const el of items) {
                    if (first.contains(el) || last.contains(el) || getComputedStyle(el).position !== 'absolute') continue;
                    extras.push({el, prop, original:el.style[prop], offset:null});
                }
            }

            const available = () => {
                const css = getComputedStyle(container);
                const padding = vertical ? ['paddingTop','paddingBottom'] : ['paddingLeft','paddingRight'];
                const margins = [first,gutter,last].reduce((sum,el) => {
                    const style = getComputedStyle(el);
                    return sum + (parseFloat(vertical ? style.marginTop : style.marginLeft) || 0)
                        + (parseFloat(vertical ? style.marginBottom : style.marginRight) || 0);
                }, 0);
                const gap = parseFloat(vertical ? css.rowGap : css.columnGap) || 0;
                return (vertical ? container.clientHeight : container.clientWidth) - margins - 2*gap
                    - padding.reduce((sum,p) => sum + parseFloat(css[p]), 0)
                    - gutter.getBoundingClientRect()[size];
            };
            const apply = () => {
                if (global.innerWidth <= 876) {
                    first.style.flex = last.style.flex = first.style[limit] = '';
                    container.style.removeProperty(variable);
                    for (const item of extras) item.el.style[item.prop] = item.original;
                    return;
                }
                const total = available();
                if (total <= 0) return;
                for (const item of extras) {
                    if (item.offset !== null) continue;
                    const rect = item.el.getBoundingClientRect();
                    item.offset = item.prop === size ? rect[size] - first.getBoundingClientRect()[size] :
                        (vertical ? item.el.offsetTop - last.offsetTop : item.el.offsetLeft - last.offsetLeft);
                }
                let basis = (total * (ratio ?? initial) / 100) + 'px';
                if (fixed && ratio === null) {
                    const left = this.fixedWidth(container,'left',first,before);
                    const right = left ? 0 : this.fixedWidth(container,'right',last,after);
                    if (left || right) basis = Math.max(0,Math.min(total,left || total-right)) + 'px';
                }
                const minLast = parseFloat(getComputedStyle(last)[vertical ? 'minHeight' : 'minWidth']) || (vertical ? 120 : 200);
                first.style[limit] = Math.max(0,total-minLast) + 'px';
                first.style.flex = '0 0 ' + basis;
                last.style.flex = '1 1 0px';
                container.style.setProperty(variable, basis);
                for (const {el,prop,offset} of extras) {
                    const value = prop === size ? first.getBoundingClientRect()[size] :
                        (vertical ? last.offsetTop : last.offsetLeft);
                    el.style[prop] = Math.max(0,value + offset) + 'px';
                }
                this.redrawGrids(container);
            };

            apply();
            if (global.ResizeObserver) {
                let previous;
                const observer = new ResizeObserver(() => {
                    const current = (global.innerWidth <= 876 ? 'mobile:' : 'desktop:') + available();
                    if (previous === current) return;
                    previous = current;
                    if (!drag) apply();
                });
                observer.observe(container);
            }
            gutter.addEventListener('dblclick', () => {
                ratio = null;
                if (key) localStorage.removeItem(key);
                apply();
            });
            const finish = () => {
                if (!drag) return;
                drag = null;
                gutter.classList.remove('is-dragging');
                document.body.style.cursor = document.body.style.userSelect = '';
                this.enableIframePointerEvents();
                document.removeEventListener('mousemove', move, true);
                global.removeEventListener('mouseup', finish, true);
                global.removeEventListener('blur', finish);
                if (key && ratio !== null) localStorage.setItem(key, String(ratio));
                apply();
                setTimeout(() => this.redrawGrids(container), 30);
            };
            const move = event => {
                if (!drag) return;
                if (!(event.buttons & 1)) return finish();
                const delta = event[coord] - drag.start;
                const min = Math.max(vertical ? Number(container.dataset.minTop) || 140 : this.MIN_PANEL_PX, drag.total*minPercent/100);
                const max = drag.total - Math.max(vertical ? 120 : this.MIN_PANEL_PX, drag.total*(100-this.MAX_PANEL_PERCENT)/100);
                if (max < min) return;
                const pixels = Math.min(max,Math.max(min,drag.first + delta));
                ratio = Math.round(pixels * 10000 / drag.total) / 100;
                apply();
            };
            gutter.addEventListener('mousedown', event => {
                if (global.innerWidth <= 876 || event.button !== 0) return;
                drag = {start:event[coord], first:first.getBoundingClientRect()[size], total:available()};
                gutter.classList.add('is-dragging');
                document.body.style.cursor = vertical ? 'row-resize' : 'col-resize';
                document.body.style.userSelect = 'none';
                this.disableIframePointerEvents();
                document.addEventListener('mousemove', move, true);
                global.addEventListener('mouseup', finish, true);
                global.addEventListener('blur', finish);
                event.preventDefault();
            });
        }
    };

    global.AamsSplitter = AamsSplitter;
    document.addEventListener('DOMContentLoaded', () => AamsSplitter.init(document));
})(window);