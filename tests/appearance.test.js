'use strict';
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');

const read = file => fs.readFileSync('assets/' + file, 'utf8');
const source = read('appearance.js'), css = read('appearance.css'), campus = read('campus.svg');
const location = {protocol:'http:', host:'yktfwpt.wbu.edu.cn', pathname:'/plat/shouyeUser'};
const win = {};
const nodes = [];
function element(cls) {
    const attrs = new Map();
    const el = {
        children:[], classList:{contains:s => s===cls},
        setAttribute:(k,v)=>attrs.set(k,v), getAttribute:k=>attrs.get(k),
        hasAttribute:k=>attrs.has(k), removeAttribute:k=>attrs.delete(k),
        value:k=>attrs.get('data-wp-'+k)
    };
    nodes.push(el);
    return el;
}
const item = textContent => Object.assign(element('van-grid-item'),{
    querySelector:selector => selector==='.text-ellipsis' ? {textContent} : null
});
const html=element(), head=element(), root=element(), grid=element(), group=element('recommends');
head.children=[{},{}];
head.textContent='挂失·解挂 语言设置';
grid.parentElement=group;
grid.children=['账户充值','U净吹风机','U净洗衣机','北校区洗浴','U净饮水机',
    '网费','U净洗鞋机','自来水费','U净烘干机','电费'].map(item);
root.querySelector=s=>s==='.fixed-head .search-bar'?head:null;
root.querySelectorAll=()=>[grid];
let style, observer, visible, reads=0, hour=9, appended=0;
const document={
    documentElement:html, body:{}, head:{appendChild(el){style=el;appended++;}},
    createElement(t){assert.equal(t,'style');return {remove(){style=null;}};},
    getElementById(){reads++; return root;},
    querySelectorAll:s=>s.startsWith('.my-tabbar')?[]:nodes,
    addEventListener(name,fn){assert.equal(name,'visibilitychange'); visible=fn;},
    removeEventListener(){visible=null;}
};
const ctx={location,window:win,top:win,document,
    MutationObserver:class {
        constructor(cb){observer=cb;}
        observe(target){assert.equal(target,document.body);}
        disconnect(){observer=null;}
    },
    Date:class extends Date {getHours(){return hour;}},
    requestAnimationFrame:fn=>{fn();return 0;}
};
const apply=vm.runInNewContext('('+source+')',ctx);
const enable=()=>apply(true,css,campus);

// Never apply a skin on another origin, inside a frame or on other portal paths.
location.host='static.ujing.com.cn'; enable();
location.host='yktfwpt.wbu.edu.cn'; ctx.top={}; enable();
ctx.top=win;location.pathname='/plat/other';enable();
assert.equal(appended,0);
location.pathname='/plat/login';enable();
assert.equal(html.value('screen'),'login');
assert.equal(reads,0);
assert.ok(style.textContent.includes(css));
location.pathname='/plat/shouyeUser'; observer();
assert.equal(grid.value('layout'),'devices');
assert.equal(head.value('greeting'),'早上好');
head.children=[];head.textContent='';observer();
assert.ok(head.value('banner'));
head.children=[{}];head.textContent='新菜单';observer();
assert.equal(head.value('banner'),undefined);
head.children=[{},{}];head.textContent='挂失·解挂 语言设置';observer();
assert.equal(grid.children[3].value('icon'),'shower');
assert.equal(grid.children.filter(it=>it.value('device')).length,6);
hour=20;visible();
assert.equal(head.value('greeting'),'晚上好');
assert.ok(style.textContent.includes(encodeURIComponent('<svg class="evening"')));
enable();
assert.equal(appended,1);

// Leave unexpected entries in the original grid. Never replace the site's buttons.
const original=grid.children.slice();
grid.children.push(item('新增服务')); observer();
assert.equal(grid.value('layout'),undefined);
assert.equal(group.value('group'),undefined);
grid.children.pop();observer();
assert.deepEqual(grid.children,original);
assert.equal(grid.value('layout'),'devices');
location.pathname='/plat/dating';grid.children.splice(3,1);observer();
assert.equal(grid.value('layout'),'services');
apply(false);
assert.equal(html.value('screen'),undefined);
assert.equal(style,null);
assert.equal(observer,null);
assert.equal(visible,null);
assert.equal(grid.value('layout'),undefined);
assert.equal(original[1].value('icon'),undefined);
enable();location.pathname='/plat/other';observer();
assert.equal(style,null);
console.log('Appearance tests passed');
