// 공통 처리만 제공한다. DataWindow와 화면 이벤트는 각 Window HTML에서 정의한다.
window.ControlGrid = (() => {
    'use strict';
    const compact = value => String(value || '').replace(/\D/g, '');
    const dot = value => String(value || '').slice(0,10).replace(/-/g,'.');
    const month = value => value ? value.slice(0,4) + '-' + value.slice(4,6) : '';
    const day = value => month(value) + '-' + value.slice(6,8);
    const dateIds = {filterFYmd:'fymd', filterTYmd:'tymd', filterYmd:'ymd', filterFMm:'fr_ym',
        filterTMm:'to_ym', filterYm:'ym', filterYyyy:'yyyy'};
    const collator = new Intl.Collator('ko', {numeric:true, sensitivity:'base'});
    // Keep each PB trailer with its original rows without adding fields to the save payload.
    const bands = new WeakMap();
    function groupTotals(rows) {
        let band=0;
        for (const row of rows) {
            const trailer=row.total===true || row.isSummaryRow===true;
            if (trailer) band++;
            bands.set(row,band);
            if (trailer) band++;
        }
        return rows;
    }

    function sorterFor(field, display) {
        const numeric=field.decimals!=null || field.field==='seq';
        const label=field.lookup || field.values;
        return (a,b,rowA,rowB,column,dir)=>{
            // Tabulator swaps operands on descending sorts. Only reverse the detail values.
            const group=(bands.get(rowA.getData())??0)-(bands.get(rowB.getData())??0);
            if (group) return dir==='desc' ? -group : group;
            if (label) {
                a=display(field,a);
                b=display(field,b);
            }
            const left=String(a??'').trim(), right=String(b??'').trim();
            if (!left || !right) return Number(!!left)-Number(!!right);
            if (numeric) {
                const x=Number(left.replaceAll(',','')), y=Number(right.replaceAll(',',''));
                if (Number.isFinite(x) && Number.isFinite(y)) return x-y;
            }
            return collator.compare(left,right);
        };
    }

    function create(root, config, w, reset) {
        const pane = root.closest('.tab-pane') || root;
        const find = selector => root.querySelector(selector);
        const spec = config.edit;
        const crud = spec?.mode==='crud';
        // w_winpage.ue_setenabled checks the updatable DataWindow separately from row commands.
        pane.toolbarReadOnly = !spec;
        pane.ibManageData = !!spec;
        pane.ebNewFalse = pane.ebCopyFalse = pane.ebDeleteFalse = !crud;
        pane.ebSaveFalse = !spec;
        pane.canManageSearch = () => !!config.edit && config.allowUpdate !== false;
        let saving=false;
        const canSave = () => spec && config.edit && !saving && pane.isSearched && pane.ibManageData!==false &&
            config.allowUpdate !== false && !find('.btn-save')?.disabled &&
            pane.buttonAuth?.updateAuthYn!==false && !window.AamsPastDateLock?.isPaneLocked?.(pane);
        const selects = [...root.querySelectorAll('select[id^="filterDddw"]')];
        const lookups = new Map();
        const notify = error => window.showToast ? window.showToast(error.message,'error') : alert(error.message);

        function bindFiles(master,condition,reload,dirty) {
            const bar=find('.control-attachments'), frame=find('.control-pdf');
            let active, preview, busy=false, readVersion=0;
            if (frame) master.on('cellClick',(_,cell)=>{
                const slot=/^check_file([123])$/.exec(cell.getField())?.[1];
                if (!slot || !cell.getValue() || !pane.isSearched) return;
                const row=cell.getRow();
                // Tabulator finishes toggling row selection after cellClick.
                setTimeout(()=>{
                    if (!pane.isSearched || !master.getRows('active').includes(row)) return;
                    if (!row.isSelected()) row.select();
                    bar.querySelector('[data-preview="'+slot+'"]')?.click();
                },0);
            });
            function render() {
                active?.abort();
                active=new AbortController();
                const signal=active.signal;
                if (frame) frame.removeAttribute('src');
                if (preview) URL.revokeObjectURL(preview);
                preview=null;
                bar.replaceChildren();
                const row=master.getSelectedRows()[0]?.getData();
                if (!row || !pane.isSearched) return;
                const writable=!config.id.endsWith('_approval') && !row.conf_sb_cd &&
                    pane.buttonAuth?.updateAuthYn!==false && !window.AamsPastDateLock?.isPaneLocked?.(pane);
                for (let slot=1;slot<=(frame?3:5);slot++) {
                    const name=row['check_file'+slot];
                    const query=new URLSearchParams({...condition(),no:row.check_no,deptKey:row.check_buseo,slot});
                    const url='/api/internalcontrol/attachment/'+config.id+'?'+query;
                    const headers={'X-Pgm-Id':config.id.toUpperCase()};
                    const button=(label,click)=>{
                        const el=document.createElement('button');
                        el.type='button';
                        el.className='t-btn';
                        el.textContent=label;
                        el.onclick=click;
                        bar.append(el);
                        return el;
                    };
                    async function change(file,more=[],filename=null) {
                        if (busy || signal.aborted) return;
                        if (dirty()) return notify(new Error('점검 내용을 먼저 저장하세요.'));
                        if (!file && !filename && !confirm(name+' 첨부파일을 삭제하시겠습니까?')) return;
                        busy=true;
                        try {
                            const available=[slot];
                            for (let n=slot+1;n<=(frame?3:5);n++) if (!row['check_file'+n]) available.push(n);
                            if (more.length>=available.length) throw new Error('선택한 위치부터 빈 첨부칸은 '+available.length+'개입니다.');
                            const files=[file,...more];
                            for (const [index,item] of files.entries()) {
                                if (signal.aborted) return;
                                const body=new FormData();
                                if (item) body.append('file',item);
                                else {
                                    body.append('action',filename?'rename':'remove');
                                    body.append('expected',name);
                                    if (filename) body.append('filename',filename);
                                }
                                query.set('slot',available[index]);
                                const endpoint='/api/internalcontrol/attachment/'+config.id+'?'+query;
                                const res=await fetch(endpoint,{method:'POST',body,headers});
                                if (!res.ok) throw new Error('첨부 처리 실패. 저장 여부, 파일 형식 및 권한을 확인하세요.');
                            }
                            if (!signal.aborted) await reload();
                        } catch(e) {
                            if (more.length && !signal.aborted) await reload();
                            notify(e);
                        } finally { busy=false; }
                    }
                    if (name) {
                        const open=button(slot+'. '+name,async()=>{
                            const version=++readVersion;
                            try {
                                const res=await fetch(url,{headers,signal});
                                if (!res.ok) throw new Error('첨부파일을 읽을 수 없습니다.');
                                const blob=await res.blob();
                                if (signal.aborted || (frame && version!==readVersion)) return;
                                if (frame && blob.type==='application/pdf') {
                                    if (preview) URL.revokeObjectURL(preview);
                                    preview=URL.createObjectURL(blob);
                                    frame.src=preview;
                                } else {
                                    const a=document.createElement('a');
                                    a.href=URL.createObjectURL(blob);
                                    a.download=name+(blob.type==='application/pdf' && !frame?'.pdf':'');
                                    a.click();
                                    setTimeout(()=>URL.revokeObjectURL(a.href),30000);
                                }
                            } catch(e) { if (!signal.aborted && (!frame || version===readVersion)) notify(e); }
                        });
                        if (frame) open.dataset.preview=slot;
                        if (writable && config.id==='w_ibs22i') button(slot+'번 이름 변경',()=>{
                            const next=prompt('새 PDF 파일명을 입력하세요.',name)?.trim();
                            if (!next || next===name) return;
                            if (next.length>50 || !/\.pdf$/i.test(next) || /[\\/|\x00-\x1f\x7f]/.test(next))
                                return notify(new Error('경로 없이 확장자를 포함한 50자 이내의 PDF 파일명을 입력하세요.'));
                            return change(null,[],next);
                        });
                        if (writable && pane.buttonAuth?.deleteAuthYn!==false) button(slot+'번 삭제',()=>change(null));
                    } else if (writable) button(slot+'번 첨부',()=>{
                        const input=document.createElement('input');
                        input.type='file';
                        if (frame) input.accept='.pdf';
                        input.multiple=config.id==='w_ibs22g';
                        input.onchange=()=>{
                            const [first,...more]=input.files;
                            if (first) change(first,more);
                        };
                        input.click();
                    });
                }
            }
            master.on('rowSelectionChanged',render);
            pane.addEventListener('buttonSearchStateChanged',render);
        }

        // W_IBS23D와 W_IBS23E의 조회 전용 d_ibs23b 및 답변 상세내역.
        function bindInspectionDetail(master,detail,getCondition) {
            let current, fileRequest, detailVersion=0;
            const answerDetail = find('.control-answer');
            const dialog=find('dialog');
            dialog.onclose=()=>fileRequest?.abort();
            async function openFiles(row) {
                const condition=getCondition();
                if (!condition || !current) return;
                if (!row.file_key) return notify(new Error('저장된 파일이 없습니다.'));
                const {bs_cd,start_ym,gr,gr_seq}=row;
                const query=new URLSearchParams({...condition,parentDept:current.bs_cd,ym:current.check_ym,bs_cd,start_ym,gr,gr_seq});
                const api='/api/internalcontrol/inspection-files/'+(config.id==='w_ibs23e'?'division':'approval');
                fileRequest?.abort();
                fileRequest=new AbortController();
                const {signal}=fileRequest;
                try {
                    const res=await fetch(api+'?'+query,{signal,cache:'no-store',headers:{'X-Pgm-Id':config.id.toUpperCase()}});
                    if (!res.ok) throw new Error('첨부파일을 조회할 수 없습니다.');
                    const entries=await res.json();
                    if (signal.aborted) return;
                    if (!entries.length) return notify(new Error('저장된 파일이 없습니다.'));
                    const list=find('dialog ul');
                    list.replaceChildren();
                    for (const entry of entries) {
                        const li=document.createElement('li');
                        const link=document.createElement('a');
                        link.textContent=entry.name;
                        link.href=api+'/download?'+query+'&fileSeq='+entry.seq;
                        link.download=entry.name;
                        li.append(link);
                        list.append(li);
                    }
                    dialog.showModal();
                } catch(err) { if (!signal.aborted) notify(err); }
            }
            detail.on('dataSorted',(_,rows)=>rows.forEach((row,i)=>{
                row.getElement().classList.toggle('group-end',i+1<rows.length && row.getData().gr!==rows[i+1].getData().gr);
            }));
            detail.on('rowSelectionChanged',rows=>answerDetail.value=rows.at(-1)?.answer_detail || '');
            async function showDetail(row) {
                const version=++detailVersion;
                fileRequest?.abort();
                if (dialog.open) dialog.close();
                current=row;
                answerDetail.value='';
                if (!getCondition() || !row?.bs_cd || !row.check_ym || !row._children?.length) {
                    detail.clearData();
                    return;
                }
                await detail.setData(row._children);
                if (version===detailVersion) detail.getRows('active')[0]?.select();
            }
            master.on('rowSelectionChanged',rows=>showDetail(rows.at(-1)));
            return {openFiles,showDetail,answerDetail};
        }

        function bindRange(master,cud) {
            const button = find('.control-range');
            const sync = () => button.disabled = !canSave() || !master.getSelectedRows().length;
            pane.addEventListener('buttonSearchStateChanged',sync);
            master.on('rowSelectionChanged',sync);
            async function setApproval(row, checked) {
                if (!canSave() || Number(row.getData().sb_color)===128) return;
                const data=row.getData();
                if (data._initialApproval?.chk1===(checked?'Y':'N')) {
                    await row.update({...data._initialApproval,isUpdated:false});
                    cud.updateMap.delete(data[cud.keyField]);
                    return;
                }
                const now = new Date();
                const stamp = new Date(now.getTime()-now.getTimezoneOffset()*60000).toISOString().slice(0,19).replace('T',' ');
                await row.update({chk1:checked?'Y':'N', conf_sb_cd:checked?config.user:null,
                    conf_ymd:checked?stamp:null});
                cud.trackChange(row);
            }
            master.on('cellEdited',cell=>{
                if (cell.getField()==='chk1') setApproval(cell.getRow(),cell.getValue()==='Y').catch(notify);
            });
            button.onclick=async()=>{
                if (!canSave()) return;
                button.disabled=true;
                try {
                    for (const row of master.getSelectedRows()) {
                        await setApproval(row,row.getData().chk1!=='Y');
                    }
                } catch(err) { notify(err); }
                finally { sync(); }
            };
            return sync;
        }

        function bindGenerate(reload,{confirmMessage,reloadWhenEmpty=false}={}) {
            const button = find('.control-generate');
            let busy=false;
            const allowed=()=>!busy && pane.buttonAuth?.inputAuthYn!==false &&
                pane.buttonAuth?.updateAuthYn!==false && pane.buttonAuth?.commBtnAuthYn!==false;
            const sync=()=>button.disabled=!allowed();
            pane.addEventListener('buttonSearchStateChanged',sync);
            sync();
            button.onclick=async()=>{
                if (!allowed()) return;
                try {
                    const p=params();
                    const label=button.textContent.trim();
                    const message=confirmMessage ? confirmMessage(p) : p.ym.slice(0,4)+'년 '+p.ym.slice(4)+'월 '+label+' 작업을 진행하시겠습니까?';
                    if (!confirm(message)) return;
                    busy=true;
                    sync();
                    const res=await fetch('/api/internalcontrol/generate/'+config.id+'?'+new URLSearchParams(p),{
                        method:'POST', headers:{'X-Pgm-Id':config.id.toUpperCase()}
                    });
                    if (!res.ok) throw new Error(res.status===403?'자료 생성 권한이 없습니다.':label+' 작업에 실패했습니다.');
                    const result=await res.json();
                    window.showToast?.(result.count<0?'처리되었습니다.':result.count+'건 생성되었습니다.','success');
                    if ((result.count!==0 || reloadWhenEmpty) && p.corpGr===config.corp && p.ym===params().ym) await reload();
                } catch(err) { notify(err); }
                finally { busy=false; sync(); }
            };
        }
        function display(c, value) {
            if (value == null) return '';
            const code = String(value).trim();
            if (c.date) return dot(value) + (/일시|시간/.test(c.title)?code.slice(10,16):'');
            if (c.decimals != null && code && Number.isFinite(Number(code))) {
                return Number(code).toLocaleString('ko-KR',{maximumFractionDigits:c.decimals});
            }
            if (c.checked) return (code === c.checked ? '☑' : '☐') + (c.values?.[code] || '');
            return c.values?.[code] ?? lookups.get(c.lookup)?.get(code) ?? code;
        }

        function editorFor(c, detail, allowEdit) {
            const key=c.field;
            if (!spec || !spec.allowed.includes(key)) return {};
            const editable=cell=>{
                const data=cell.getData();
                if (!canSave() || (!data.isNew && spec.keys.includes(key))) return false;
                if (detail && key==='seq') return false;
                if (crud && data.conf_ymd || key==='chk1' && Number(data.sb_color)===128) return false;
                return !allowEdit || allowEdit(data,key);
            };
            if (c.checked) return {
                cellClick:(_,cell)=>{
                    if (!editable(cell)) return;
                    cell.setValue(String(cell.getValue())===c.checked ? (c.unchecked ?? (c.checked==='Y'?'N':'0')) : c.checked);
                }
            };
            const opts={editable,cellClick:window.aamsCellEdit || ((_,cell)=>cell.edit())};
            if (c.values || c.lookup) return {...opts,editor:'list',editorParams:()=>({
                values:c.values || Object.fromEntries(lookups.get(c.lookup)||[])
            })};
            if (c.date && window.aamsDateEditor) return {...opts,editor:window.aamsDateEditor};
            return {...opts,editor:spec.numbers.includes(key)?'number':detail?'textarea':'input'};
        }

        function columns(fields, {editable=false, detail=false, allowEdit, button}={}) {
            return fields.map(c=>({
                ...(editable ? editorFor(c,detail,allowEdit) : {}),
                title:c.title, field:c.field, width:c.width, hozAlign:c.align, headerHozAlign:'center',
                headerSort:!!c.field && !!c.title && c.title!=='No.' && !/^p_/.test(c.field),
                sorter:sorterFor(c,display),
                tooltip:true, formatter:cell => {
                    const value=display(c,cell.getValue());
                    return button?.(c,cell,value) || document.createTextNode(value);
                }
            }));
        }

        function formLayout(getId) {
            const formFor=key=>find('template[data-form="'+key+'"]');
            if (!formFor(getId())) return {};
            return {
                headerVisible:false,
                movableColumns:false,
                rowFormatter(row) {
                    const current=formFor(getId());
                    const band=current.content.firstElementChild.cloneNode(true);
                    const el=row.getElement();
                    for (const slot of band.querySelectorAll('[data-field]')) {
                        const cell=row.getCell(slot.dataset.field);
                        if (cell) slot.append(cell.getElement());
                    }
                    el.replaceChildren(band);
                    el.style.minWidth=band.style.width;
                    el.style.height=band.style.height;
                }
            };
        }

        function protectStaff() {
            selects.forEach((el,i) => {
                const opt = w.options[i];
                if (!opt) return;
                const locked = (config.ownOnly && (/sb_cd|^dddw$|dddw2 \| dddw/.test(opt.id)
                    || w.lockStaff))
                    || (config.departments && i===1 && config.departments.length===1);
                if (!locked) return;
                el.disabled = true;
                el.closest('.filter-item').querySelectorAll('button').forEach(button => button.disabled=true);
                const wrap = el.closest('.filter-item').querySelector('.dddw-select-custom');
                if (wrap) wrap.inert = true;
            });
        }
        pane.addEventListener('buttonSearchStateChanged',protectStaff);

        async function initFilters() {
            const date = day(config.pendingDay || config.workDate), ym = month(config.ym);
            const january = (w.systemYear ? new Date().getFullYear() : date.slice(0,4))+'-01-01';
            const start = w.singleDay ? date : w.calendarYear ? january : date.slice(0,8)+'01';
            const firstMonth = w.firstMonth || (w.hireMonth && config.hireMonth);
            const defaults = {fymd:start,tymd:date,ymd:w.firstDay?january:date,ym,
                fr_ym:firstMonth ? month(firstMonth) : w.yearStart ? january.slice(0,7) : ym,
                to_ym:ym,yyyy:date.slice(0,4)};
            for (const [key,param] of Object.entries(dateIds)) {
                const input = find('#'+key);
                if (input) input.value = defaults[param];
            }
            const cal = window.AamsCalendar;
            if (find('#filterFYmd')) cal?.initRange('filterFYmd','filterTYmd',{
                pane,initialFYmd:start,initialTYmd:date,preserveSameDay:true,onSelect:reset
            });
            if (find('#filterYmd')) cal?.init('filterYmd',{pane,initialYmd:defaults.ymd,onSelect:reset});
            for (const id of ['filterYm','filterFMm','filterTMm']) {
                const input = find('#'+id+'[type=text]');
                if (input) cal?.init(id,{pane,mode:'month',initialYm:input.value,onSelect:reset});
            }
            await loadFilterOptions();
        }

        async function loadFilterOptions(preserveStaff = false) {
            await Promise.all(selects.map(async (el,i) => {
                const opt = w.options[i];
                el.closest('.filter-item').hidden = !opt;
                if (!opt || opt.deferred) return;
                if (config.departments && i===1) {
                    const items=config.departments.map(code=>({code,name:config.departmentNames?.[code]||code}));
                    window.f_dddwctl.create2ColSelect(el,items,{defaultVal:config.departments[0],onSelect:reset});
                    return;
                }
                const personal = !opt.department && /sb_cd|^dddw$|dddw2 \| dddw/.test(opt.id);
                const def = preserveStaff && opt.staffByMonth && !config.ownOnly && el.value
                    ? el.value : opt.def==='user' || (personal && config.ownOnly) ? config.user : opt.def;
                const comparison = opt.excludeLastDay ? '>' : '>=';
                const ym = opt.staffByMonth && find('#filterYm').value.replace('-', '');
                if (opt.staffByMonth && !/^\d{4}(0[1-9]|1[0-2])$/.test(ym)) throw new Error('조회월을 확인하세요.');
                const where = opt.staffByMonth
                    ? "(out_ymd is null OR last_day(add_months(out_ymd,1)) >= last_day(to_date('"+ym+"01','yyyymmdd')))"
                    : personal ? (w.currentStaff?'out_ymd is null':
                    "(out_ymd is null OR last_day(add_months(out_ymd,1)) "+comparison+" to_date('"+config.workDate+"','yyyymmdd'))") : '';
                await window.f_dddwctl(el,opt.id,config.corp,opt.add,opt.seq,where,{defaultVal:def,onSelect:reset});
                if (config.ownOnly && personal && el.value!==config.user) {
                    await window.f_dddwctl(el,'dddw | dual',config.corp,config.user+','+config.user+',',1,'',{defaultVal:config.user});
                }
            }));
            protectStaff();
        }

        async function loadCodes(definitions, extra=[]) {
            const cache = new Set(Object.values(definitions).flat().map(c=>c.lookup).filter(Boolean));
            extra.forEach(key=>cache.add(key));
            const group = config.corp;
            await Promise.all([...cache].filter(key=>!lookups.has(key)).map(async key=>{
                const codes = await window.f_dddwctl(key,w.codeSeq?.[key] ?? 1,group,w.codeWhere?.[key] ?? '','');
                if (config.corp===group) lookups.set(key,new Map(codes.map(c=>[String(c.code),c.name])));
            }));
        }

        function params() {
            const p = {corpGr:config.corp,ym:config.ym,ymd:config.workDate};
            for (const [key,param] of Object.entries(dateIds)) {
                const el = find('#'+key);
                if (!el) continue;
                const val = compact(el.value);
                const size = param==='yyyy'?4:param.endsWith('ymd')?8:6;
                if (val.length!==size) throw new Error('조회 일자를 확인하세요.');
                p[param] = val;
            }
            if (p.fymd>p.tymd || p.fr_ym>p.to_ym) throw new Error('조회 시작일이 종료일보다 늦습니다.');
            selects.forEach((el,i)=>{
                if (w.options[i]) p[i===0?'dddw':'dddw2'] = el.value;
            });
            if (find('#stockKind')) p.sangp_gb=find('#stockKind').value;
            return p;
        }
        async function fetchData(kind, p, signal, id=config.id) {
            if (id==='w_ibs23b' && pane.dataset.pgmNo) p={...p,pgmNo:pane.dataset.pgmNo};
            const url = '/api/internalcontrol/'+kind+'/'+id+'?'+new URLSearchParams(p);
            const res = await fetch(url,{signal,cache:'no-store'});
            if (!res.ok) throw new Error(res.status===403?'조회 권한이 없습니다.':'조회에 실패했습니다. ('+res.status+')');
            return res.json();
        }

        async function saveChanges(cud,condition,isCurrent,reload,confirmation) {
            if (!canSave()) return;
            const changes=cud.getChanges({clean:false});
            const signatures=confirmation?.getChanges({clean:false}).updates || [];
            if (!changes.hasChanges && !signatures.length) return notify(new Error('변경된 자료가 없습니다.'));
            const body=[];
            for (const [op,rows] of [['D',changes.deletes],['U',changes.updates],['C',changes.inserts],['U',signatures]]) {
                for (const row of rows) {
                    const values=Object.fromEntries(Object.entries(row).filter(([k,v])=>!k.startsWith('_')
                        && ['string','number'].includes(typeof v)).map(([k,v])=>[k,String(v)]));
                    body.push({rowStatus:op,values});
                }
            }
            saving=true;
            try {
                const headers={'Content-Type':'application/json','X-Pgm-Id':config.id.toUpperCase()};
                if (find('#filterYmd')) headers['X-AAMS-Filter-Ymd']=condition.ymd;
                if (condition.fymd) headers['X-AAMS-Filter-FYmd']=condition.fymd;
                if (condition.tymd) headers['X-AAMS-Filter-TYmd']=condition.tymd;
                const query=new URLSearchParams({corpGr:config.corp});
                if (config.id==='w_ibs23b' && pane.dataset.pgmNo) query.set('pgmNo',pane.dataset.pgmNo);
                const res=await fetch('/api/internalcontrol/save/'+config.id+'?'+query,{
                    method:'POST',headers,body:JSON.stringify(body)
                });
                if (res.status===422 && config.id==='w_ibs21b') throw new Error('이전 해당 계좌정보가 없으니 확인바랍니다.');
                if (!res.ok) throw new Error(res.status===403?'저장 권한이 없습니다.':res.status===409
                    ?'자료가 변경되었습니다. 다시 조회하세요.':'필수 항목과 입력값을 확인하세요. 저장하지 못했습니다.');
                if (!isCurrent()) return;
                cud.reset();
                confirmation?.reset();
                window.showToast?.('저장되었습니다.','success');
                await reload();
            } catch(err) {notify(err);}
            finally {saving=false;}
        }
        return {find, pane, notify, columns, groupTotals, formLayout, initFilters, loadFilterOptions, params, loadCodes, bindFiles, bindInspectionDetail, bindRange, bindGenerate,
            lookups, fetchData, canSave, saveChanges};
    }
    const excelName = config => config.window.title.replace(/[\\/:*?"<>|]/g,'_')+'.xlsx';
    return {create, compact, dot, day, excelName};
})();
