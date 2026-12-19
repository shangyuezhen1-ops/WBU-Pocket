'use strict';
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const source = fs.readFileSync('assets/scan.js','utf8');
const page = 'https://wx.zhinengxiyifang.cn';
const sample = '/static/washer-h5/wechatWorkH5/latest/index.html';
function run(origin = page, pathname = sample) {
    const win = {wx:{login: 'untouched'},addEventListener(name,fn,capture){
        if(name==='click' && capture) win.beforeClick=fn;
    }};
    let now = 0;
    const ctx = {window:win,top:win,self:win,location:{origin, pathname,href:origin+pathname},Date:{now:()=>now}};
    const poll = () => vm.runInNewContext(source,ctx);
    poll();
    return {win, ctx, poll, expire:()=>{now=91000;}};
}
assert.equal(run(page + '.invalid').win.__qmDevice, undefined);
assert.equal(run(page, '/account/login').win.__qmDevice, undefined);
const shower = 'https://static.ujing.com.cn';
const showerPath = '/h5/shower-h5/wechatWorkH5/latest/index.html';
assert.ok(run(shower,showerPath).win.__qmDevice);
assert.equal(run(shower,sample).win.__qmDevice, undefined);
assert.equal(run(page,showerPath).win.__qmDevice, undefined);
for(const path of ['latest/','1.0.13/index.html','v1.0.13/','V1.0.13/index.html']){
    const variant=run(shower,showerPath.replace('latest/index.html',path));
    assert.equal(variant.poll(),0);
    assert.equal(typeof variant.win.wx.scanQRCode,'function');
}
const alt=run(shower,showerPath.replace('latest','alternate'));
assert.equal(alt.poll(),-1);
assert.equal(alt.win.wx.scanQRCode,undefined);
const fakeUI={'#app .menu':{textContent:'扫码洗 公共浴室'},'#app .version':{textContent:'版本号: V1.0.13'}};
alt.ctx.document={querySelector:q=>fakeUI[q]};
alt.ctx.top={};
assert.equal(alt.poll(),-1);
alt.ctx.top=alt.win;
assert.equal(alt.poll(),0);
alt.win.wx.scanQRCode({needResult:1,success:()=>assert.fail('old route')});
alt.ctx.location.href+='#/different';
assert.equal(alt.win.__qmDevice.finish(1,'fixture'),false);
fakeUI['#app .menu'].textContent='unrelated';
assert.equal(alt.poll(),-1);
const unrelated=run(shower,'/user/login');
unrelated.ctx.document=alt.ctx.document;
fakeUI['#app .menu'].textContent='扫码洗 公共浴室';
assert.equal(unrelated.poll(),-1);
assert.equal(run('http://static.ujing.com.cn',showerPath).poll(),-1);
const locked=run(shower,showerPath);
locked.win.wx=Object.freeze({});
assert.equal(locked.poll(),-2);
const {win,ctx,poll,expire} = run();
let called=0, cancel=0;
assert.equal(win.wx.login,'untouched');
const opt={needResult:1,success:r=>{assert.equal(r.resultStr,'fixture');called++;},cancel:()=>cancel++};
win.wx.scanQRCode(opt);
win.wx.scanQRCode(opt);
assert.equal(poll(),1);
assert.equal(win.__qmDevice.finish(2,'fixture'),false);
assert.equal(win.__qmDevice.finish(1,'fixture'),true);
assert.equal(win.__qmDevice.finish(1,'fixture'),false);
assert.equal(called,1);
win.wx.scanQRCode(opt);
assert.equal(win.__qmDevice.finish(poll(),null),true);
assert.equal(cancel,1);
win.wx.scanQRCode(opt);
ctx.location.origin='http://wx.zhinengxiyifang.cn';
assert.equal(win.__qmDevice.finish(3,'fixture'),false);
ctx.location.origin=page;expire();
assert.equal(win.__qmDevice.finish(3,'fixture'),false);
assert.equal(poll(),0);
assert.equal(called,1);
(async function extra(){
    const hairPath=sample.replace('washer-h5','hairdryer-h5');
    const waterPath=showerPath.replace('shower-h5','water-h5');
    const entries=[
        [page, hairPath, 'http://q.ujing.com.cn/6d/index.html?cd=0123456789012345'],
        [shower, waterPath, 'http://q.ujing.com.cn/ed/index.html?cd=0123456789012345'],
        [page, sample, 'http://app.littleswan.com/u_download.html?type=Ujing&uuid=sample_001']
    ];
    for(const [origin,path,raw] of entries){
        const wrongHost=origin===page ? shower : page;
        for(const bad of [run(wrongHost,path),run(origin,path+'more'),run(origin,path.replace('latest','billing')),
            run(origin.replace('https:','http:'),path),run(origin,path.replace('wechatWorkH5','other'))]){
            assert.equal(bad.poll(),-1);
            assert.equal(bad.win.wx.scanQRCode,undefined);
        }
        for (const variant of [path,path.replace('latest/','1.0.0/'),path.replace('index.html','')]) {
            const client=run(origin,variant);
            const {win,ctx,poll}=client;
            delete win.wx;
            assert.equal(poll(),0);
            if(path===waterPath || path===hairPath){
                // Both services set up the QR API as the home page mounts.
                let ready=false;
                win.wx.config({jsApiList:['scanQRCode']});
                win.wx.ready(()=>{ready=true;});
                win.wx.error(()=>assert.fail('unexpected failure'));
                await Promise.resolve();
                assert.equal(ready,true);
            }
            assert.equal(poll(),0);
            ctx.location.href+='#/home';
            win.beforeClick();
            let received,stopped=0;
            const options={needResult:1,scanType:['qrCode'],success:r=>{received=r.resultStr;},
                cancel:()=>stopped++,fail:()=>assert.fail('failed instead of cancelling')};
            win.wx.scanQRCode(options);
            assert.equal(poll(),1);
            assert.equal(win.__qmDevice.finish(1,null),true);
            assert.equal(stopped,1);
            assert.equal(received,undefined);
            win.wx.scanQRCode(options);
            assert.equal(win.__qmDevice.finish(poll(),raw),true);
            assert.equal(received,raw);
            assert.equal(win.__qmDevice.finish(2,raw),false);
            assert.equal(win.wx.chooseWXPay,undefined);
            if(path===waterPath || path===hairPath){
                let finished=false;
                const direct={needResult:1,scanType:['qrCode'],success:r=>{received=r.resultStr;},
                    fail:()=>assert.fail('must not jump to the school scanner on cancel'),
                    complete:r=>{finished=r.errMsg==='scanQRCode:cancel';}};
                received=undefined;
                win.wx.scanQRCode(direct);
                assert.equal(win.__qmDevice.finish(poll(),null),true);
                assert.equal(finished,true);
                assert.equal(received,undefined);
                win.wx.scanQRCode(direct);
                assert.equal(win.__qmDevice.finish(poll(),raw),true);
                assert.equal(received,raw);
            }
        }
    }
    console.log('Hair dryer, drinking water, laundry: direct scan, initialization, callback and isolation passed.');
    const local=run(shower,showerPath);
    delete local.win.wx;
    local.poll();
    let triggered=0;
    local.win.wx.config({jsApiList:['scanQRCode']});
    local.win.wx.ready(()=>{triggered++;local.win.wx.scanQRCode(opt);});
    await Promise.resolve();
    assert.equal(triggered,1);
    assert.equal(local.poll(),1);
    local.win.__qmDevice.finish(1,null);
    // V1.0.13 tests for window.wx immediately on click, then configures
    // the scanner asynchronously. The page has no cancel callback.
    let showerCancelled=0;
    async function showerTap(){
        local.win.beforeClick();
        assert.ok(local.win.wx,'camera adapter missing on click');
        await Promise.resolve();
        local.win.wx.config({jsApiList:['scanQRCode'],openTagList:['wx-open-launch-weapp']});
        await new Promise((resolve,reject)=>{
            const timer=setTimeout(()=>reject(Error('scanner not ready')),800);
            local.win.wx.ready(()=>{clearTimeout(timer);resolve();});
            local.win.wx.error(reject);
        });
        local.win.wx.scanQRCode({needResult:1,scanType:['qrCode'],success:opt.success,fail:e=>{
            assert.equal(e.errMsg,'scanQRCode:cancel');
            showerCancelled++;
        }});
    }
    delete local.win.wx;
    await showerTap();
    assert.equal(local.win.__qmDevice.finish(local.poll(),null),true);
    assert.equal(showerCancelled,1);
    await showerTap();
    assert.equal(local.win.__qmDevice.finish(local.poll(),'fixture'),true);
    assert.equal(called,2);
    assert.equal(local.win.wx.getLocation,undefined);
    assert.equal(local.win.wx.chooseWXPay,undefined);
    const system=[];
    local.win.wx={config(){system.push('config')},ready(){system.push('ready')}};
    local.poll();
    local.win.wx.config({jsApiList:['pay','scanQRCode']});
    local.win.wx.ready(()=>{throw Error('should not run');});
    assert.deepEqual(system,['config','ready']);
    assert.equal(local.poll(),0);
    assert.equal(local.win.wx.pay,undefined);
    console.log('QR checks passed: V1.0.13 tap, missing SDK, menu detection, navigation, isolation, timeout, cancel and retry.');
})().catch(e=>{console.error(e);process.exitCode=1;});
