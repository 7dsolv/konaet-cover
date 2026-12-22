package com.konaet.lojas;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import androidx.activity.ComponentActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.*;

abstract class Screen extends ComponentActivity {
    static final int INK=0xff15182c, MUTED=0xff5e647c, BRAND=0xff4e43cf, PAPER=0xfff6f7fc, WHITE=Color.WHITE;
    static final int MATCH=-1, WRAP=-2;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    LinearLayout stack(boolean horiz) {
        LinearLayout v=new LinearLayout(this);
        v.setOrientation(horiz?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        v.setGravity(horiz?Gravity.CENTER_VERTICAL:Gravity.START);
        return v;
    }
    LinearLayout root() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(),false);
        LinearLayout v=stack(false);
        v.setBackgroundColor(PAPER);
        ViewCompat.setOnApplyWindowInsetsListener(v,(view,insets)->{
            Insets safe=insets.getInsets(WindowInsetsCompat.Type.systemBars()|WindowInsetsCompat.Type.ime()|WindowInsetsCompat.Type.displayCutout());
            view.setPadding(safe.left,safe.top,safe.right,safe.bottom);return WindowInsetsCompat.CONSUMED;
        });
        setContentView(v);
        return v;
    }
    LinearLayout.LayoutParams lp(int w,int h,float weight) {
        return new LinearLayout.LayoutParams(w>0?dp(w):w,h>0?dp(h):h,weight);
    }
    void gap(LinearLayout parent,int size){
        parent.addView(new Space(this),lp(size,size,0));
    }
    void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    GradientDrawable fill(int color,int radius) {
        GradientDrawable g=new GradientDrawable();g.setCornerRadius(dp(radius));g.setColor(color);return g;
    }
    TextView text(String value,int size,int color,boolean bold) {
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));t.setIncludeFontPadding(false);
        t.setLineSpacing(dp(2),1);if(size>=22)t.setLetterSpacing(-.035f);return t;
    }
    Button button(String label,boolean primary,Runnable handler) {
        Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextSize(14);b.setMinWidth(0);b.setMinimumWidth(0);
        b.setTextColor(primary?WHITE:BRAND);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));
        b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x256e79ff),fill(primary?BRAND:0xffececff,16),null));
        b.setStateListAnimator(null);pad(b,13,10);b.setOnClickListener(v->handler.run());return b;
    }
    void web(String uri){
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(uri)).addCategory(Intent.CATEGORY_BROWSABLE));}
        catch(ActivityNotFoundException e){toast("Instale um navegador para abrir esta página.");}
    }
    void toast(String label){Toast.makeText(this,label,Toast.LENGTH_SHORT).show();}
    void share(String slug) {
        Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,Links.store(slug));
        startActivity(Intent.createChooser(send,"Compartilhar loja"));
    }
}
