package io.github.wbupocket;

import java.io.File;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.qrcode.QRCodeWriter;

public final class CoreTests {
    private static int count;
    static void check(boolean pass, String label) {
        if(!pass) throw new AssertionError(label);
        count++;
    }
    static String recognize(BufferedImage img) {
        int w=img.getWidth(),h=img.getHeight();
        byte[] y=new byte[w*h];
        int[] row=new int[w];
        for(int j=0;j<h;j++){
            img.getRGB(0,j,w,1,row,0,w);
            for(int i=0;i<w;i++) y[j*w+i]=Decoder.luminance(row[i]);
        }
        return Decoder.read(y,w,h,true);
    }
    public static void main(String[] args) throws Exception {
        String sample = Route.DEVICE_PREFIX + "00000000000000000"; // synthetic only
        check(Route.device(sample), "known format");
        for (String s: new String[]{null,"","123",sample+"0",sample+"&x=1",sample+"#",
            sample+"\n", sample.replace("https","http"), sample.replace("q.", "evil."),
            sample.replace("0","０"),sample.replace(".cn/",".cn.fake/"),"javascript:alert(1)"})
            check(!Route.device(s), "unknown code");
        String origin = "https://wx.zhinengxiyifang.cn";
        String path = "/static/washer-h5/wechatWorkH5/latest/index.html";
        check(Route.scanner(origin+path+"?params=sample#/index"), "pass scanner");
        check(!Route.scanner(origin+"/login"), "no scanner for login");
        check(!Route.scanner(Route.HOME), "no scanner on HTTP portal");
        check(Route.home(Route.HOME), "official home");
        String shower="https://static.ujing.com.cn/h5/shower-h5/wechatWorkH5/latest/index.html";
        String washer="http://app.littleswan.com/u_download.html?type=Ujing&uuid=sample_001";
        check(Route.accepts(shower,sample), "north campus");
        check(Route.accepts(shower+"?view=one#/home#section|tab",sample),"WebView fragment");
        check(Route.checked(shower+"?view=one#/home").getRawQuery()==null,"route excludes parameters");
        check(Route.checked(shower+"?view=one\r\n") == null,"newline");
        check(!Route.scanner(shower.replace("latest","..")+"#/home#test"),"path traversal with fragment");
        check(Route.accepts(origin+path,washer), "washer");
        String hair=origin+path.replace("washer-h5","hairdryer-h5");
        String drinking=shower.replace("shower-h5","water-h5");
        String sticker="http://q.ujing.com.cn/";
        String hd=sticker+"6d/index.html?cd=0123456789012345";
        String water=sticker+"ed/index.html?cd=0123456789012345";
        String[] pages={shower,origin+path,hair,drinking};
        String[] codes={sample,washer,hd,water};
        for(int j=0;j<pages.length;j++){
            String current=pages[j]+"?demo=1#/home";
            for(int k=0;k<codes.length;k++){
                check(Route.acceptsRequest(current,codes[k],true)==(j==k),"page and device isolation");
            }
            check(!Route.canCheckScanner(current.replace("https://","http://")),"no HTTP scanner");
            check(Route.accepts(current.replace("latest","1.1.0"),codes[j]),"version path");
            check(Route.accepts(current.replace("latest/index.html","latest/"),codes[j]),"directory path");
        }
        check(Route.HAIR.equals(Route.kind(hd)) && Route.WATER.equals(Route.kind(water)),"service names");
        check(Route.accepts(hair,hd.replace("http:","https:").replace("0123456789012345","a0".repeat(16))),"hex hair");
        check(Route.accepts(hair,sticker+"hd/0123456789012345"),"short hair");
        check(Route.accepts(drinking,sticker+"w/0123456789012345"),"short water");
        check(Route.accepts(origin+path,sticker+"wm/"+"a0".repeat(18)),"short washer");
        check(Route.suffix(hd).equals("2345") && Route.suffix(water).equals("2345"),"device suffix");
        check(!Route.acceptsRequest(drinking,sample,true),"shower fallback cannot match water");
        check(!Route.canCheckScanner(hair.replace("hairdryer","other")),"unrelated page");
        for(String wrong:new String[]{hd+"#123",water+"&extra=2",hd.replace("6d/","6d/../6d/"),
            water.replace(".cn/",".cn.bad/"),hd.replace(".cn/",".cn:80/"),water+" ",hd+"%20",
            hd.replace("cd=","redirect="),sticker+"w/download",sticker+"hd/download",sticker+"wm/download",
            sticker+"6d/index.html?cd=",sticker+"ed/index.html?cd=123",sticker+"w/01234#01234567",
            "https://render.alipay.com/p/s/ulink/sn?s=example","weixin://scanqrcode"})
            check(!Route.device(wrong),"reject unknown QR");
        for(String publicRoute:new String[]{"shouyeUser","dating","dongtai","wode","user/profile","cardcode",
            "pay","scan","scanResult","user/setPassword","record","login"}){
            String portal="http://"+Route.PORTAL+"/plat/"+publicRoute;
            check(Route.checked(portal)!=null && !Route.canCheckScanner(portal),"portal stays in WebView");
        }
        check(!Route.accepts(origin+path,sample) && !Route.accepts(shower,washer), "wrong service");
        check(!Route.accepts(shower,null), "no value");
        check(!Route.scanner(shower.replace("https:","http:")),"no HTTP scans");
        check(!Route.scanner(shower.replace("latest","other")),"no other paths");
        for (String entry : new String[]{"latest/","1.0.13/index.html","v1.0.13/","V1.0.13/index.html"}) {
            String alt=shower.replace("latest/index.html",entry)+"?demo=1#/home";
            check(Route.accepts(alt,sample), "shower path "+entry);
            check(!Route.accepts(alt,washer), "washer in shower "+entry);
        }
        String moved=shower.replace("/latest/","/alternate/");
        check(Route.showerCandidate(moved) && !Route.scanner(moved),"moved page requires menu");
        check(!Route.acceptsRequest(moved,sample,false),"no code without menu");
        check(Route.acceptsRequest(moved,sample,true),"recognized shower menu");
        check(!Route.acceptsRequest(moved,washer,true),"wrong code on alternate page");
        for(String u:new String[]{Route.HOME, Route.LOGIN,shower.replace("https:","http:"),
            shower.replace("wechatWorkH5","login"),shower.replace("static.","third."),
            shower.replace("com.cn/","com.cn.invalid/"),shower.replace("/latest/","/../"),
            "https://static.ujing.com.cn/?path=/wechatWorkH5/"}){
            check(!Route.canCheckScanner(u) && !Route.acceptsRequest(u,sample,true),"no scanner outside trusted entry");
        }
        check(Route.profile(Route.CHECK+"?sample=1") && !Route.profile(Route.LOGIN),"guard path");
        check(Route.login(Route.LOGIN) && !Route.home(Route.LOGIN),"login");
        check(Route.checked("http://ids.wbu.edu.cn/authserver/login")!=null,"original auth route");
        check(Route.checked("http://ids.wbu.edu.cn/") == null,"no unrelated cleartext auth paths");
        check(Route.checked("https://other.wbu.edu.cn/path") == null,"no wildcard subdomains");
        String control="http://yktxyyy.wbu.edu.cn:5001/";
        check(Route.control(control+"#/home") && !Route.campus(control),"smart water origin");
        check(Route.campus(Route.HOME) && !Route.campus(shower),"control source");
        check(!Route.canCheckScanner(control) && !Route.acceptsRequest(control,water,true),"no camera on HTTP");
        for(String bad:new String[]{control.replace(":5001",""),control.replace(":5001",":5002"),
            control.replace(":5001",":05001"),control.replace("yktxyyy","abc@yktxyyy"),
            control.replace(".cn:",".cn.invalid:"),control.replace("http:","https:"),
            control.replace("yktxyyy","sub.yktxyyy"),control+"../wrong"})
            check(Route.checked(bad)==null && !Route.control(bad),"invalid smart water host "+bad);
        for(String url: new String[]{"https://wbu.edu.cn.evil.test", "intent://whatever","javascript:1",
            origin.replace("https","http")+path,origin+"@wbu.edu.cn",origin+"\\@wbu.edu.cn",origin+":1234",
            "https://abc.wbu.edu.cn./", "http://other.wbu.edu.cn/", "file:///etc/file", "https://fakewbu.edu.cn/",
            "https://user@wx.zhinengxiyifang.cn","https://example.org",sample})
            check(Route.checked(url)==null, "unsafe destination");
        var qr=new QRCodeWriter().encode(sample,BarcodeFormat.QR_CODE,640,640);
        var bitmap=new BufferedImage(640,640,BufferedImage.TYPE_INT_RGB);
        byte[] y=new byte[640*640];
        for(int j=0;j<640;j++)for(int i=0;i<640;i++){
            int c=qr.get(i,j)?0:0xffffff;
            bitmap.setRGB(i,j,c);
            y[j*640+i]=(byte)c;
        }
        check(sample.equals(Decoder.read(y,640,640,false)),"camera pipeline");
        check(sample.equals(recognize(bitmap)), "image pipeline");
        for(String raw:codes){
            var q=new QRCodeWriter().encode(raw,BarcodeFormat.QR_CODE,640,640);
            for(int j=0;j<640;j++)for(int i=0;i<640;i++)y[j*640+i]=q.get(i,j)?0:(byte)255;
            check(raw.equals(Decoder.read(y,640,640,false)),"raw device sticker roundtrip");
        }
        check(Decoder.read(new byte[2048], 640,640,false)==null, "short buffer");
        ImageIO.write(bitmap,"png",new File("build/example-test-only.png"));
        if (args.length>0) {
            check(Route.device(recognize(ImageIO.read(new File(args[0])))), "local photo");
            System.out.println("Local photo read without logging or storing device data.");
        }
        System.out.println(count+" checks passed.");
    }
}
