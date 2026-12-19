package io.github.wbupocket;

import android.app.Activity;
import android.graphics.*;
import android.graphics.drawable.*;
import android.content.res.ColorStateList;
import android.os.Build;
import android.view.*;
import android.widget.*;

class Ui extends Activity {
    static final int INK=0xff142947, SLATE=0xff48617e, PAPER=0xfff3f6fc, BLUE=0xff285fe5, WHITE=0xffffffff;
    static final int NIGHT=0xff0c192b;
    static final int MATCH=-1, WRAP=-2;
    int dp(int x) {return Math.round(x*getResources().getDisplayMetrics().density);}
    LinearLayout box(boolean column) {
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(column?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        if(!column) l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    void inset(View root, boolean dark){
        root.setOnApplyWindowInsetsListener((v,w)->{
            if(Build.VERSION.SDK_INT>=30){
                Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                v.setPadding(i.left,i.top,i.right,i.bottom);
                return WindowInsets.CONSUMED;
            }
            return w;
        });
        if(Build.VERSION.SDK_INT>=30){
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController c=getWindow().getInsetsController();
            int flags=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            if(c!=null)c.setSystemBarsAppearance(dark?0:flags,flags);
        }
        if(Build.VERSION.SDK_INT<35){
            getWindow().setStatusBarColor(dark?NIGHT:WHITE);
            getWindow().setNavigationBarColor(dark?NIGHT:WHITE);
            if(dark)getWindow().getDecorView().setSystemUiVisibility(0);
        }
    }
    TextView label(String text,int sp,int color,boolean bold) {
        TextView t=new TextView(this);
        t.setText(text);t.setTextSize(sp);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.BOLD));
        t.setGravity(Gravity.CENTER_VERTICAL); t.setIncludeFontPadding(false);
        t.setLineSpacing(0,1.08f);
        return t;
    }
    void gap(LinearLayout root,int height){root.addView(new Space(this),1,dp(height));}
    void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    GradientDrawable shape(int color,int radius) {
        GradientDrawable d=new GradientDrawable(); d.setCornerRadius(dp(radius));d.setColor(color);return d;
    }
    void tap(View view,Drawable bg,int radius,View.OnClickListener onTap){
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(0x20114488),bg,shape(WHITE,radius)));
        view.setOnClickListener(onTap);view.setFocusable(true);view.setFilterTouchesWhenObscured(true);
    }
    TextView button(String title,int fg,int bg, View.OnClickListener click){
        TextView t=label(title,15,fg,true);
        t.setGravity(Gravity.CENTER); t.setMinHeight(dp(48));pad(t,14,9);
        tap(t,shape(bg,16),16,click);return t;
    }
    LinearLayout.LayoutParams flex(){return new LinearLayout.LayoutParams(0,WRAP,1f);}
    LinearLayout.LayoutParams fill(){return new LinearLayout.LayoutParams(MATCH,0,1f);}
    void hint(String message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
    void explain(String title,String text){
        if(!isFinishing()&&!isDestroyed())new android.app.AlertDialog.Builder(this).setTitle(title)
            .setMessage(text).setPositiveButton("知道了",null).show();
    }
}
