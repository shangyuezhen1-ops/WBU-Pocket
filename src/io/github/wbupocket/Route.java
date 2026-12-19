package io.github.wbupocket;

import java.net.URI;
import java.util.regex.Pattern;

/** Strict main-frame destinations. A QR payload is data, never a URL to load. */
final class Route {
    static final String PORTAL = "yktfwpt.wbu.edu.cn";
    static final String HOME = "http://" + PORTAL + "/plat/shouyeUser";
    static final String LOGIN = "http://" + PORTAL + "/plat/login";
    // The school router redirects visitors on this read-only, login-required page.
    static final String CHECK = "http://" + PORTAL + "/plat/user/profile";
    static final String IDS = "ids.wbu.edu.cn";
    static final String CONTROL = "yktxyyy.wbu.edu.cn";
    static final String CONTROL_AUTHORITY = CONTROL + ":5001";
    static final String SHOWER = "static.ujing.com.cn";
    static final String UJ = "wx.zhinengxiyifang.cn";
    static final String DEVICE_PREFIX = "https://q.ujing.com.cn/ucqrc/index.html?cd=";
    static final String BATH = "北校区洗浴", WASH = "洗衣 / 洗鞋 / 烘干";
    static final String HAIR = "U净吹风机", WATER = "U净饮水机";
    private static final Pattern DEVICE = Pattern.compile(Pattern.quote(DEVICE_PREFIX) + "[0-9]{17}");
    private static final Pattern WASHER = Pattern.compile(
        "https?://app\\.littleswan\\.com/u_download\\.html\\?(?:type=Ujing&uuid=[A-Za-z0-9_-]{6,64}|uuid=[A-Za-z0-9_-]{6,64}&type=Ujing)");
    // U净's sticker is passed verbatim to the device page. Never navigate to it.
    private static final String STICKER="https?://q\\.ujing\\.com\\.cn/";
    private static final String CODE="(?:[0-9]{6,20}|[A-Fa-f0-9]{32})";
    private static final Pattern HAIR_CODE=Pattern.compile(STICKER+"(?:6d/index\\.html\\?cd=|hd/)"+CODE);
    private static final Pattern WATER_CODE=Pattern.compile(STICKER+"(?:ed/index\\.html\\?cd=|w/)"+CODE);
    private static final Pattern WASH_SHORT=Pattern.compile(STICKER+"wm/[A-Za-z0-9_-]{12,64}");
    private static final String ENTRY="/wechatWorkH5/(?:latest|[vV]?[0-9]+\\.[0-9]+\\.[0-9]+)/(?:index\\.html)?";
    private static final Pattern WASH_PATH=Pattern.compile("/static/washer-h5"+ENTRY);
    private static final Pattern HAIR_PATH=Pattern.compile("/static/hairdryer-h5"+ENTRY);
    private static final Pattern BATH_PATH=Pattern.compile("/h5/shower-h5"+ENTRY);
    private static final Pattern WATER_PATH=Pattern.compile("/h5/water-h5"+ENTRY);
    static String kind(String value) {
        if (value == null || value.length() > 160) return "";
        if (DEVICE.matcher(value).matches()) return BATH;
        if (WASHER.matcher(value).matches() || WASH_SHORT.matcher(value).matches()) return WASH;
        if (HAIR_CODE.matcher(value).matches()) return HAIR;
        if (WATER_CODE.matcher(value).matches()) return WATER;
        return "";
    }
    static boolean device(String value) {
        return !kind(value).isEmpty();
    }
    static String suffix(String value) {
        if (!device(value)) return "";
        int end = value.endsWith("&type=Ujing") ? value.indexOf('&') : value.length();
        return value.substring(end - 4, end);
    }
    static URI checked(String url) {
        if (url == null || url.length() > 16384 || url.indexOf('\\') != -1
            || url.indexOf('\n') != -1 || url.indexOf('\r') != -1 || url.indexOf('\0') != -1) return null;
        try {
            // A WebView SPA fragment can contain a second '#' or '|'. These
            // fields do not affect the origin/path and should never be included
            // in the UI. Full URLs are still compared for every result delivery.
            if(url.startsWith("https://"+SHOWER+"/") || url.startsWith("https://"+UJ+"/")){
                int fragment=url.indexOf('#'),query=url.indexOf('?');
                if(fragment>=0)url=url.substring(0,fragment);
                if(query>=0 && query<url.length())url=url.substring(0,query);
            }
            URI u = new URI(url);
            String host = u.getHost();
            if (host == null || u.isOpaque() || u.getRawUserInfo() != null
                || u.getPath().contains("/../") || u.getPath().endsWith("/..")
                || u.getPath().indexOf('\\')>=0
                || !u.normalize().getRawPath().equals(u.getRawPath()))
                return null;
            if (CONTROL.equals(host) && "http".equals(u.getScheme())
                    && CONTROL_AUTHORITY.equals(u.getRawAuthority())) return u;
            if (u.getPort() != -1 || !host.equals(u.getRawAuthority())) return null;
            if ("http".equals(u.getScheme()) && (PORTAL.equals(host)
                || (IDS.equals(host) && u.getRawPath().startsWith("/authserver/")))) return u;
            if (!"https".equals(u.getScheme())) return null;
            if (PORTAL.equals(host) || UJ.equals(host) || SHOWER.equals(host) || IDS.equals(host)) return u;
        } catch (IllegalArgumentException | java.net.URISyntaxException ignored) {}
        return null;
    }
    static boolean control(String url) {
        URI u=checked(url);
        return u!=null && CONTROL.equals(u.getHost());
    }
    static boolean campus(String url) {
        URI u=checked(url);
        return u!=null && PORTAL.equals(u.getHost());
    }
    static String service(String url) {
        URI u = checked(url);
        if (u == null) return "";
        String path=u.getRawPath();
        if (UJ.equals(u.getHost())) {
            if (WASH_PATH.matcher(path).matches()) return WASH;
            if (HAIR_PATH.matcher(path).matches()) return HAIR;
        }
        if (SHOWER.equals(u.getHost())) {
            if (BATH_PATH.matcher(path).matches()) return BATH;
            if (WATER_PATH.matcher(path).matches()) return WATER;
        }
        return "";
    }
    // Other deployments can move the HTML entry. The native code only runs
    // the detector here. scan.js also requires the actual shower menu and version.
    static boolean showerCandidate(String url) {
        URI u=checked(url);
        return u!=null && SHOWER.equals(u.getHost())
            && u.getRawPath().startsWith("/h5/shower-h5/wechatWorkH5/");
    }
    static boolean canCheckScanner(String url) { return scanner(url) || showerCandidate(url); }
    static boolean scanner(String url) { return !service(url).isEmpty(); }
    static boolean accepts(String url,String raw) {
        return device(raw) && kind(raw).equals(service(url));
    }
    static boolean acceptsRequest(String url,String raw,boolean recognizedMenu) {
        return accepts(url,raw) || (recognizedMenu && showerCandidate(url) && BATH.equals(kind(raw)));
    }
    static boolean login(String url) { return portalPath(url,"/plat/login"); }
    static boolean profile(String url) { return portalPath(url,"/plat/user/profile"); }
    static boolean portalPath(String url,String path) {
        URI u = checked(url);
        return u != null && PORTAL.equals(u.getHost()) && path.equals(u.getRawPath());
    }
    static boolean home(String url) {
        return portalPath(url,"/plat/shouyeUser");
    }
    private Route() {}
}
