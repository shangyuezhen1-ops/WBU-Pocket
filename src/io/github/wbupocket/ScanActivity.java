package io.github.wbupocket;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.*;
import android.hardware.Camera;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@SuppressWarnings("deprecation")
public final class ScanActivity extends Ui implements TextureView.SurfaceTextureListener {
    private static final int PICK=72;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final AtomicBoolean busy=new AtomicBoolean();
    private boolean testing,active,waiting,flash;
    private Camera camera;
    private TextureView texture;
    private TextView status,light;
    private long last;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        testing=getIntent().getBooleanExtra("test",false);
        LinearLayout base=box(true);base.setBackgroundColor(NIGHT);
        LinearLayout bar=box(false);pad(bar,13,7);
        TextView cancel=button("关闭",0xffdfeaff,0xff1a2b42,v->finish());
        cancel.setTextSize(14);pad(cancel,6,4);
        TextView title=label(testing?"离线验码":"扫描设备码",18,WHITE,true);
        title.setGravity(Gravity.CENTER);
        bar.addView(cancel,dp(64),WRAP);bar.addView(title,flex());bar.addView(new Space(this),dp(64),1);
        base.addView(bar,MATCH,WRAP);
        FrameLayout preview=new FrameLayout(this);
        texture=new TextureView(this);texture.setSurfaceTextureListener(this);
        preview.addView(texture,MATCH,MATCH);
        preview.addView(new View(this){
            private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path shade=new Path(),bend=new Path();
            private final RectF frame=new RectF();
            private int x,y,r;
            private LinearGradient stripe;
            @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
                x=w/2;y=h/2;r=Math.min(dp(160),Math.round(Math.min(w,h)*.36f));
                int rad=Math.min(r/3,dp(22));
                frame.set(x-r,y-r,x+r,y+r);
                shade.reset();shade.setFillType(Path.FillType.EVEN_ODD);
                shade.addRect(0,0,w,h,Path.Direction.CW);
                shade.addRoundRect(frame,rad,rad,Path.Direction.CW);
                bend.reset();
                bend.moveTo(x-r,y-r+rad+dp(13));bend.lineTo(x-r,y-r+rad);
                bend.arcTo(x-r,y-r,x-r+2*rad,y-r+2*rad,180,90,false);
                bend.lineTo(x-r+rad+dp(13),y-r);
                stripe=new LinearGradient(x-r,0,x+r+1,0,new int[]{0x003ee9d9,0xff89ffee,0x003ee9d9},null,Shader.TileMode.CLAMP);
            }
            @Override protected void onDraw(Canvas c){
                p.setShader(null);p.setStyle(Paint.Style.FILL);
                p.setColor(0x9304172c);c.drawPath(shade,p);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(4));p.setColor(0xff72f4d8);
                p.setStrokeCap(Paint.Cap.ROUND);
                c.save();
                for(int i=0;i<4;i++){c.drawPath(bend,p);c.rotate(90,x,y);}
                c.restore();
                p.setShader(stripe);p.setStrokeWidth(dp(2));c.drawLine(x-r,y,x+r,y,p);
            }
        },MATCH,MATCH);
        base.addView(preview,fill());
        String service=getIntent().getStringExtra("service");
        if(service==null || service.isEmpty())service="U净设备";
        gap(base,19);
        TextView context=label(testing?"仅在本机识别":service,17,WHITE,true);
        context.setGravity(Gravity.CENTER);base.addView(context,MATCH,WRAP);
        status=label(testing?"对准设备码 · 只识别，不下单":"将设备二维码放入取景框内",14,0xffbfd1eb,false);
        status.setGravity(Gravity.CENTER);pad(status,12,7);base.addView(status,MATCH,WRAP);
        LinearLayout controls=box(false);pad(controls,22,18);
        light=button("手电筒",WHITE,0xff243b57,v->toggle());
        controls.addView(light,flex());
        if(testing){
            controls.addView(new Space(this),dp(12),1);
            controls.addView(button("识别照片",0xff092f36,0xff75f0d4,v->{
                if(waiting)return;
                try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),PICK);}
                catch(android.content.ActivityNotFoundException err){hint("没有可用的照片选择器");}
            }),flex());
        }
        base.addView(controls,MATCH,WRAP);
        setContentView(base);inset(base,true);
    }
    private void start(){
        if(!active || waiting || !texture.isAvailable() || camera!=null || texture.getWidth()==0)return;
        try{
            Camera.CameraInfo info=new Camera.CameraInfo();
            int index=-1;
            for(int i=0;i<Camera.getNumberOfCameras();i++){
                Camera.getCameraInfo(i,info);
                if(info.facing==Camera.CameraInfo.CAMERA_FACING_BACK){index=i;break;}
            }
            if(index<0){status.setText("未找到后置相机");return;}
            Camera c=Camera.open(index); camera=c;
            Camera.Parameters params=c.getParameters();
            List<String> modes=params.getSupportedFocusModes();
            if(modes!=null&&modes.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE))
                params.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
            params.setPreviewFormat(ImageFormat.NV21);
            Camera.Size choice=params.getPreviewSize();
            long distance=Long.MAX_VALUE;
            for(Camera.Size size:params.getSupportedPreviewSizes()){
                long score=Math.abs(size.width-1280)+Math.abs(size.height-720);
                if(score<distance){choice=size;distance=score;}
            }
            int width=choice.width, height=choice.height;
            params.setPreviewSize(width,height);c.setParameters(params);
            int orientation=(info.orientation-getWindowManager().getDefaultDisplay().getRotation()*90+360)%360;
            c.setDisplayOrientation(orientation);
            float aspect=(orientation%180!=0?height/(float)width:width/(float)height);
            float ratio=aspect*texture.getHeight()/texture.getWidth();
            Matrix m=new Matrix();m.setScale(Math.max(1,ratio),Math.max(1,1/ratio),texture.getWidth()/2f,texture.getHeight()/2f);
            texture.setTransform(m);c.setPreviewTexture(texture.getSurfaceTexture());
            c.setPreviewCallback((frame,source)->{
                long now=android.os.SystemClock.elapsedRealtime();
                if(frame==null || source!=camera || waiting || now-last<200 || !busy.compareAndSet(false,true))return;
                last=now;
                int side=Math.min(width,height), left=(width-side)/2,top=(height-side)/2;
                if(frame.length<width*height){busy.set(false);return;}
                byte[] y=new byte[side*side];
                for(int row=0;row<side;row++)System.arraycopy(frame,(row+top)*width+left,y,row*side,side);
                worker.execute(()->{
                    String value=null;
                    try{value=Decoder.read(y,side,side,false);}catch(RuntimeException ignored){}
                    final String raw=value;
                    runOnUiThread(()->{
                        busy.set(false);
                        if(source==camera && active && !waiting && raw!=null)got(raw);
                    });
                });
            });
            c.startPreview();
        }catch(Exception error){stop();status.setText("相机不可用，请检查权限或关闭其他相机应用");}
    }
    private void toggle(){
        if(camera==null)return;
        try{
            Camera.Parameters p=camera.getParameters();
            List<String> list=p.getSupportedFlashModes();
            if(list==null||!list.contains(Camera.Parameters.FLASH_MODE_TORCH)){hint("当前设备不支持手电筒");return;}
            p.setFlashMode(flash?Camera.Parameters.FLASH_MODE_OFF:Camera.Parameters.FLASH_MODE_TORCH);
            camera.setParameters(p);flash=!flash;light.setText(flash?"关闭手电筒":"手电筒");
        }catch(RuntimeException err){hint("手电筒不可用");}
    }
    private void stop(){
        Camera c=camera;camera=null;
        if(c!=null){
            try{c.setPreviewCallback(null);c.stopPreview();}catch(RuntimeException ignored){}
            c.release();
        }
        flash=false;light.setText("手电筒");
    }
    private void got(String value){
        if(isFinishing() || isDestroyed())return;
        waiting=true;stop();
        if(Route.device(value)&&!testing){
            setResult(RESULT_OK,new Intent().putExtra("qr",value));finish();return;
        }
        boolean known=Route.device(value);
        String result=value==null?"照片中没有识别出清晰的二维码。":
            known? Route.kind(value)+"  ·  尾号 "+Route.suffix(value)+"\n仅验证了格式，没有联网、启动设备或扣费。":
            "这不是当前支持的 U净 设备码。未打开链接或提交内容。";
        AlertDialog d=new AlertDialog.Builder(this).setTitle(known?"识别成功":"未匹配设备")
            .setMessage(result).setPositiveButton("关闭",(v,w)->finish())
            .setNegativeButton("重扫",null).create();
        d.setOnDismissListener(dialog->{if(!isFinishing()){waiting=false;start();}});
        d.show();
    }
    @Override protected void onActivityResult(int rc,int result,Intent data){
        super.onActivityResult(rc,result,data);
        if(rc!=PICK || !testing || result!=RESULT_OK || data==null || data.getData()==null)return;
        Uri uri=data.getData();
        if(!"content".equals(uri.getScheme()))return;
        waiting=true;stop();status.setText("正在本机识别照片…");
        worker.execute(()->{
            String answer=null;
            try{
                BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
                try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opts);}
                if(opts.outWidth<=0||opts.outHeight<=0)throw new IOException();
                opts.inSampleSize=1;opts.inJustDecodeBounds=false;
                while((long)opts.outWidth*opts.outHeight/opts.inSampleSize/opts.inSampleSize>16_000_000L ||
                      Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>5000)opts.inSampleSize*=2;
                Bitmap img;
                try(InputStream in=getContentResolver().openInputStream(uri)){img=BitmapFactory.decodeStream(in,null,opts);}
                if(img==null)throw new IOException();
                int w=img.getWidth(),h=img.getHeight();byte[] all=new byte[w*h];int[] pixels=new int[w];
                for(int row=0;row<h;row++){
                    img.getPixels(pixels,0,w,0,row,w,1);
                    for(int i=0;i<w;i++)all[row*w+i]=Decoder.luminance(pixels[i]);
                }
                img.recycle();
                answer=Decoder.read(all,w,h,true);
            }catch(IOException|RuntimeException|OutOfMemoryError ignored){}
            final String raw=answer;
            runOnUiThread(()->{status.setText("对准设备码 · 只识别，不下单");got(raw);});
        });
    }
    @Override protected void onResume(){super.onResume();active=true;start();}
    @Override protected void onPause(){active=false;stop();super.onPause();}
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
    @Override public void onSurfaceTextureAvailable(SurfaceTexture t,int w,int h){start();}
    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture t){stop();return true;}
    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture t,int w,int h){}
    @Override public void onSurfaceTextureUpdated(SurfaceTexture t){}
}
