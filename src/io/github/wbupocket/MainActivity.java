package io.github.wbupocket;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** An independent window for the live site. Account and payment UI stay with the website. */
public final class MainActivity extends Ui {
    private static final int CAMERA_REQUEST=41, SCAN=42, TEST=43;
    private LinearLayout root;
    private TextView location, menu, section, scanBadge;
    private LinearLayout identity;
    private String styleSource;
    private boolean styled;
    private ProgressBar progress;
    private WebView web;
    private String scanner;
    private boolean visible, checking, scanning, testing, signedIn;
    // Read by WebView's request thread. Never persisted or shared across visits.
    private volatile boolean controlVisit;
    private AlertDialog controlDialog;
    private int probeId, homeCheck;
    private boolean checkingProfile;
    private int generation, request, requestPage;
    private static final int WAITING=-1, FAILED=-2, READY=0;
    private int adapter=WAITING, checkSerial;
    private long lastTouch, requestedAt;
    private String requestUrl;
    private AlertDialog decision;
    private static final String INSECURE_NOTICE =
        "一卡通和部分学校登录页面使用 HTTP，页面和登录信息可能被窃取或篡改。请在校园网内核对地址，仅在可信的 HTTPS 页面输入密码。遇到证书警告或仅有明文登录时请退出。";
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        root=box(true);root.setBackgroundColor(PAPER);
        LinearLayout bar=box(false);bar.setBackgroundColor(WHITE);pad(bar,12,3);
        ImageView mark=new ImageView(this);
        mark.setImageResource(getApplicationInfo().icon);
        bar.addView(mark,dp(35),dp(35));
        identity=box(true);pad(identity,9,5);identity.setGravity(Gravity.CENTER_VERTICAL);
        identity.setMinimumHeight(dp(48));
        section=label("武商一卡通",16,INK,true);
        location=label("轻版",11,SLATE,false);
        for(TextView row:new TextView[]{section,location}){
            row.setSingleLine(true);row.setEllipsize(android.text.TextUtils.TruncateAt.END);
            identity.addView(row,MATCH,WRAP);
        }
        bar.addView(identity,flex());
        scanBadge=label("",11,0xff087858,true);scanBadge.setVisibility(View.GONE);
        pad(scanBadge,8,5);scanBadge.setSingleLine(true);
        bar.addView(scanBadge,WRAP,WRAP);
        menu=button("•••",INK,0x00000000,v->options());menu.setContentDescription("更多选项");
        menu.setTextSize(16);menu.setLetterSpacing(.08f);pad(menu,0,0);
        bar.addView(menu,dp(48),dp(48));
        root.addView(bar,MATCH,WRAP);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(BLUE));
        progress.setMax(100);progress.setVisibility(View.INVISIBLE);root.addView(progress,MATCH,dp(2));
        setContentView(root);inset(root,false);
        try{scanner=readText("scan.js");}catch(IOException ignored){scanner="-2";}
        styled=getPreferences(0).getBoolean("styled",true);
        try{
            styleSource="("+readText("appearance.js")+")(";
            styleSource+="true,"+JSONObject.quote(readText("appearance.css"))+","
                +JSONObject.quote(readText("campus.svg"))+")";
        }catch(IOException ignored){styleSource=null;}
        if(getPreferences(0).getBoolean("informed",false))createBrowser();
        else welcome();
    }
    private String readText(String file) throws IOException {
        try(InputStream in=getAssets().open(file); ByteArrayOutputStream b=new ByteArrayOutputStream()){
            byte[] buf=new byte[2048]; int n;
            while((n=in.read(buf))!=-1)b.write(buf,0,n);
            return new String(b.toByteArray(), StandardCharsets.UTF_8);
        }
    }
    private void welcome(){
        menu.setVisibility(View.INVISIBLE);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        LinearLayout content=box(true);content.setGravity(Gravity.CENTER_VERTICAL);pad(content,24,28);
        scroll.addView(content,MATCH,WRAP);
        content.addView(label("用本人的校园账号登录",23,INK,true));
        gap(content,11);
        TextView intro=label("这是非官方轻版，使用学校原登录页。轻版不代填账号，也不保存你的密码。",15,SLATE,false);
        intro.setLineSpacing(0,1.3f);content.addView(intro);gap(content,26);
        LinearLayout note=box(true);pad(note,18,16);note.setBackground(shape(0xfffff3df,18));
        note.addView(label("请留意登录页地址",15,0xff874306,true));gap(note,6);
        TextView warning=label(INSECURE_NOTICE,14,0xff74451a,false);
        warning.setLineSpacing(0,1.25f);note.addView(warning);
        content.addView(note,MATCH,WRAP);gap(content,26);
        content.addView(button("查看学校登录页",WHITE,BLUE,v->{
            v.setEnabled(false);getPreferences(0).edit().putBoolean("informed",true).apply();
            root.removeView(scroll);createBrowser();
        }),MATCH,WRAP);
        gap(content,6);content.addView(button("退出",SLATE,0,v->finish()),MATCH,WRAP);
        root.addView(scroll,fill());
    }
    // Apply only on the public portal's presentation routes. U净 and sign-in
    // providers remain independent. The toggle does not reload the page.
    private void refreshStyle(){
        if(web==null || styleSource==null || !Route.campus(web.getUrl()))return;
        String url=web.getUrl();
        if(styled && (Route.home(url) || Route.login(url) || Route.portalPath(url,"/plat/dating"))){
            web.evaluateJavascript(styleSource,null);
        }else{
            web.evaluateJavascript("if(window.__wbuPocketAppearance)window.__wbuPocketAppearance.stop()",null);
        }
    }
    @SuppressLint({"SetJavaScriptEnabled","ClickableViewAccessibility"})
    private void createBrowser(){
        menu.setVisibility(View.VISIBLE);
        WebView w=new WebView(this);
        web=w;
        w.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        w.setFilterTouchesWhenObscured(true);
        WebSettings settings=w.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setGeolocationEnabled(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSafeBrowsingEnabled(true);
        settings.setSupportMultipleWindows(false);
        // The one WebView has a private app profile, isolated from other browsers.
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(w,false);
        w.setOnTouchListener((v,e)->{
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN && signedIn && Route.canCheckScanner(w.getUrl()))
                schedule();
            if(e.getActionMasked()==MotionEvent.ACTION_UP) lastTouch=SystemClock.elapsedRealtime();
            return false;
        });
        w.setWebChromeClient(new WebChromeClient(){
            @Override public void onProgressChanged(WebView view,int value){
                if(view!=web)return;
                progress.setProgress(value);
                progress.setVisibility(value>=100?View.INVISIBLE:View.VISIBLE);
            }
            @Override public void onPermissionRequest(PermissionRequest req){req.deny();}
            @Override public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback cb){
                cb.invoke(origin,false,false);
            }
        });
        w.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest r){
                if(view!=web)return true;
                if(!r.isForMainFrame())return !"https".equals(r.getUrl().getScheme()) &&
                    !"http".equals(r.getUrl().getScheme()) && !"about".equals(r.getUrl().getScheme());
                Uri dest=r.getUrl();
                if(Route.control(dest.toString())){
                    if(!signedIn){goLogin();return true;}
                    if(controlVisit && Route.control(view.getUrl()))return false;
                    if(!Route.campus(view.getUrl()) || !"GET".equals(r.getMethod())){
                        blocked(dest);return true;
                    }
                    askControl(view,dest);
                    return true;
                }
                if(!signedIn && Route.scanner(dest.toString())){goLogin();return true;}
                if(Route.checked(dest.toString())!=null)return false;
                blocked(r.getUrl());
                return true;
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req){
                Uri dest=req.getUrl();
                boolean outsideControl=Route.CONTROL.equalsIgnoreCase(dest.getHost())
                    && (!controlVisit || !Route.control(dest.toString()));
                if(outsideControl || (req.isForMainFrame() && Route.checked(dest.toString())==null))
                    return new WebResourceResponse("text/plain","UTF-8",403,"Forbidden",
                        java.util.Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
                return null;
            }
            @Override public void onPageStarted(WebView view,String url,Bitmap icon){
                if(view!=web)return;
                generation++; lastTouch=0; cancelDecision(); resetRequest();
                resetAdapter();
                if(controlDialog!=null){controlDialog.dismiss();controlDialog=null;}
                if(!Route.control(url))controlVisit=false;
                if(Route.checked(url)==null || (Route.control(url) && !(signedIn && controlVisit))){
                    view.stopLoading();blocked(Uri.parse(url));return;
                }
                showOrigin(url);
            }
            @Override public void onPageCommitVisible(WebView view,String url){
                if(view!=web)return;
                refreshStyle();
                // Install as soon as the new main document is available. Images
                // and analytics can delay onPageFinished long after a tap is possible.
                resetAdapter();
                schedule();
            }
            @Override public void doUpdateVisitedHistory(WebView view,String url,boolean reload){
                if(view!=web)return;
                showOrigin(url);
                refreshStyle();
                schedule();
            }
            @Override public void onPageFinished(WebView view,String url){
                if(view!=web)return;
                // The SPA sometimes rewrites its URL before this callback.
                if(url.equals(view.getUrl()))showOrigin(url);
                refreshStyle();
                schedule();
            }
            @Override public void onReceivedSslError(WebView view,SslErrorHandler h,SslError e){
                h.cancel();if(view==web)hint("证书校验失败，已取消连接。请核对校园网状态");
            }
            @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError err){
                if(v==web && r.isForMainFrame()){
                    probeId++; checkingProfile=false;v.setVisibility(View.VISIBLE);
                    location.setText("加载失败 · 点右侧菜单重试");
                    hint("无法打开服务，请检查网络和校园网连接");
                }
            }
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse e){
                if(v==web && r.isForMainFrame() && e.getStatusCode()>=400){
                    probeId++;checkingProfile=false;v.setVisibility(View.VISIBLE);
                    explain("学校服务暂时不可用","页面返回 "+e.getStatusCode()+"。请连接校园网后重试，或从右上角菜单返回学校登录页。");
                }
            }
        });
        root.addView(w,fill());
        signedIn=false;
        if(getPreferences(0).getBoolean("returning",false))checkAccount();
        else goLogin();
    }
    private void goLogin(){
        if(web==null)return;
        controlVisit=false;
        signedIn=false;checkingProfile=false;probeId++;homeCheck++;
        web.setVisibility(View.VISIBLE);
        web.loadUrl(Route.LOGIN);
    }
    private void checkAccount(){
        if(web==null || checkingProfile)return;
        beginCheck();
        web.loadUrl(Route.CHECK);
    }
    private void beginCheck(){
        checkingProfile=true;
        int n=++probeId;
        location.setText("正在等待学校确认登录状态");
        web.setVisibility(View.INVISIBLE);
        root.postDelayed(()->{
            if(web!=null && checkingProfile && n==probeId)goLogin();
        },12000);
    }
    // Leave credentials and the session entirely in the school portal. Only inspect
    // the public route and whether the protected view mounted, never user values.
    private void checkRendered(int n){
        if(web==null || n!=probeId || !checkingProfile || !Route.profile(web.getUrl()))return;
        web.evaluateJavascript("(function(){const el=document.getElementById('app');"
            +"return location.pathname==='/plat/user/profile' && !!el && "
            +"!!el.querySelector('#profile .van-cell');})()",value->{
            if(web==null||n!=probeId||!checkingProfile||!Route.profile(web.getUrl()))return;
            if(!"true".equals(value)){root.postDelayed(()->checkRendered(n),350);return;}
            checkingProfile=false;probeId++;signedIn=true;
            getPreferences(0).edit().putBoolean("returning",true).apply();
            web.clearHistory();
            web.loadUrl(Route.HOME);
        });
    }
    private void askControl(WebView view,Uri dest){
        if(controlDialog!=null && controlDialog.isShowing())return;
        final int page=generation;
        controlDialog=new AlertDialog.Builder(this).setTitle("智能控水 · 未加密连接")
            .setMessage(Route.CONTROL_AUTHORITY+"\n\n学校的智能控水页使用 HTTP，账号信息和操作可能被他人查看或修改。请勿输入密码。轻版不向此页面提供相机扫码，页面如有「设备码」可自行核对后使用。")
            .setNegativeButton("返回",null).setPositiveButton("仅本次打开",(d,w)->{
                if(web!=view || !signedIn || page!=generation || !Route.campus(view.getUrl()))return;
                controlVisit=true;
                view.loadUrl(dest.toString());
            }).show();
        controlDialog.getButton(AlertDialog.BUTTON_POSITIVE).setFilterTouchesWhenObscured(true);
    }
    private void blocked(Uri u){
        String host=u.getHost();
        if(host==null || !host.matches("[a-zA-Z0-9.-]{1,90}"))host="外部应用或地址";
        explain("已阻止外部跳转",host+"\n轻版只在应用内打开已支持的学校与 U净 页面，不会启动微信或企业微信。");
    }
    private void showOrigin(String url){
        URI u=Route.checked(url);
        if(u==null)return;
        boolean secure="https".equals(u.getScheme());
        if(Route.login(url) || Route.IDS.equals(u.getHost())){
            signedIn=false;checkingProfile=false;probeId++;
            getPreferences(0).edit().remove("returning").apply();
        }
        if(!signedIn && Route.home(url)){
            // Give the school's single-page app time to finish its sign-in redirect.
            web.setVisibility(View.INVISIBLE);
            int nav=++homeCheck;
            root.postDelayed(()->{
                if(web!=null && !signedIn && nav==homeCheck && Route.home(web.getUrl()))checkAccount();
            },650);
            return;
        }
        if(!signedIn && Route.profile(url)){
            if(!checkingProfile)beginCheck();
            web.setVisibility(View.INVISIBLE);
            int n=probeId;
            root.postDelayed(()->checkRendered(n),600);
            return;
        }
        if(!signedIn && (Route.UJ.equals(u.getHost()) || Route.SHOWER.equals(u.getHost()) || Route.CONTROL.equals(u.getHost()))){goLogin();return;}
        if(!Route.CONTROL.equals(u.getHost()))controlVisit=false;
        web.setVisibility(View.VISIBLE);
        renderOrigin(u);
        identity.setOnClickListener(v->explain(u.getRawAuthority(),secure?
            "连接使用 HTTPS。请在原页面核对账号、设备和费用。":INSECURE_NOTICE));
    }
    private void renderOrigin(URI u){
        location.setTextColor("https".equals(u.getScheme())?0xff12684f:0xff8a4a0c);
        boolean service=Route.SHOWER.equals(u.getHost()) || Route.UJ.equals(u.getHost());
        if(service) {
            String name=Route.service(u.toString());
            section.setText(name.isEmpty()?"U净服务":Route.WASH.equals(name)?"U净洗护":name);
        }else if(Route.CONTROL.equals(u.getHost()))section.setText("智能控水");
        else if(Route.IDS.equals(u.getHost()))section.setText("统一身份认证");
        else section.setText("武商一卡通");
        scanBadge.setVisibility(service && signedIn?View.VISIBLE:View.GONE);
        if(service && signedIn){
            scanBadge.setText(adapter==READY?"扫码就绪":adapter==FAILED?"扫码异常":"等待扫码页");
            int fg=adapter==READY?0xff067354:adapter==FAILED?0xff993f22:0xff3e5980;
            int bg=adapter==READY?0xffdcf8ef:adapter==FAILED?0xffffede1:0xffecf2fd;
            scanBadge.setTextColor(fg);
            tap(scanBadge,shape(bg,20),20,v->scanInfo());
        }
        location.setText(("https".equals(u.getScheme())?"HTTPS  ·  ":"HTTP 未加密  ·  ")+u.getRawAuthority());
    }
    private void adapterStatus(int next){
        if(adapter==next)return;
        adapter=next;
        URI u=web==null?null:Route.checked(web.getUrl());
        if(u!=null && (Route.SHOWER.equals(u.getHost()) || Route.UJ.equals(u.getHost())))renderOrigin(u);
    }
    private void scanInfo(){
        String url=web.getUrl();
        String route=Route.scanner(url)?Route.service(url):Route.showerCandidate(url)?"识别淋浴菜单":"未匹配入口";
        String status=adapter==READY?"扫码就绪，点原页面的扫码按钮即可。":
            adapter==FAILED?"扫码组件加载失败。请更新系统 WebView 后重试。":
            "等待扫码页。请从一卡通的对应设备入口进入 U净，等页面显示完整后再试。";
        new AlertDialog.Builder(this).setTitle("扫码诊断 · 0.1.3")
            .setMessage(route+"\n"+status+"\n\n仅检查本机扫码功能，不会下单。反馈时只需提供这里的状态，请勿发送登录链接或设备码。")
            .setPositiveButton("重新检测",(d,w)->schedule()).setNegativeButton("关闭",null).show();
    }
    private void options(){
        if(web==null)return;
        PopupMenu popup=new PopupMenu(this, menu);
        String[] names={signedIn?"返回首页":"返回学校登录页","刷新当前页","离线验码","退出并切换账号","关于轻版"};
        for(int i=0;i<names.length;i++)popup.getMenu().add(0,i+1,i,names[i]);
        URI u=Route.checked(web.getUrl());
        if(signedIn && u!=null && (Route.SHOWER.equals(u.getHost()) || Route.UJ.equals(u.getHost())))
            popup.getMenu().add(0,6,5,"扫码诊断");
        if(styleSource!=null && u!=null && Route.PORTAL.equals(u.getHost()))
            popup.getMenu().add(0,7,6,styled?"切换原版网页":"使用美化界面");
        popup.setOnMenuItemClickListener(item->{
            if(web==null)return false;
            switch(item.getItemId()){
                case 1: if(signedIn)web.loadUrl(Route.HOME);else goLogin();break;
                case 2: web.reload();break;
                case 3: startCamera(true);break;
                case 4: new AlertDialog.Builder(this).setTitle("清除本机登录状态？")
                    .setMessage("将清除本应用内的 Cookie、网页存储和缓存。请先在原页面确认用水已结束，清除数据不会结束计费。")
                    .setPositiveButton("清除",(d,w)->clearProfile()).setNegativeButton("取消",null).show();break;
                case 5: explain("武商一卡通 · 轻版  0.1.3",
                    "非官方开源测试版。请点北校区洗浴、U净吹风机、饮水机、洗衣机、洗鞋机或烘干机，在对应页面扫码。首页通用扫一扫、蓝牙和微信授权暂不支持。\n\n"
                    +"离线验码仅检查格式，不会下单。请在官方页面核对费用，洗浴结束后确认已停止计费。\n\n"
                    +INSECURE_NOTICE+"\n\n扫码使用 ZXing Core 3.5.4（Apache-2.0），不保存照片和设备码。");break;
                case 6: scanInfo();break;
                case 7:
                    styled=!styled;
                    getPreferences(0).edit().putBoolean("styled",styled).apply();
                    refreshStyle();
                    hint(styled?"已开启网页美化":"已恢复学校原版网页");break;
            }
            return true;
        });
        popup.show();
    }
    private void clearProfile(){
        if(web==null)return;
        controlVisit=false;
        generation++;probeId++;signedIn=false;checkingProfile=false;checking=false;
        getPreferences(0).edit().remove("returning").apply();
        cancelDecision();resetRequest();root.removeCallbacks(poll);
        WebView old=web;web=null;root.removeView(old);
        old.stopLoading();old.clearCache(true);old.clearHistory();old.clearFormData();old.destroy();
        WebStorage.getInstance().deleteAllData();
        CookieManager.getInstance().removeAllCookies(b->{
            CookieManager.getInstance().flush();
            if(!isDestroyed()&&!isFinishing()){createBrowser();hint("已清除本应用登录状态");}
        });
    }
    private void resetAdapter(){
        root.removeCallbacks(poll);
        ++checkSerial;
        checking=false;
        adapterStatus(WAITING);
    }
    private void schedule(){schedule(0);}
    private void schedule(int delay){
        root.removeCallbacks(poll);
        if(!visible || !signedIn || web==null || scanning || request!=0)return;
        if(!Route.canCheckScanner(web.getUrl())){adapterStatus(WAITING);return;}
        root.postDelayed(poll,delay);
    }
    private final Runnable poll=()->pollPage();
    private void pollPage(){
        if(web==null || !signedIn || !visible || checking || scanning || request!=0 || !Route.canCheckScanner(web.getUrl()))return;
        final int page=generation, serial=++checkSerial;
        checking=true;
        web.evaluateJavascript(scanner, value->{
            if(serial!=checkSerial || page!=generation)return;
            checking=false;
            if(web==null || !signedIn || !visible || !Route.canCheckScanner(web.getUrl()) || scanning){
                schedule();return;
            }
            int id=FAILED;
            try{id=Integer.parseInt(value);}catch(NumberFormatException ignored){}
            adapterStatus(id>=0?READY:id==WAITING?WAITING:FAILED);
            long now=SystemClock.elapsedRealtime();
            if(id>0 && lastTouch>0 && now-lastTouch<4500){
                request=id;requestUrl=web.getUrl();requestPage=generation;requestedAt=now;
                lastTouch=0;
                startCamera(false);
            }else if(id>0){
                // Do not let an old request launch the camera on an unrelated tap.
                web.evaluateJavascript("window.__qmDevice && window.__qmDevice.finish("+id+",null)",null);
                schedule(300);
            }else schedule(300);
        });
    }
    private boolean sameRequest(){
        return web!=null && signedIn && request>0 && generation==requestPage &&
            SystemClock.elapsedRealtime()-requestedAt<90000 && Route.canCheckScanner(requestUrl) &&
            requestUrl.equals(web.getUrl());
    }
    private void startCamera(boolean test){
        if(scanning)return;
        scanning=true;testing=test;
        if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.CAMERA},CAMERA_REQUEST);
        }else openCamera();
    }
    private void openCamera(){
        if(!testing && !sameRequest()){scanning=false;resetRequest();schedule();return;}
        Intent intent=new Intent(this,ScanActivity.class).putExtra("test",testing);
        if(!testing)intent.putExtra("service",Route.service(requestUrl));
        startActivityForResult(intent,testing?TEST:SCAN);
    }
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] results){
        super.onRequestPermissionsResult(code,names,results);
        if(code!=CAMERA_REQUEST)return;
        if(results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED){openCamera();return;}
        scanning=false;
        if(!testing)send(null);
        hint("未开启相机权限。可在系统应用设置中开启");schedule();
    }
    @Override protected void onActivityResult(int rc,int result,Intent data){
        super.onActivityResult(rc,result,data);
        if(rc!=SCAN && rc!=TEST)return;
        scanning=false;
        if(rc==TEST){schedule();return;}
        if(!sameRequest()){resetRequest();hint("页面已变化或请求超时，请重新扫码");schedule();return;}
        String raw=(data!=null && result==RESULT_OK)?data.getStringExtra("qr"):null;
        if(!Route.device(raw)){send(null);return;}
        if(!Route.acceptsRequest(requestUrl,raw,adapter==READY)){
            send(null);explain("设备类型不符","识别为"+Route.kind(raw)+"。请从一卡通进入对应服务再扫码。未提交设备码。");return;
        }
        decision=new AlertDialog.Builder(this).setTitle("把设备码交给 U净？")
            .setMessage(Route.kind(raw)+"  ·  设备尾号 "+Route.suffix(raw)+
                "\n\n请在现场核对设备。继续后由 U净 原页面处理，可能产生费用。请确认使用校园卡余额，勿重复提交。")
            .setNegativeButton("取消",(d,w)->send(null))
            .setPositiveButton("继续",(d,w)->send(raw))
            .setOnCancelListener(d->send(null)).show();
        decision.getButton(AlertDialog.BUTTON_POSITIVE).setFilterTouchesWhenObscured(true);
    }
    private void cancelDecision(){
        if(decision!=null){decision.dismiss();decision=null;}
    }
    private void resetRequest(){request=0;requestUrl=null;}
    private void send(String raw){
        boolean ok=sameRequest();int id=request;String target=requestUrl;
        resetRequest();decision=null;
        if(!ok || (raw!=null&&!Route.acceptsRequest(target,raw,adapter==READY))){hint("请求过期，请重新扫码");schedule();return;}
        String param=raw==null?"null":JSONObject.quote(raw);
        // The page checks its own complete href against the pending callback.
        // Only the origin/path are needed here, never interpolate session parameters.
        URI u=Route.checked(target);
        String entry="https://"+u.getHost()+u.getRawPath();
        String js="(function(){if(location.origin+location.pathname!=="+JSONObject.quote(entry)+"||!window.__qmDevice)return false;"
            +"return window.__qmDevice.finish("+id+","+param+");})()";
        web.evaluateJavascript(js, result->{
            if(raw!=null&&!"true".equals(result))hint("未确认页面已接收。请先查看订单状态");
            schedule();
        });
    }
    @Override public void onBackPressed(){
        if(web!=null && !signedIn && !Route.login(web.getUrl()))goLogin();
        else if(web!=null&&signedIn&&web.canGoBack()&&!Route.home(web.getUrl()))web.goBack();
        else super.onBackPressed();
    }
    @Override protected void onResume(){
        super.onResume();visible=true;if(web!=null)web.onResume();schedule();
    }
    @Override protected void onPause(){
        visible=false;checkSerial++;checking=false;root.removeCallbacks(poll);if(web!=null)web.onPause();
        CookieManager.getInstance().flush();super.onPause();
    }
    @Override protected void onDestroy(){
        controlVisit=false;
        if(controlDialog!=null){controlDialog.dismiss();controlDialog=null;}
        cancelDecision();root.removeCallbacks(poll);
        if(web!=null){WebView old=web;web=null;root.removeView(old);old.destroy();}
        super.onDestroy();
    }
}
