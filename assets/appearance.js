// Cosmetic layer. No native interface, cloned buttons, or event forwarding.
(function applyPocketAppearance(enabled, css, campus) {
    'use strict';
    if (window !== top || !/^https?:$/.test(location.protocol) ||
        location.host !== 'yktfwpt.wbu.edu.cn' || !document.head) return;
    const pages = {'/plat/shouyeUser':'home', '/plat/dating':'halls', '/plat/login':'login'};
    const key = '__wbuPocketAppearance';
    const active = window[key];
    if (active) {
        if (enabled && pages[location.pathname]) active.refresh();
        else active.stop();
        return;
    }
    if (!enabled || !pages[location.pathname]) return;

    function image(xml) {
        return 'url("data:image/svg+xml;charset=utf-8,' + encodeURIComponent(xml) + '")';
    }
    function picture(body, from, to) {
        return image('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64">' +
            '<defs><linearGradient id="a" x1=".2" x2=".8" y1="0" y2="1"><stop stop-color="'+from+'"/>' +
            '<stop offset="1" stop-color="'+to+'"/></linearGradient></defs>' +
            '<ellipse cx="32" cy="58" rx="21" ry="3" fill="'+to+'" opacity=".13"/>' +
            '<g stroke-linejoin="round" stroke-linecap="round">'+body+'</g></svg>');
    }
    const art = {
        shower: picture(
            '<path d="M49 55V18c0-14-22-15-22 0v5" fill="none" stroke="#2358cb" stroke-width="6"/>' +
            '<rect x="43" y="42" width="12" height="15" rx="4" fill="#538ffe"/>' +
            '<path d="M11 31c2-19 28-19 31 0" fill="url(#a)"/><rect x="8" y="29" width="37" height="6" rx="3" fill="#3568ec"/>' +
            '<path d="M17 26q2-4 6-5" stroke="#fff" stroke-width="3" fill="none" opacity=".8"/>' +
            '<path d="M16 40l-3 6m14-6v6m10-6 2 6m-18 4-2 5m14-5v5" stroke-width="4" stroke="#38bcec"/>','#8ddaff','#2268ff'),
        washer: picture(
            '<rect x="11" y="6" width="42" height="51" rx="8" fill="url(#a)"/>' +
            '<path d="M11 19h42v-5a8 8 0 00-8-8H19a8 8 0 00-8 8Z" fill="#88ebe5"/>' +
            '<rect x="16" y="11" width="12" height="4" rx="2" fill="#228dba"/><circle cx="45" cy="13" r="3" fill="#fff"/>' +
            '<circle cx="32" cy="37" r="15" fill="#e6ffff"/><circle cx="32" cy="37" r="11.5" fill="#276baf"/>' +
            '<path d="M21 37q5-4 11 0t11 0a11 11 0 01-22 0" fill="#45ccf4"/>' +
            '<path d="M26 33q1-3 5-4" stroke="#c9f5ff" stroke-width="2.5" fill="none"/>','#61e7df','#028eac'),
        hair: picture(
            '<g transform="rotate(-17 32 32)"><path d="M35 31l-1 20q0 8 8 8" stroke="#93553c" stroke-width="3" fill="none"/>' +
            '<rect x="29" y="25" width="13" height="29" rx="5" fill="#ff8559"/><rect x="32" y="39" width="4" height="7" rx="2" fill="#ffebba"/>' +
            '<path d="M11 14l23 1v16L11 34z" fill="#ffbe5f"/><rect x="5" y="12" width="8" height="23" rx="3" fill="#ff9254"/>' +
            '<circle cx="41" cy="23" r="17" fill="url(#a)"/><circle cx="41" cy="23" r="10" stroke="#ffefd9" stroke-width="3" fill="#f77752"/>' +
            '<path d="M38 19v8m6-8v8" stroke="#fff" stroke-width="2.4"/></g>','#ffd17a','#ff7958'),
        water: picture(
            '<rect x="17" y="5" width="30" height="25" rx="8" fill="url(#a)"/>' +
            '<path d="M22 15v-3q0-2 4-2" fill="none" stroke="#dbf8ff" stroke-width="3"/>' +
            '<rect x="11" y="24" width="42" height="33" rx="6" fill="#79b6fe"/>' +
            '<rect x="11" y="24" width="38" height="33" rx="6" fill="#c7e9ff"/>' +
            '<rect x="19" y="30" width="22" height="22" rx="4" fill="#317bdf"/>' +
            '<rect x="24" y="29" width="12" height="6" rx="2" fill="#194eb7"/>' +
            '<path d="M30 37q-5 5-5 8a5 5 0 0010 0q0-3-5-8" fill="#fff"/>' +
            '<circle cx="45" cy="29" r="2" fill="#28c7ac"/>','#84f2fa','#218bff'),
        shoe: picture(
            '<g transform="rotate(-12 32 32)"><path d="M6 24q0-8 6-8l6 5q6 5 12-5l4 1q10 18 21 20 7 2 5 12H5z" fill="url(#a)"/>' +
            '<path d="M5 40q13-4 25 1 12 6 30 0v7q0 5-9 5H9q-5 0-5-5z" fill="#dddfff"/>' +
            '<path d="M6 50h48" stroke="#7771da" stroke-width="4"/><path d="M33 22l-7 6m13 0-6 5" stroke="white" stroke-width="3.5"/>' +
            '<path d="M11 27v7h8" fill="none" stroke="#d8ccff" stroke-width="3"/></g>' +
            '<path d="M48 5l2 7 7 2-7 2-2 7-2-7-6-2 6-2z" fill="#ffb955"/>','#c4afff','#7660e8'),
        dryer: picture(
            '<rect x="11" y="6" width="42" height="51" rx="8" fill="url(#a)"/>' +
            '<path d="M11 19h42v-5a8 8 0 00-8-8H19a8 8 0 00-8 8Z" fill="#ffcf78"/>' +
            '<circle cx="19" cy="13" r="3" fill="#fff"/><path d="M36 13h11" stroke="#df7948" stroke-width="4"/>' +
            '<circle cx="32" cy="37" r="15" fill="#fff3dc"/><circle cx="32" cy="37" r="12" fill="#f37541"/>' +
            '<path d="M26 42c4-5-3-6 1-10m5 10c4-5-3-6 1-10m5 10c4-5-3-6 1-10" fill="none" stroke="#fff" stroke-width="2.3"/>','#ffd587','#ff9c37')
    };
    const paths = {
        scan:'M4 9V6a2 2 0 0 1 2-2h3m6 0h3a2 2 0 0 1 2 2v3m0 6v3a2 2 0 0 1-2 2h-3m-6 0H6a2 2 0 0 1-2-2v-3M2.5 12h19',
        pay:'M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2ZM7 9v6m3-6v6m4-6v6m3-6v4',
        id:'M3 5h18v14H3zM6.5 8.5h3v3h-3zM6 15h5m3-6h4m-4 4h3',
        balance:'M18 8V5a1 1 0 0 0-1.3-1L5 7Q3 7 3 10v7q0 3 3 3h14V8H5m15 4h-4a2 2 0 0 0 0 4h4',
        lock:'M7 10V8a5 5 0 0 1 10 0v2M6 10h12q2 0 2 2v7q0 2-2 2H6q-2 0-2-2v-7q0-2 2-2Zm6 4v3',
        recharge:'M4 5h16q1 0 1 2v10q0 2-2 2H5q-2 0-2-2V7q0-2 1-2Zm0 4h16m-5 3v5m-2.5-2.5h5',
        wifi:'M2.5 8q9.5-8 19 0M6 12q6-5 12 0m-9 4q3-2.5 6 0m-3 3.5h.01',
        drop:'M12 2Q5 11 5 14a7 7 0 0 0 14 0q0-3-7-12ZM9 14q0 2 2 3',
        power:'M13 2 4 14h7l-1 8 10-13h-8z',
        bath:'M18 20V8a4 4 0 0 0-8 0M5 12q0-4 5-4t5 4zM6 16l-1 1m5-1v2m4-2 1 1M8 20v.5m5-.5v.5',
        bill:'M5 3h14v18l-3-2-4 2-4-2-3 2V3zm4 5h6m-6 5h5',
        report:'M12 3l8 3v6q0 6-8 9-8-3-8-9V6zm0 5v4m0 4h.01',
        home:'M3 10 12 3l9 7v9q0 2-2 2h-4v-7H9v7H5q-2 0-2-2z',
        hall:'M4 4h6v6H4zm10 0h6v6h-6zM4 14h6v6H4zm10 0h6v6h-6z',
        feed:'M4 4h16q1 0 1 2v10q0 2-2 2h-5l-4 3v-3H5q-2 0-2-2V6q0-2 1-2ZM8 9h8m-8 4h4',
        me:'M16 7a4 4 0 1 1-8 0 4 4 0 0 1 8 0Zm-12 14q0-7 8-7t8 7'
    };
    function glyph(id, color) {
        return image('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none"><path stroke="'+color+'" stroke-width="1.85" stroke-linecap="round" stroke-linejoin="round" d="'+paths[id]+'"/></svg>');
    }
    const items = new Map([
        ['北校区洗浴','shower'],['U净洗衣机','washer'],['U净吹风机','hair'],
        ['U净饮水机','water'],['U净洗鞋机','shoe'],['U净烘干机','dryer'],
        ['账户充值','recharge'],['网费','wifi'],['自来水费','drop'],['电费','power'],
        ['扫一扫','scan'],['付款','pay'],['认证码','id'],['余额查询','balance'],['修改密码','lock'],
        ['马2-3栋洗浴','bath'],['马1栋洗浴','bath'],['马2-3栋水费','drop'],
        ['账单','bill'],['挂失·解挂','report']
    ]);
    const tabs = new Map([['首页','home'],['大厅','hall'],['动态','feed'],['我的','me']]);
    const style=document.createElement('style');
    style.id='wp-local-style';
    const colors = {recharge:'#306be7',wifi:'#8953d7',drop:'#0397b1',power:'#d67d00',bath:'#3269cc'};
    let rules='';
    Object.entries(art).forEach(([id,icon],i)=>{
        rules+='[data-wp-icon="'+id+'"]{--wp-img:'+icon+';--wp-rank:'+(i+1)+'}';
    });
    for (const id of Object.keys(paths)) {
        const isTab=[...tabs.values()].includes(id);
        const normal=glyph(id, isTab?'#70849d':(colors[id]||'#3267d9'));
        rules+='[data-wp-icon="'+id+'"]{--wp-img:'+normal+'}';
        if (isTab) rules+='.van-tabbar-item--active[data-wp-icon="'+id+'"]{--wp-img:'+glyph(id,'#2461eb')+'}';
    }
    let evening;
    function setSky(hour){
        const dusk=hour<6 || hour>=18;
        if(evening===dusk)return;
        evening=dusk;
        const scene=dusk?campus.replace('<svg ', '<svg class="evening" '):campus;
        style.textContent='html[data-wp-screen]{--wp-campus:'+image(scene)+'}'+rules+css;
    }
    document.head.appendChild(style);

    const html=document.documentElement;
    const mark=(el,field,value)=>{
        const name='data-wp-'+field;
        if (value) {
            if(el.getAttribute(name)!==value) el.setAttribute(name,value);
        } else if(el.hasAttribute(name)) el.removeAttribute(name);
    };
    const groups = ['shower','washer','hair','water','shoe','dryer'];
    let scheduled=0;
    function refresh() {
        const page=pages[location.pathname];
        if (!page) { stop(); return; }
        mark(html,'screen',page);
        const date=new Date(), h=date.getHours();
        setSky(h);
        // The login view uses only static CSS. Never inspect a form or profile.
        if(page==='login')return;
        const root=document.getElementById(page);
        if(!root)return;
        const head=root.querySelector('.fixed-head .search-bar');
        if(head){
            const hasActions=head.children.length===2 && head.textContent.includes('语言设置') && head.textContent.includes('挂失');
            // Reserve space while the portal loads its two shortcuts asynchronously.
            const banner=hasActions || (head.children.length===0 && !head.textContent.trim());
            mark(head,'banner',banner?'on':'');
            if(banner){
                mark(head,'greeting',h<6?'夜深了':h<11?'早上好':h<14?'中午好':h<18?'下午好':'晚上好');
                mark(head,'date',(date.getMonth()+1)+'月'+date.getDate()+'日  ·  星期'+'日一二三四五六'[date.getDay()]);
            }else{
                mark(head,'greeting','');
                mark(head,'date','');
            }
        }
        for(const grid of root.querySelectorAll('.recommends > .van-grid, .x-van-grid')){
            const unique=new Set();
            let devices=0;
            for(const el of grid.children){
                if(!el.classList.contains('van-grid-item'))continue;
                const title=el.querySelector('.text-ellipsis');
                const icon=title && items.get(title.textContent.replace(/\s+/g,''));
                mark(el,'icon',icon);
                mark(el,'device',groups.includes(icon)?'on':'');
                if(groups.includes(icon))devices++;
                unique.add(icon);
            }
            // Group only the known set. A new item from school must stay visible.
            const split=page==='home' && grid.children.length===10 && devices===6 &&
                unique.size===10 && ['recharge','drop','power','wifi'].every(k=>unique.has(k));
            const local=page==='home' && grid.children.length===4 && unique.size===2 &&
                unique.has('bath') && unique.has('drop');
            let layout=split?'devices':local?'other':'';
            const known=unique.size===grid.children.length && !unique.has(null) && !unique.has(undefined);
            if(page==='halls' && known && unique.has('bill') && grid.children.length===5)layout='cards';
            if(page==='halls' && known && devices===5 && grid.children.length===9)layout='services';
            mark(grid,'layout',layout);
            if(grid.parentElement.classList.contains('recommends'))
                mark(grid.parentElement,'group',split || local?'yes':'');
        }
        for(const el of document.querySelectorAll('.my-tabbar .van-tabbar-item')){
            const name=el.querySelector('.van-tabbar-item__text');
            mark(el,'icon',name && tabs.get(name.textContent.trim()));
        }
    }
    function defer(){
        if(!scheduled)scheduled=requestAnimationFrame(()=>{scheduled=0;refresh();});
    }
    const observer=new MutationObserver(defer);
    function stop(){
        observer.disconnect();
        document.removeEventListener('visibilitychange',defer);
        if(scheduled)cancelAnimationFrame(scheduled);
        style.remove();
        html.removeAttribute('data-wp-screen');
        for(const el of document.querySelectorAll('[data-wp-icon],[data-wp-banner],[data-wp-layout],[data-wp-group],[data-wp-greeting]')){
            for(const attr of ['icon','device','banner','layout','greeting','date','group']) mark(el,attr,'');
        }
        delete window[key];
    }
    window[key]={refresh,stop};
    try {
        refresh();
        // Vue may replace #app itself on first render. Observe the stable
        // document body so asynchronously loaded menus also receive their icons.
        observer.observe(document.body, {childList:true,subtree:true,characterData:true});
        document.addEventListener('visibilitychange',defer);
    } catch(e) { stop(); }
})
