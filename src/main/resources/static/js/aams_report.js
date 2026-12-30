/**
 * ============================================================================
 * AAMS Crownix MRD Report Viewer & Export Module (aams_report.js)
 * ----------------------------------------------------------------------------
 * 파워빌더 u_rd.sru 표준 규격 (ii_zoomRatio = 120%) 및 5종 포맷 내보내기,
 * 모바일 모달 팝업, MDI 탭 반응형 자동 감지 및 스마트 리사이즈 통합 모듈
 * ============================================================================
 */
(function(window) {
    'use strict';

    var AamsReport = {
        DEFAULT_ZOOM: 150,
        PREVIEW_FORMAT: 'html',

        /**
         * 공통 JasperReports 미리보기 URL 생성 (/api/common/jasper/preview)
         * @param {string} reportKey - 리포트 구분자 (예: "ja020k", "ja020k1", "ja010h")
         * @param {Object} [params] - 가변 파라미터 객체
         * @param {Object} [options] - 옵션 { corpGr, zoom, timestamp: true }
         */
        buildJasperPreviewUrl: function(reportKey, params, options) {
            options = options || {};
            var qs = ['reportKey=' + encodeURIComponent(reportKey)];

            var corp = options.corpGr;
            if (!corp && typeof window.resolveCorpGr === 'function') {
                corp = window.resolveCorpGr(options.rootPane);
            }
            if (corp) {
                corp = String(corp).trim();
                if (corp.indexOf(',') !== -1) corp = corp.split(',')[0].trim();
                qs.push('corpGr=' + encodeURIComponent(corp));
            }

            if (this.PREVIEW_FORMAT) {
                qs.push('format=' + encodeURIComponent(this.PREVIEW_FORMAT));
            }

            if (params && typeof params === 'object') {
                Object.keys(params).forEach(function(k) {
                    if (params[k] !== undefined && params[k] !== null) {
                        qs.push(encodeURIComponent(k) + '=' + encodeURIComponent(String(params[k])));
                    }
                });
            }

            if (options.timestamp !== false) {
                qs.push('t=' + new Date().getTime());
            }

            var rawUrl = '/api/common/jasper/preview?' + qs.join('&');
            return this.formatPreviewUrl(rawUrl, options.zoom);
        },

        /**
         * 공통 JasperReports 파일 내보내기 URL 생성 (/api/common/jasper/export)
         * @param {string} reportKey - 리포트 구분자
         * @param {Object} [params] - 가변 파라미터 객체
         * @param {string} [format] - 포맷 (pdf, excel, word, ppt)
         * @param {Object} [options] - 옵션 { corpGr }
         */
        buildJasperExportUrl: function(reportKey, params, format, options) {
            options = options || {};
            var qs = ['reportKey=' + encodeURIComponent(reportKey)];

            var corp = options.corpGr;
            if (!corp && typeof window.resolveCorpGr === 'function') {
                corp = window.resolveCorpGr(options.rootPane);
            }
            if (corp) {
                corp = String(corp).trim();
                if (corp.indexOf(',') !== -1) corp = corp.split(',')[0].trim();
                qs.push('corpGr=' + encodeURIComponent(corp));
            }

            qs.push('format=' + encodeURIComponent(format || 'pdf'));

            if (params && typeof params === 'object') {
                Object.keys(params).forEach(function(k) {
                    if (params[k] !== undefined && params[k] !== null) {
                        qs.push(encodeURIComponent(k) + '=' + encodeURIComponent(String(params[k])));
                    }
                });
            }

            qs.push('t=' + new Date().getTime());
            return '/api/common/jasper/export?' + qs.join('&');
        },

        /**
         * 가변 파라미터 기반 범용 RD 리포트 미리보기 URL 생성
         * @param {string} mrdName - 대상 MRD 파일명 (예: "rd_ja010q.mrd")
         * @param {Object} [params] - 가변 Key-Value 파라미터 객체 { fund_cd: '...', ymd: '...' }
         * @param {Object} [options] - 옵션 { corpGr, downloadName, zoom, timestamp: true }
         * @returns {string} 공통 PREVIEW_FORMAT을 적용한 미리보기 URL
         */
        buildPreviewUrl: function(mrdName, params, options) {
            options = options || {};
            var qs = ['mrdName=' + encodeURIComponent(mrdName)];

            // 회사그룹(corpGr) 단일값 정제 및 중복 방어
            var effectiveCorpGr = options.corpGr;
            if (!effectiveCorpGr && params && typeof params === 'object') {
                effectiveCorpGr = params.corpGr || params.corp_gr;
            }
            if (effectiveCorpGr) {
                effectiveCorpGr = String(effectiveCorpGr).trim();
                if (effectiveCorpGr.indexOf(',') !== -1) {
                    effectiveCorpGr = effectiveCorpGr.split(',')[0].trim();
                }
                if (effectiveCorpGr) {
                    qs.push('corpGr=' + encodeURIComponent(effectiveCorpGr));
                }
            }

            if (options.downloadName) qs.push('downloadName=' + encodeURIComponent(options.downloadName));
            if (options.timestamp !== false) qs.push('t=' + new Date().getTime());

            // PC pane, 새 창, 모바일 모달 모두 HTML 보고서를 기본 미리보기로 사용한다.
            var reqFormat = this.PREVIEW_FORMAT;
            if (reqFormat) qs.push('format=' + encodeURIComponent(reqFormat));

            if (params && typeof params === 'object') {
                for (var k in params) {
                    if (params.hasOwnProperty(k) && params[k] !== undefined && params[k] !== null) {
                        var kLower = k.trim().toLowerCase();
                        if (kLower === 'corpgr' || kLower === 'corp_gr' || kLower === 'format') {
                            continue; // 이미 위에서 단일 corpGr로 추가함
                        }
                        qs.push(encodeURIComponent(k) + '=' + encodeURIComponent(params[k]));
                    }
                }
            }

            var rawUrl = '/api/common/rd/preview?' + qs.join('&');
            return this.formatPreviewUrl(rawUrl, options.zoom);
        },

        /**
         * 가변 파라미터 기반 범용 RD 리포트 파일 내보내기/다운로드 URL 생성
         * @param {string} mrdName - 대상 MRD 파일명 (예: "rd_ja010q.mrd")
         * @param {Object} [params] - 가변 Key-Value 파라미터 객체
         * @param {string} [format] - 포맷 (pdf, excel/xlsx, word/doc, ppt/pptx, hwp)
         * @param {Object} [options] - 옵션 { corpGr, downloadName }
         * @returns {string} 완성된 다운로드 URL
         */
        buildExportUrl: function(mrdName, params, format, options) {
            options = options || {};
            var qs = ['mrdName=' + encodeURIComponent(mrdName)];
            qs.push('format=' + encodeURIComponent(format || 'pdf'));

            // 회사그룹(corpGr) 단일값 정제 및 중복 방어
            var effectiveCorpGr = options.corpGr;
            if (!effectiveCorpGr && params && typeof params === 'object') {
                effectiveCorpGr = params.corpGr || params.corp_gr;
            }
            if (effectiveCorpGr) {
                effectiveCorpGr = String(effectiveCorpGr).trim();
                if (effectiveCorpGr.indexOf(',') !== -1) {
                    effectiveCorpGr = effectiveCorpGr.split(',')[0].trim();
                }
                if (effectiveCorpGr) {
                    qs.push('corpGr=' + encodeURIComponent(effectiveCorpGr));
                }
            }

            if (options.downloadName) qs.push('downloadName=' + encodeURIComponent(options.downloadName));
            qs.push('t=' + new Date().getTime());

            if (params && typeof params === 'object') {
                for (var k in params) {
                    if (params.hasOwnProperty(k) && params[k] !== undefined && params[k] !== null) {
                        var kLower = k.trim().toLowerCase();
                        if (kLower === 'corpgr' || kLower === 'corp_gr') {
                            continue; // 이미 위에서 단일 corpGr로 추가함
                        }
                        qs.push(encodeURIComponent(k) + '=' + encodeURIComponent(params[k]));
                    }
                }
            }

            return '/api/common/rd/export?' + qs.join('&');
        },

        /**
         * 모든 미리보기 URL에 공통 형식을 적용하고 PDF인 경우에만 배율을 부착한다.
         * @param {string} url - 원본 리포트 URL
         * @param {number|string} [zoom] - 지정 확대 배율 (기본값: DEFAULT_ZOOM = 150)
         * @returns {string} 해시 파라미터가 포함된 최종 뷰어 URL
         */
        formatPreviewUrl: function(url, zoom) {
            if (!url || url === 'about:blank') return url || '';
            var cleanUrl = url.split('#')[0];
            var queryIndex = cleanUrl.indexOf('?');
            var baseUrl = queryIndex === -1 ? cleanUrl : cleanUrl.substring(0, queryIndex);
            var query = new URLSearchParams(queryIndex === -1 ? '' : cleanUrl.substring(queryIndex + 1));
            // 화면에서 전달한 형식과 무관하게 PC/모바일/새 창에 동일한 정책을 적용한다.
            Array.from(query.keys()).forEach(function(key) {
                if (key.toLowerCase() === 'format') query.delete(key);
            });
            query.set('format', this.PREVIEW_FORMAT);
            cleanUrl = baseUrl + '?' + query.toString();
            if (/^html?5?$/i.test(this.PREVIEW_FORMAT)) {
                return cleanUrl;
            }
            if (zoom === 'fit' || zoom === 'page-fit' || zoom === 'Fit') {
                return cleanUrl + '#toolbar=1&navpanes=0&view=Fit';
            }
            if (zoom === 'width' || zoom === 'page-width' || zoom === 'FitH') {
                return cleanUrl + '#toolbar=1&navpanes=0&view=FitH';
            }
            var targetZoom = (zoom !== undefined && zoom !== null) ? zoom : this.DEFAULT_ZOOM;
            return cleanUrl + '#toolbar=1&navpanes=0&zoom=' + encodeURIComponent(targetZoom);
        },

        /**
         * 현재 화면 또는 컨테이너의 모바일 뷰 여부 판별 (태블릿-S / 876px 이하 또는 우측 패널 숨김)
         * @param {HTMLElement} [rootPane] - 화면 컨테이너 요소
         * @returns {boolean}
         */
        isMobileView: function(rootPane) {
            var root = rootPane || (window.currentPane || document);
            var right = (root && root.querySelector) ? (root.querySelector('.split-right') || root.querySelector('.report-card') || root.querySelector('.pane-right')) : null;
            if (right && window.getComputedStyle(right).display === 'none') {
                return true;
            }
            var width = (root && root.clientWidth > 0) ? root.clientWidth : window.innerWidth;
            return width <= 876;
        },

        /**
         * 대상 iframe에 리포트 URL 설정 (기본 zoom=120 적용)
         */
        setFrameSrc: function(frameEl, url, zoom) {
            if (!frameEl) return;
            if (!url || url === 'about:blank') {
                frameEl.src = 'about:blank';
                return;
            }
            frameEl.src = this.formatPreviewUrl(url, zoom);
        },

        /**
         * 표준 리포트 뷰어 & 내보내기 & 모바일 모달 일체형 자동 바인딩 엔진
         * @param {HTMLElement} rootPane - 화면의 탭 컨텍스트 엘리먼트 (currentPane / pane)
         * @param {Object} config - 설정 옵션
         * @param {Tabulator} [config.grid] - 연동 그리드 인스턴스 (리사이즈 시 redraw 자동 호출)
         */
        bindViewer: function(rootPane, config) {
            config = config || {};
            var root = rootPane || document;
            var iframe = root.querySelector(config.iframeSelector || '#report-frame, .report-frame');
            var loadingEl = root.querySelector(config.loadingSelector || '#preview-loading, .report-loading');
            var statusEl = root.querySelector(config.statusSelector || '#preview-status, .preview-status');
            var modalEl = root.querySelector(config.modalSelector || (config.modalId ? ('#' + config.modalId) : null) || '.report-modal-backdrop')
                       || document.querySelector(config.modalSelector || (config.modalId ? ('#' + config.modalId) : null) || '.report-modal-backdrop');
            var modalIframe = modalEl ? modalEl.querySelector('iframe') : null;
            var modalLoadingEl = modalEl ? modalEl.querySelector('.report-loading, [id*="loading"]') : null;
            var modalTitleEl = modalEl ? modalEl.querySelector('.modal-title, .report-modal-title') : null;
            var btnOpenNewWindow = root.querySelector('#btnOpenNewWindow, .btn-open-new-window');
            var btnCloseModal = modalEl ? modalEl.querySelector('.btn-close-modal, .btn-close-report-modal, [id*="Close"]') : null;
            
            var selectedData = null;
            var lastLoadedKey = null;

            function resolveMrd(data) {
                if (typeof config.mrdName === 'function') return config.mrdName(data);
                if (config.mrdName) return config.mrdName;
                if (typeof config.reportFile === 'function') return config.reportFile(data);
                return config.reportFile || '';
            }

            function resolveJasperKey(data) {
                if (typeof config.jasperKey === 'function') return config.jasperKey(data);
                if (config.jasperKey) return config.jasperKey;
                if (typeof config.reportKey === 'function') return config.reportKey(data);
                return config.reportKey || '';
            }

            function resolveParams(data) {
                if (typeof config.getParams === 'function') return config.getParams(data);
                if (typeof config.buildParams === 'function') return config.buildParams(data);
                return data || {};
            }

            function resolveCorp() {
                var c = '';
                if (typeof config.getCorpGr === 'function') c = config.getCorpGr(selectedData);
                else if (typeof window.resolveCorpGr === 'function') c = window.resolveCorpGr(root);
                if (c) {
                    c = String(c).trim();
                    if (c.indexOf(',') !== -1) c = c.split(',')[0].trim();
                }
                return c;
            }

            function resolveDataKey(data) {
                if (!data) return '';
                var corp = resolveCorp();
                var ymd = (typeof config.getYmd === 'function') ? config.getYmd() : (typeof window.resolveFilterYmd === 'function' ? window.resolveFilterYmd(root) : '');
                var id = data.fundCd || data.fund_cd || data.id || data.mainKey || data.code || '';
                if (id) {
                    return corp + '_' + ymd + '_' + id;
                }
                try {
                    return corp + '_' + ymd + '_' + JSON.stringify(resolveParams(data));
                } catch (e) {
                    return String(data);
                }
            }

            function showLoading(show) {
                if (loadingEl) loadingEl.style.display = show ? 'block' : 'none';
                if (modalLoadingEl) modalLoadingEl.style.display = show ? 'block' : 'none';
            }

            function updateStatus(text) {
                if (statusEl) statusEl.textContent = text || '';
                if (typeof config.onStatusChange === 'function') config.onStatusChange(selectedData, text);
            }

            function load(data, statusText, isForce) {
                if (!data) {
                    clear();
                    return;
                }
                selectedData = data;
                
                var dataKey = resolveDataKey(data);
                var isAlreadyLoaded = (lastLoadedKey === dataKey) && iframe && iframe.src && iframe.src !== 'about:blank' && !iframe.src.endsWith('about:blank');

                if (statusText) {
                    updateStatus(statusText);
                } else if (typeof config.getStatus === 'function') {
                    updateStatus(config.getStatus(data, resolveParams(data)));
                }
                if (typeof config.getTitle === 'function') {
                    var titleEl = root.querySelector('#preview-header-title, .preview-header-title');
                    if (titleEl) {
                        var titleVal = config.getTitle(data);
                        var iconClass = config.iconClass || 'fa-solid fa-file-invoice';
                        titleEl.innerHTML = '<i class="' + iconClass + '" style="margin-right: 4px;"></i> ' + titleVal;
                    }
                }

                // 이미 동일한 데이터의 리포트가 정상 로드되어 있고 강제 새로고침(isForce)이 아니라면 중복 로드 차단
                if (isAlreadyLoaded && !isForce) {
                    return;
                }
                lastLoadedKey = dataKey;

                if (typeof config.onBeforePreview === 'function') {
                    config.onBeforePreview(data);
                }

                var mrd = resolveMrd(data);
                var jKey = resolveJasperKey(data);
                var params = resolveParams(data);
                var isMobile = AamsReport.isMobileView(root);
                var previewUrl = (typeof config.buildPreviewUrl === 'function')
                    ? config.buildPreviewUrl(data, params)
                    : (jKey ? AamsReport.buildJasperPreviewUrl(jKey, params, {
                        corpGr: resolveCorp(),
                        zoom: config.zoom,
                        isMobile: isMobile,
                        rootPane: root
                    }) : (mrd ? AamsReport.buildPreviewUrl(mrd, params, {
                        corpGr: resolveCorp(),
                        zoom: config.zoom,
                        isMobile: isMobile,
                        rootPane: root
                    }) : null));
                if (!previewUrl) {
                    clear();
                    return;
                }
                
                showLoading(true);
                if (iframe) {
                    iframe.onload = function() { showLoading(false); };
                    AamsReport.setFrameSrc(iframe, previewUrl, config.zoom);
                }
                if (modalIframe && modalEl && modalEl.style.display !== 'none') {
                    modalIframe.onload = function() { showLoading(false); };
                    AamsReport.setFrameSrc(modalIframe, previewUrl, config.zoom);
                }
            }

            function clear() {
                selectedData = null;
                lastLoadedKey = null;
                updateStatus(config.defaultStatus || '선택된 항목 없음');
                if (iframe) AamsReport.setFrameSrc(iframe, 'about:blank');
                if (modalIframe) AamsReport.setFrameSrc(modalIframe, 'about:blank');
                showLoading(false);
            }

            function exportReport(format) {
                if (!selectedData) {
                    if (typeof window.showToast === 'function') window.showToast('내보낼 항목을 먼저 선택해주세요.', 'warning');
                    else alert('내보낼 항목을 먼저 선택해주세요.');
                    return;
                }
                if (typeof config.beforeAction === 'function' && config.beforeAction(selectedData, 'export') === false) return;
                var mrd = resolveMrd(selectedData);
                var jKey = resolveJasperKey(selectedData);
                var params = resolveParams(selectedData);
                var dlName = typeof config.getDownloadName === 'function' ? config.getDownloadName(selectedData, format) : null;
                var useJasper = jKey && !(mrd && format === 'hwp');
                var url = (typeof config.buildExportUrl === 'function')
                    ? config.buildExportUrl(selectedData, format, params)
                    : (useJasper ? AamsReport.buildJasperExportUrl(jKey, params, format, {
                        corpGr: resolveCorp(),
                        rootPane: root
                    }) : AamsReport.buildExportUrl(mrd, params, format, {
                        corpGr: resolveCorp(),
                        downloadName: dlName
                    }));
                if (url) window.location.href = url;
            }

            function openNewWindow() {
                if (!selectedData) {
                    if (typeof window.showToast === 'function') window.showToast('조회할 항목을 먼저 선택해주세요.', 'warning');
                    else alert('조회할 항목을 먼저 선택해주세요.');
                    return;
                }
                if (typeof config.beforeAction === 'function' && config.beforeAction(selectedData, 'newWindow') === false) return;
                var mrd = resolveMrd(selectedData);
                var jKey = resolveJasperKey(selectedData);
                var params = resolveParams(selectedData);
                var url = (typeof config.buildPreviewUrl === 'function')
                    ? config.buildPreviewUrl(selectedData, params)
                    : (jKey ? AamsReport.buildJasperPreviewUrl(jKey, params, { corpGr: resolveCorp(), zoom: config.zoom, rootPane: root })
                        : AamsReport.buildPreviewUrl(mrd, params, { corpGr: resolveCorp(), zoom: config.zoom }));
                if (url) window.open(AamsReport.formatPreviewUrl(url, config.zoom), '_blank');
            }

            function openModal(data, title) {
                if (!modalEl) {
                    modalEl = root.querySelector(config.modalSelector || (config.modalId ? ('#' + config.modalId) : null) || '.report-modal-backdrop')
                           || document.querySelector(config.modalSelector || (config.modalId ? ('#' + config.modalId) : null) || '.report-modal-backdrop');
                }
                if (!modalEl) return;
                selectedData = data || selectedData;
                if (!title && typeof config.getTitle === 'function' && selectedData) {
                    title = config.getTitle(selectedData);
                }
                if (modalTitleEl && title) modalTitleEl.textContent = title;
                modalEl.style.display = 'flex';
                if (modalIframe && selectedData) {
                    var mrd = resolveMrd(selectedData);
                    var jKey = resolveJasperKey(selectedData);
                    var params = resolveParams(selectedData);
                    var modalZoom = (config.mobileZoom !== undefined) ? config.mobileZoom : (config.zoom !== undefined ? config.zoom : AamsReport.DEFAULT_ZOOM);
                    var url = (typeof config.buildPreviewUrl === 'function')
                        ? config.buildPreviewUrl(selectedData, params)
                        : (jKey ? AamsReport.buildJasperPreviewUrl(jKey, params, {
                            corpGr: resolveCorp(),
                            zoom: modalZoom,
                            isMobile: true,
                            rootPane: root
                        }) : AamsReport.buildPreviewUrl(mrd, params, {
                            corpGr: resolveCorp(),
                            zoom: modalZoom,
                            isMobile: true,
                            rootPane: root
                        }));
                    showLoading(true);
                    modalIframe.onload = function() { showLoading(false); };
                    AamsReport.setFrameSrc(modalIframe, url, modalZoom);
                }
            }

            function closeModal() {
                if (modalEl) modalEl.style.display = 'none';
                if (modalIframe) AamsReport.setFrameSrc(modalIframe, 'about:blank');
            }

            // Export buttons binding
            var exportSelector = '.btn-export-format, .export-btn, [data-format]';
            var exportBtns = new Set(root.querySelectorAll(exportSelector));
            // 모달이 화면 바깥에 배치되어 있어도 현재 뷰어의 다운로드 액션에 연결한다.
            if (modalEl) {
                modalEl.querySelectorAll(exportSelector).forEach(function(btn) { exportBtns.add(btn); });
            }
            exportBtns.forEach(function(btn) {
                btn.addEventListener('click', function(e) {
                    e.preventDefault();
                    var fmt = btn.getAttribute('data-format');
                    if (fmt) exportReport(fmt);
                });
            });

            // New window button
            if (btnOpenNewWindow) {
                btnOpenNewWindow.addEventListener('click', function(e) {
                    e.preventDefault();
                    openNewWindow();
                });
            }

            // Modal close button & backdrop
            if (btnCloseModal) {
                btnCloseModal.addEventListener('click', closeModal);
            }
            if (modalEl && typeof window.setupModalBackdrop === 'function') {
                window.setupModalBackdrop(modalEl, closeModal);
            }

            // =========================================================================
            // [전역 표준 공통 통합] 내장 스마트 반응형 리사이즈 핸들러
            // 1. 탭 닫힘 자동 감지 및 리스너 파기 (메모리 누수 및 좀비 쿼리 원천 차단)
            // 2. 비활성 백그라운드 탭 리사이즈 무시
            // 3. 연동 Tabulator 그리드(config.grid) 자동 redraw 동기화
            // 4. 모바일 <-> PC 모드 전환 시에만 리포트 패널/모달 스마트 복원
            // =========================================================================
            var lastIsMobile = AamsReport.isMobileView(root);
            var autoResizeTimer = null;

            function smartResizeHandler() {
                // 1) 탭이 닫혀 문서(DOM)에서 제거되었으면 리스너 영구 파기
                if (root && root !== document && !document.contains(root)) {
                    window.removeEventListener('resize', debouncedResize);
                    return;
                }
                // 2) 현재 활성화된 탭이 아니면 연산/API 호출 차단
                if (root && root.classList && root.classList.contains('tab-pane') && !root.classList.contains('active')) {
                    return;
                }

                // 3) 연동 그리드가 있으면 redraw 실행 (인스턴스 또는 함수 지원)
                var targetGrid = (typeof config.grid === 'function') ? config.grid() : (config.grid || (typeof config.getGrid === 'function' ? config.getGrid() : null));
                if (targetGrid && typeof targetGrid.redraw === 'function') {
                    targetGrid.redraw();
                }

                // 4) 모바일 <-> PC 뷰포트 전환 감지
                var currentIsMobile = AamsReport.isMobileView(root);
                if (lastIsMobile !== currentIsMobile) {
                    lastIsMobile = currentIsMobile;
                    if (!currentIsMobile) {
                        // 모바일 -> PC 전환 시: 모바일 모달 닫기 & PC 분할 리포트 패널 복원
                        closeModal();
                        if (selectedData && iframe) {
                            load(selectedData, null, true);
                        }
                    }
                }
            }

            function debouncedResize() {
                clearTimeout(autoResizeTimer);
                autoResizeTimer = setTimeout(smartResizeHandler, 120);
            }

            window.addEventListener('resize', debouncedResize);

            var viewerInstance = {
                load: load,
                loadPreview: load,
                clear: clear,
                openModal: openModal,
                openMobile: openModal,
                closeModal: closeModal,
                closeMobile: closeModal,
                openNewWindow: openNewWindow,
                exportReport: exportReport,
                exportFormat: exportReport,
                syncResize: smartResizeHandler,
                getSelectedData: function() { return selectedData; },
                setSelectedData: function(d) { selectedData = d; },
                destroy: function() {
                    window.removeEventListener('resize', debouncedResize);
                    clear();
                }
            };

            // 탭 요소에 인스턴스 참조 캐싱
            if (root && typeof root === 'object') {
                root._aamsReportViewer = viewerInstance;
            }

            return viewerInstance;
        }
    };

    window.AamsReport = AamsReport;

})(window);
