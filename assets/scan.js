// Adapter for one foreground QR request. No native object, login or payment functions.
(function () {
    'use strict';
    // -1: unsupported/waiting for the menu, -2: installation failed,
    //  0: camera callback available, positive: one pending user request.
    function allowed() {
        const path = location.pathname;
        if (location.origin === 'https://wx.zhinengxiyifang.cn')
            return /^\/static\/(?:washer|hairdryer)-h5\/wechatWorkH5\/(?:latest|[vV]?[0-9]+\.[0-9]+\.[0-9]+)\/(?:index\.html)?$/.test(path);
        if (location.origin !== 'https://static.ujing.com.cn') return false;
        if (/^\/h5\/(?:shower|water)-h5\/wechatWorkH5\/(?:latest|[vV]?[0-9]+\.[0-9]+\.[0-9]+)\/(?:index\.html)?$/.test(path))
            return true;
        if (!path.startsWith('/h5/shower-h5/wechatWorkH5/') || typeof document === 'undefined') return false;
        const menu = document.querySelector('#app .menu');
        const version = document.querySelector('#app .version');
        return !!(menu && version && menu.textContent.includes('扫码洗') &&
            menu.textContent.includes('公共浴室') && /版本号\s*[:：]\s*V\d+\.\d+\.\d+/.test(version.textContent));
    }
    if (top !== self || !allowed()) return -1;
    if (window.__qmDevice) return window.__qmDevice.poll();

    let pending = null, sequence = 0;
    function finish(id, code) {
        if (!pending || pending.id !== id) return false;
        if (!allowed() || pending.href !== location.href || Date.now() > pending.until) {
            pending = null;
            return false;
        }
        const opt = pending.options;
        pending = null;
        const response = code ? {errMsg:'scanQRCode:ok', resultStr:code} :
            {errMsg:'scanQRCode:cancel', message:'已取消扫码'};
        try {
            if (code) opt.success(response);
            else if (typeof opt.cancel === 'function') opt.cancel(response);
            // Hair and drinking water redirect to a separate campus scanner
            // on SDK failure. A user cancellation must not trigger that redirect.
            // Keep the original fail-only completion for shower and laundry.
            else if (typeof opt.fail === 'function' &&
                !/^\/(?:static\/hairdryer|h5\/water)-h5\//.test(location.pathname)) opt.fail(response);
        } finally {
            if (typeof opt.complete === 'function') opt.complete(response);
        }
        return true;
    }
    function scan(options) {
        if (!allowed() || !options || options.needResult !== 1 || typeof options.success !== 'function') return;
        if (pending && Date.now() <= pending.until) return;
        pending = {id: ++sequence, until: Date.now() + 90000, href: location.href, options};
    }
    // Hair and water configure the QR API on page load, shower on tap.
    // The one-shot callback also works for pages calling scanQRCode directly.
    // This small adapter only supports that one local capability. Never claim that
    // login, payment, Bluetooth or other platform APIs succeeded.
    const adapters = new WeakMap();
    function attach(api) {
        if (!api || typeof api !== 'object') return;
        if (!adapters.has(api)) {
            let qrOnly = false;
            const config=api.config, ready=api.ready;
            const setup = function(opts) {
                const list = opts && opts.jsApiList;
                qrOnly = Array.isArray(list) && list.length===1 && list[0]==='scanQRCode';
                if (!qrOnly && typeof config==='function') return config.apply(this, arguments);
            };
            const onReady = function(callback) {
                if (!qrOnly) {
                    if (typeof ready==='function') return ready.apply(this, arguments);
                    return;
                }
                qrOnly=false;
                if (typeof callback==='function') Promise.resolve().then(()=>{
                    if (allowed()) callback();
                });
            };
            api.config=setup;
            api.ready=onReady;
            if(typeof api.error!=='function') api.error=function(){};
            adapters.set(api,{setup,onReady});
        }
        if (api.scanQRCode !== scan) api.scanQRCode=scan;
    }
    function poll() {
        if (!allowed()) return -1;
        if (pending && (pending.href !== location.href || Date.now() > pending.until)) pending = null;
        // Keep all authentication, session handling, business rules and checkout in the service page.
        try {
            if (!window.wx) window.wx=window.jWeixin || {};
            attach(window.wx);
            if (window.jWeixin && window.jWeixin!==window.wx) attach(window.jWeixin);
            const installed = adapters.get(window.wx);
            if (!installed || window.wx.scanQRCode !== scan || window.wx.config !== installed.setup ||
                window.wx.ready !== installed.onReady) return -2;
        } catch (ignore) { return -2; }
        return pending ? pending.id : 0;
    }
    Object.defineProperty(window, '__qmDevice', {value: Object.freeze({poll,finish})});
    // A site script may replace the global between polls. Restore the QR
    // callback before the original click handler tests window.wx.
    if (typeof window.addEventListener === 'function') window.addEventListener('click',poll,true);
    return poll();
})()
