/**
 * Tabbed MDI Container Manager (Max 10 Tabs)
 * Supports F5 / Page Refresh State Persistence via sessionStorage.
 */
class TabManager {
    constructor() {
        this.maxTabs = 10;
        this.openTabs = []; // [{ pgmNo, pgmId, pgmGo, tabKey, title, url, breadcrumb, topPgmNo }]
        this.activeTabKey = null;
        this.activeTopPgmNo = null;
        this.isRestoring = false;
        this.breadcrumbMedia = window.matchMedia('(max-width: 876px)');
        this.breadcrumbMedia.addEventListener('change', () => {
            document.querySelectorAll('.breadcrumb[data-breadcrumb-full]').forEach(el => this.renderBreadcrumb(el));
        });
    }

    updateBreadcrumb(pane, tab) {
        const breadcrumb = pane.querySelector('.breadcrumb');
        if (!breadcrumb) return;
        const original = breadcrumb.querySelector('.breadcrumb-text');
        const fullPath = String(tab.breadcrumb || breadcrumb.dataset.breadcrumbFull || (original ? original.textContent : '') || tab.title || '').trim();
        let current = fullPath.split('>').pop().trim();
        const screenId = String(tab.pgmId || pane.getAttribute('data-pgm-id') || '').trim();
        if (screenId && !current.toLowerCase().includes('[' + screenId.toLowerCase() + ']')) current += ' [' + screenId + ']';

        const icon = document.createElement('i');
        icon.className = 'fa-solid fa-house';
        const text = document.createElement('span');
        text.className = 'breadcrumb-text';
        breadcrumb.dataset.breadcrumbFull = fullPath;
        breadcrumb.dataset.breadcrumbCurrent = current.trim();
        breadcrumb.title = fullPath;
        breadcrumb.replaceChildren(icon, text);
        this.renderBreadcrumb(breadcrumb);
    }

    renderBreadcrumb(breadcrumb) {
        const text = breadcrumb.querySelector('.breadcrumb-text');
        if (text) text.textContent = this.breadcrumbMedia.matches
            ? breadcrumb.dataset.breadcrumbCurrent : breadcrumb.dataset.breadcrumbFull;
    }

    init() {
        if ('scrollRestoration' in history) {
            history.scrollRestoration = 'manual';
        }
        window.scrollTo(0, 0);

        this.openTabs = [];
        this.activeTabKey = null;
        this.activeTopPgmNo = null;
        const restored = this.restoreStateFromStorage();
        if (!restored) {
            this.updateHomeVisibility();
        }
    }

    findTopCategoryForTab(tabObj) {
        if (!tabObj) return null;
        if (typeof window.findTopCategoryForTab === 'function') {
            return window.findTopCategoryForTab(tabObj);
        }

        if (tabObj.topPgmNo) {
            const el = document.querySelector(`.top-nav-item[data-pgm-no="${tabObj.topPgmNo}"]`);
            if (el) return tabObj.topPgmNo;
        }

        const activeTop = document.querySelector('.top-nav-item.active') || document.querySelector('.top-nav-item');
        return activeTop ? activeTop.getAttribute('data-pgm-no') : '00804';
    }

    saveStateToStorage() {
        if (this.isRestoring) return;
        try {
            const activeTab = this.openTabs.find(t => t.tabKey === this.activeTabKey || t.pgmNo === this.activeTabKey);
            const currentTop = activeTab ? this.findTopCategoryForTab(activeTab) : (this.activeTopPgmNo || window.g_currentPgmNo || '00804');

            const state = {
                openTabs: this.openTabs.map(t => ({
                    pgmNo: t.pgmNo,
                    pgmId: t.pgmId,
                    pgmGo: t.pgmGo,
                    title: t.title,
                    url: t.url,
                    breadcrumb: t.breadcrumb,
                    topPgmNo: t.topPgmNo || this.findTopCategoryForTab(t)
                })),
                activeTabKey: this.activeTabKey,
                activeTopPgmNo: currentTop
            };
            sessionStorage.setItem("AAMS_MDI_TABS_STATE", JSON.stringify(state));
        } catch (e) {
            console.warn("Failed to save MDI tab state to storage:", e);
        }
    }

    restoreStateFromStorage() {
        try {
            const raw = sessionStorage.getItem("AAMS_MDI_TABS_STATE");
            if (!raw) return false;

            const state = JSON.parse(raw);
            if (!state || !Array.isArray(state.openTabs) || state.openTabs.length === 0) {
                return false;
            }

            this.isRestoring = true;
            state.openTabs.forEach(t => {
                this.openTab(t.pgmNo, t.pgmId, t.title, t.url, t.breadcrumb, t.pgmGo, t.topPgmNo);
            });
            this.isRestoring = false;

            if (state.activeTabKey) {
                const activeTab = this.openTabs.find(t => t.tabKey === state.activeTabKey || t.pgmNo === state.activeTabKey);
                const targetTopNo = this.findTopCategoryForTab(activeTab) || state.activeTopPgmNo || window.g_currentPgmNo || '00804';
                this.activeTopPgmNo = targetTopNo;
                window.g_currentPgmNo = targetTopNo;

                this.switchTab(state.activeTabKey);
                this.syncHeaderAndSidebar(targetTopNo, state.activeTabKey);
            }

            return true;
        } catch (e) {
            console.warn("Failed to restore MDI tab state from storage:", e);
            this.isRestoring = false;
            return false;
        }
    }

    syncHeaderAndSidebar(targetTopNo, activeTabKey) {
        if (!targetTopNo) return;

        let targetItem = document.querySelector(`.top-nav-item[data-pgm-no="${targetTopNo}"]`);
        if (!targetItem) {
            targetItem = document.querySelector('.top-nav-item.active') || document.querySelector('.top-nav-item');
            if (!targetItem) return;
            targetTopNo = targetItem.getAttribute('data-pgm-no');
        }

        // 1. 상단 헤더 대분류 탭 active 동기화
        const topNavItems = document.querySelectorAll('.top-nav-item');
        topNavItems.forEach(item => {
            if (item.getAttribute('data-pgm-no') === targetTopNo) {
                item.classList.add('active');
            } else {
                item.classList.remove('active');
            }
        });

        window.g_currentPgmNo = targetTopNo;

        // 2. 해당 대분류에 맞는 사이드바 메뉴 로드
        if (typeof window.loadSideMenu === 'function') {
            window.loadSideMenu(targetTopNo);
        }

        // 3. 사이드바 항목 하이라이트
        if (activeTabKey) {
            this.highlightSidebarMenu(activeTabKey);
        }
    }

    openTab(pgmNo, pgmId, title, url, breadcrumb, pgmGo, topPgmNo) {
        if (!pgmNo) return;

        // Handle method overloading: openTab(pgmNo, title) where pgmId is omitted
        if (typeof pgmId === "string" && !title && (pgmId.includes(" ") || pgmId.length > 20)) {
            title = pgmId;
            pgmId = null;
        }

        // 1. Use pgmNo (or pgmId_pgmNo) as unique tabKey so identical pgmId programs (e.g. W_RUN) can open separate tabs
        const tabKey = (pgmNo && pgmNo.trim() !== "") ? pgmNo.trim() : (pgmId ? pgmId.trim() : "tab");

        // Check if tab is already open by exact tabKey
        const existingTab = this.openTabs.find(t => t.tabKey === tabKey);
        if (existingTab) {
            this.switchTab(existingTab.tabKey);
            return;
        }

        // 2. Check max tab limit (10 tabs)
        if (this.openTabs.length >= this.maxTabs) {
            alert("최대 10개의 탭까지만 열 수 있습니다.\n기존 탭을 닫은 후 다시 시도해주세요.");
            return;
        }

        // 3. Create new tab object
        const tabTitle = title || ("메뉴 " + pgmNo);
        const resolvedUrl = url || this.resolveMenuUrl(pgmId, pgmNo, pgmGo);
        const currentTop = topPgmNo || (typeof window.findTopCategoryForTab === 'function' ? window.findTopCategoryForTab({ pgmNo, pgmId, pgmGo, title: tabTitle, url: resolvedUrl, breadcrumb }) : (window.g_currentPgmNo ? window.g_currentPgmNo : '00804'));

        const tabObj = {
            pgmNo: pgmNo,
            pgmId: pgmId,
            pgmGo: pgmGo || '',
            tabKey: tabKey,
            title: tabTitle,
            url: resolvedUrl,
            breadcrumb: breadcrumb,
            topPgmNo: currentTop
        };

        this.openTabs.push(tabObj);

        // 4. Create Tab Header Item in DOM
        const tabBar = document.getElementById("tabBar");
        if (tabBar) {
            const tabItem = document.createElement("div");
            tabItem.className = "tab-item";
            tabItem.id = "tab-header-" + tabKey;
            tabItem.setAttribute("data-tab-key", tabKey);
            tabItem.setAttribute("data-pgm-no", pgmNo);
            if (pgmId) tabItem.setAttribute("data-pgm-id", pgmId);
            if (pgmGo) tabItem.setAttribute("data-pgm-go", pgmGo);

            tabItem.onclick = (e) => {
                if (!e.target.classList.contains("tab-close-btn")) {
                    this.switchTab(tabKey);
                }
            };

            const tabIndex = this.openTabs.length;
            tabItem.innerHTML = `
                <span class="tab-icon-badge">${tabIndex}</span>
                <span class="tab-title" title="${tabTitle}">${tabTitle}</span>
                <span class="tab-close-btn" onclick="tabManager.closeTab('${tabKey}', event)">&times;</span>
            `;
            tabBar.appendChild(tabItem);
        }

        // 5. Create Tab Content Pane in DOM
        const container = document.getElementById("tabContentContainer");
        if (container) {
            const pane = document.createElement("div");
            pane.className = "tab-pane";
            pane.id = "tab-pane-" + tabKey;
            pane.setAttribute("data-tab-key", tabKey);
            pane.setAttribute("data-pgm-no", pgmNo);
            if (pgmId) pane.setAttribute("data-pgm-id", pgmId);

            // Show loading indicator
            pane.innerHTML = `
                <div class="pane-loading" style="padding: 40px; text-align: center; color: #94a3b8;">
                    <i class="fa-solid fa-spinner fa-spin fa-2x"></i>
                    <p style="margin-top: 10px; font-size: 13px;">화면을 불러오는 중입니다... (${tabTitle})</p>
                </div>
            `;
            container.appendChild(pane);

            // 6. Fetch View Content
            fetch(tabObj.url, {
                headers: {
                    'X-Requested-With': 'XMLHttpRequest'
                }
            })
                .then(res => {
                    if (!res.ok) throw new Error("HTTP error " + res.status);
                    return res.text();
                })
                .then(html => {
                    pane.innerHTML = html;

                    this.updateBreadcrumb(pane, tabObj);

                    // 태블릿-S/모바일(<= 876px) 환경에서 액션 버튼 텍스트가 숨겨질 때를 대비하여 버튼의 title 속성 자동 동기화 (DDDW 드롭다운 제외)
                    pane.querySelectorAll("button:not(.dddw-select-btn)").forEach(btn => {
                        if (!btn.getAttribute("title")) {
                            const txt = btn.textContent.trim();
                            if (txt) {
                                btn.setAttribute("title", txt);
                            }
                        }
                    });

                    // Apply PowerBuilder pf_n_buttonrole common button authority control
                    if (window.ButtonRole && typeof window.ButtonRole.apply === 'function') {
                        window.ButtonRole.apply(pane, tabObj.pgmNo);
                    }

                    // Sync latest work date into newly opened tab if registered in WorkDateSyncManager
                    if (window.WorkDateSyncManager && typeof window.WorkDateSyncManager.syncPane === 'function') {
                        const currentCorpGr = (typeof resolveCorpGr === 'function' ? resolveCorpGr(pane) : '') || window.g_currentCorpGr || '';
                        window.WorkDateSyncManager.syncPane(pane, currentCorpGr);
                    }

                    // Execute scripts if present inside loaded HTML
                    const scripts = pane.querySelectorAll("script");
                    scripts.forEach(oldScript => {
                        try {
                            const newScript = document.createElement("script");
                            Array.from(oldScript.attributes).forEach(attr => newScript.setAttribute(attr.name, attr.value));
                            newScript.appendChild(document.createTextNode(oldScript.innerHTML));
                            oldScript.parentNode.replaceChild(newScript, oldScript);
                        } catch (scriptErr) {
                            console.error(`[TabManager] Script execution error in tab [${tabObj.pgmNo || tabObj.pgmId || tabTitle}]:`, scriptErr);
                        }
                    });

                    // Auto-initialize Range Calendars inside loaded view pane if present
                    if (window.AamsCalendar && typeof window.AamsCalendar.autoInitRanges === 'function') {
                        setTimeout(() => {
                            window.AamsCalendar.autoInitRanges(pane);
                        }, 50);
                    }

                    // Auto-initialize AAMS Splitters inside loaded view pane if present
                    if (window.AamsSplitter && typeof window.AamsSplitter.init === 'function') {
                        setTimeout(() => {
                            window.AamsSplitter.init(pane);
                        }, 60);
                    }
                })
                .catch(err => {
                    console.error("Error loading tab view:", err);
                    pane.innerHTML = `
                        <div class="pane-error" style="padding: 40px; text-align: center; color: #f87171;">
                            <i class="fa-solid fa-triangle-exclamation fa-2x"></i>
                            <p style="margin-top: 10px; font-weight: 500;">화면을 불러오지 못했습니다.</p>
                            <p style="font-size: 12px; color: #94a3b8; margin-top: 5px;">${tabObj.url}</p>
                        </div>
                    `;
                });
        }

        // 7. Activate newly created tab (skip intermediate activations during restore)
        if (!this.isRestoring) {
            this.switchTab(tabKey);
            this.saveStateToStorage();
        }
    }

    switchTab(tabKey) {
        if (!tabKey) return;
        this.activeTabKey = tabKey;

        const activeTab = this.openTabs.find(t => t.tabKey === tabKey || t.pgmNo === tabKey);
        let topChanged = false;
        if (activeTab) {
            const topNo = (typeof window.findTopCategoryForTab === 'function') 
                ? window.findTopCategoryForTab(activeTab) 
                : this.findTopCategoryForTab(activeTab);

            activeTab.topPgmNo = topNo;
            this.activeTopPgmNo = topNo;

            // 상단 헤더 대분류 탭 active 동기화 (현재 열린 화면을 따라가도록 처리)
            const topNavItems = document.querySelectorAll('.top-nav-item');
            topNavItems.forEach(item => {
                if (item.getAttribute('data-pgm-no') === topNo) {
                    item.classList.add('active');
                } else {
                    item.classList.remove('active');
                }
            });

            // 소속 대분류가 변경되었으면 사이드바 메뉴도 해당 대분류로 로드 (복원 중에는 최종 1회만 호출)
            if (!this.isRestoring && window.g_currentPgmNo !== topNo) {
                topChanged = true;
                window.g_currentPgmNo = topNo;
                if (typeof window.loadSideMenu === 'function') {
                    window.loadSideMenu(topNo);
                }
            }
        }

        // Update Tab Header Classes
        document.querySelectorAll("#tabBar .tab-item").forEach(item => {
            if (item.getAttribute("data-tab-key") === tabKey || item.getAttribute("data-pgm-no") === tabKey) {
                item.classList.add("active");
                // window 레벨 스크롤을 유발하지 않도록 tabBar 컨테이너 내부만 안전하게 가로 스크롤
                const tabBar = document.getElementById("tabBar");
                if (tabBar) {
                    const scrollLeft = item.offsetLeft - tabBar.offsetLeft - (tabBar.clientWidth / 2) + (item.clientWidth / 2);
                    tabBar.scrollTo({ left: Math.max(0, scrollLeft), behavior: 'smooth' });
                }
            } else {
                item.classList.remove("active");
            }
        });

        // Update Tab Content Panes Visibility
        let activePaneEl = null;
        document.querySelectorAll("#tabContentContainer .tab-pane").forEach(pane => {
            if (pane.getAttribute("data-tab-key") === tabKey || pane.getAttribute("data-pgm-no") === tabKey) {
                pane.classList.add("active");
                pane.style.display = "block";
                activePaneEl = pane;
            } else {
                pane.classList.remove("active");
                pane.style.display = "none";
            }
        });

        // Sync global fundCd selection when returning to an already-open tab
        if (!this.isRestoring && activePaneEl && window.AamsFundSync && typeof window.AamsFundSync.syncPane === 'function') {
            setTimeout(() => {
                if (activePaneEl.classList.contains('active')) {
                    window.AamsFundSync.syncPane(activePaneEl, { force: true });
                }
            }, 30);
        }

        this.updateHomeVisibility();
        if (!topChanged) {
            this.highlightSidebarMenu(tabKey);
        }

        // 모바일 오프캔버스 드로어로 사이드바가 열려있는 경우 탭 전환 시 자동 닫기
        if (!this.isRestoring && typeof window.closeMobileSidebar === 'function') {
            const sidebar = document.querySelector('.left-sidebar');
            if (sidebar && sidebar.classList.contains('sidebar-open')) {
                window.closeMobileSidebar();
            }
        }

        this.updateTabNavControls();
        this.saveStateToStorage();
    }

    closeTab(tabKey, event) {
        if (event) event.stopPropagation();

        const idx = this.openTabs.findIndex(t => t.tabKey === tabKey || t.pgmNo === tabKey);
        if (idx === -1) return;

        const targetTab = this.openTabs[idx];
        const isCurrentActive = (this.activeTabKey === targetTab.tabKey || this.activeTabKey === targetTab.pgmNo);

        // Remove from state array
        this.openTabs.splice(idx, 1);

        // Remove DOM Header and Pane
        const headerEl = document.getElementById("tab-header-" + targetTab.tabKey);
        if (headerEl) headerEl.remove();

        const paneEl = document.getElementById("tab-pane-" + targetTab.tabKey);
        if (paneEl) paneEl.remove();

        // If closed tab was active, switch to adjacent tab
        if (isCurrentActive) {
            if (this.openTabs.length > 0) {
                const nextTab = this.openTabs[Math.max(0, idx - 1)];
                if (nextTab) {
                    this.switchTab(nextTab.tabKey);
                }
            } else {
                this.activeTabKey = null;
                this.activeTopPgmNo = null;
                this.updateHomeVisibility();
                this.saveStateToStorage();
                this.highlightSidebarMenu(null);
            }
        } else {
            this.saveStateToStorage();
        }

        this.updateTabNavControls();
    }

    closeCurrentTab() {
        if (this.activeTabKey) {
            this.closeTab(this.activeTabKey);
        }
    }

    async closeAllTabs() {
        if (this.closingAllTabs) return;
        this.closingAllTabs = true;
        const closeAllButton = document.getElementById('btnCloseAllTabs');
        closeAllButton.disabled = true;
        try {
            const focused = document.activeElement;
            if (focused?.closest('#tabContentContainer .tab-pane')) focused.blur();

            for (const tab of [...this.openTabs]) {
                const pane = document.getElementById('tab-pane-' + tab.tabKey);
                if (!pane) {
                    this.closeTab(tab.tabKey);
                    continue;
                }
                if (pane.pendingToolbarSave) await pane.pendingToolbarSave;
                if (pane.querySelector('.tabulator-editing')) {
                    this.switchTab(tab.tabKey);
                    window.showToast('편집 중인 셀의 입력을 마친 뒤 다시 시도해 주세요.', 'warning');
                    return;
                }
                if (hasUnsavedChangesInPane(pane)) {
                    const choice = await this.askToSaveBeforeClosing(tab.title);
                    if (choice !== 'save' && choice !== 'discard') return;
                    if (choice === 'save') {
                        this.switchTab(tab.tabKey);
                        const saveButton = pane.querySelector('.view-toolbar .btn-save');
                        if (!saveButton || saveButton.disabled || saveButton.hidden ||
                            saveButton.classList.contains('btn-auth-hidden') || getComputedStyle(saveButton).display === 'none') {
                            window.showToast('이 화면에서 저장 버튼을 사용할 수 없습니다.', 'warning');
                            return;
                        }
                        const saving = onToolbarSave(saveButton, { confirmed: true });
                        const saved = await saving;
                        // 완료 결과가 확인되거나 저장 Promise가 끝나고 변경사항이 해제된 경우에만 닫는다.
                        if (saved === false || (saved !== true && !saving?.then) || hasUnsavedChangesInPane(pane)) {
                            window.showToast('저장 완료를 확인하지 못했습니다. 화면에서 저장 결과를 확인해 주세요.', 'warning');
                            return;
                        }
                    }
                }
                this.closeTab(tab.tabKey);
            }
        } catch (err) {
            console.error(err);
            window.showToast('모두 닫기 중 오류가 발생했습니다. 열린 화면의 저장 상태를 확인해 주세요.', 'error');
        } finally {
            closeAllButton.disabled = false;
            this.closingAllTabs = false;
        }
    }

    askToSaveBeforeClosing(title) {
        const dialog = document.getElementById('closeAllSaveDialog');
        dialog.querySelector('.close-all-dialog-screen').textContent = title;
        dialog.showModal();
        return new Promise(resolve => {
            const listeners = new AbortController();
            const finish = (choice) => {
                listeners.abort();
                dialog.close();
                resolve(choice);
            };
            dialog.addEventListener('submit', event => {
                event.preventDefault();
                finish(event.submitter?.value || 'cancel');
            }, { signal: listeners.signal });
            dialog.addEventListener('cancel', event => {
                event.preventDefault();
                finish('cancel');
            }, { signal: listeners.signal });
        });
    }

    updateHomeVisibility() {
        const homePane = document.getElementById("homeWorkspacePane");
        const contentContainer = document.getElementById("tabContentContainer");
        const btnCloseAll = document.getElementById("btnCloseAllTabs");

        if (this.openTabs.length === 0) {
            if (homePane) homePane.style.display = "block";
            if (contentContainer) contentContainer.style.display = "none";
            if (btnCloseAll) btnCloseAll.style.display = "none";
            this.activeTabKey = null;
            this.highlightSidebarMenu(null);
            if (typeof window.loadHomeDashboardData === 'function') {
                window.loadHomeDashboardData();
            }
        } else {
            if (homePane) homePane.style.display = "none";
            if (contentContainer) contentContainer.style.display = "block";
            if (btnCloseAll) btnCloseAll.style.display = "inline-flex";
        }
        this.updateTabNavControls();
    }

    /**
     * 이전 탭으로 이동 (첫 번째면 마지막 탭으로 순환)
     */
    switchToPrevTab() {
        if (this.openTabs.length <= 1) return;
        const currentIdx = this.openTabs.findIndex(t => t.tabKey === this.activeTabKey || t.pgmNo === this.activeTabKey);
        if (currentIdx === -1) return;
        const prevIdx = (currentIdx - 1 + this.openTabs.length) % this.openTabs.length;
        const targetTab = this.openTabs[prevIdx];
        if (targetTab) {
            this.switchTab(targetTab.tabKey);
        }
    }

    /**
     * 다음 탭으로 이동 (마지막이면 첫 번째 탭으로 순환)
     */
    switchToNextTab() {
        if (this.openTabs.length <= 1) return;
        const currentIdx = this.openTabs.findIndex(t => t.tabKey === this.activeTabKey || t.pgmNo === this.activeTabKey);
        if (currentIdx === -1) return;
        const nextIdx = (currentIdx + 1) % this.openTabs.length;
        const targetTab = this.openTabs[nextIdx];
        if (targetTab) {
            this.switchTab(targetTab.tabKey);
        }
    }

    /**
     * 탭 네비게이션 버튼(이전/다음 탭 이동) 및 카운터 상태 동기화
     */
    updateTabNavControls() {
        const navGroup = document.getElementById("tabNavBtnGroup");
        const btnPrev = document.getElementById("btnTabPrev");
        const btnNext = document.getElementById("btnTabNext");
        const counter = document.getElementById("tabNavCounter");

        if (!navGroup) return;

        const total = this.openTabs.length;
        if (total === 0) {
            navGroup.classList.remove("active");
            navGroup.style.display = "none";
            return;
        }

        // 모바일 환경(@media max-width: 876px)에서만 표출되도록 active 클래스를 부여하고 인라인 display는 제거
        navGroup.classList.add("active");
        navGroup.style.removeProperty("display");

        const currentIdx = this.openTabs.findIndex(t => t.tabKey === this.activeTabKey || t.pgmNo === this.activeTabKey);
        const currentNum = currentIdx >= 0 ? currentIdx + 1 : 1;

        if (counter) {
            counter.textContent = `${currentNum}/${total}`;
            const activeTab = this.openTabs[currentIdx];
            if (activeTab) {
                counter.title = `현재 탭: ${activeTab.title} (${currentNum}/${total})`;
            }
        }

        if (btnPrev) {
            btnPrev.disabled = (total <= 1);
            btnPrev.classList.toggle("disabled", total <= 1);
        }
        if (btnNext) {
            btnNext.disabled = (total <= 1);
            btnNext.classList.toggle("disabled", total <= 1);
        }

        // 탭 아이템 번호 뱃지(모바일용 1, 2, 3...) 동기화
        document.querySelectorAll("#tabBar .tab-item").forEach((item, idx) => {
            const badge = item.querySelector(".tab-icon-badge");
            if (badge) {
                badge.textContent = String(idx + 1);
            }
        });
    }

    resolveMenuUrl(pgmId, pgmNo, pgmGo) {
        const targetId = (pgmId && pgmId.trim() !== "") ? pgmId.trim() : pgmNo;
        if (targetId) {
            let cleanId = targetId.replace(/\.srw$/i, '').toLowerCase();
            let queryParams = [];
            if (pgmNo) queryParams.push(`pgmNo=${encodeURIComponent(pgmNo)}`);
            if (pgmGo) queryParams.push(`pgmGo=${encodeURIComponent(pgmGo)}`);

            // 현재 활성 회사코드 및 회사명 추출
            const currentCorpGr = (typeof resolveCorpGr === 'function' ? resolveCorpGr() : '') || window.g_currentCorpGr || '';
            if (currentCorpGr) {
                queryParams.push(`corpGr=${encodeURIComponent(currentCorpGr)}`);
            }
            const currentCorpNm = (typeof getFilterCorpNm === 'function' ? getFilterCorpNm() : '') 
                || window.currentCompanyName || sessionStorage.getItem('corpNm') || sessionStorage.getItem('companyName') || '';
            if (currentCorpNm) {
                queryParams.push(`corpNm=${encodeURIComponent(currentCorpNm)}`);
            }
            // 최신 작업일자 추출 (WorkDateSyncManager)
            if (window.WorkDateSyncManager && typeof window.WorkDateSyncManager.getWorkDate === 'function') {
                const targetYmd = window.WorkDateSyncManager.getWorkDate(currentCorpGr);
                if (targetYmd) {
                    queryParams.push(`ymd=${encodeURIComponent(targetYmd)}`);
                }
            }

            const queryString = queryParams.length > 0 ? `?${queryParams.join('&')}` : '';
            return "/views/" + cleanId + queryString;
        }
        return "/views/w_ja010b";
    }

    highlightSidebarMenu(tabKey, options) {
        const skipScroll = !!(options && options.skipScroll);
        if (!tabKey) {
            document.querySelectorAll(".tree-menu-item").forEach(el => el.classList.remove("active"));
            return;
        }

        const activeTab = this.openTabs.find(t => t.tabKey === tabKey || t.pgmNo === tabKey || t.pgmId === tabKey || t.pgmGo === tabKey);
        const activePgmNo = activeTab ? activeTab.pgmNo : tabKey;
        const activePgmId = activeTab ? activeTab.pgmId : tabKey;
        const activePgmGo = activeTab ? activeTab.pgmGo : null;

        let matched = false;

        document.querySelectorAll(".tree-menu-item").forEach(el => {
            const keyNo = el.getAttribute("data-pgm-no");
            const keyId = el.getAttribute("data-pgm-id");
            const keyGo = el.getAttribute("data-pgm-go");

            let isMatch = false;

            if (activePgmGo && keyGo && activePgmGo.trim() !== "" && keyGo.trim() !== "") {
                isMatch = (keyGo.trim() === activePgmGo.trim());
            } else if (activePgmId && keyId && activePgmId.trim() !== "" && keyId.trim() !== "") {
                isMatch = (keyId.trim() === activePgmId.trim());
            } else if (activePgmNo && keyNo && activePgmNo.trim() !== "" && keyNo.trim() !== "") {
                isMatch = (keyNo.trim() === activePgmNo.trim());
            } else {
                isMatch = (keyGo === tabKey || keyId === tabKey || keyNo === tabKey);
            }

            if (isMatch) {
                el.classList.add("active");
                matched = true;
                // If matched item is inside a collapsed group, un-collapse all parent groups
                let parent = !skipScroll ? el.closest(".menu-group, .top-menu-group") : null;
                while (parent) {
                    if (typeof window.expandExclusiveMenuGroup === 'function') {
                        window.expandExclusiveMenuGroup(parent);
                    } else {
                        parent.classList.remove("collapsed");
                    }
                    parent = parent.parentElement ? parent.parentElement.closest(".menu-group, .top-menu-group") : null;
                }
                // 사이드바 내부 컨테이너만 스크롤하여 최상위 window 스크롤(헤더 밀림) 방지
                if (!skipScroll) {
                    const menuScroll = el.closest(".sidebar-menu") || el.closest(".left-sidebar");
                    if (menuScroll) {
                        const topPos = el.offsetTop - menuScroll.offsetTop;
                        menuScroll.scrollTo({ top: Math.max(0, topPos - 40), behavior: 'smooth' });
                    }
                }
            } else {
                el.classList.remove("active");
            }
        });
    }
}

// Global Singleton Instance
window.tabManager = new TabManager();

document.addEventListener("DOMContentLoaded", function() {
    window.tabManager.init();
});
