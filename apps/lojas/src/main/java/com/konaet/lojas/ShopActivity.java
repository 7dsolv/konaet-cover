package com.konaet.lojas;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.webkit.*;
import android.widget.*;
import androidx.activity.OnBackPressedCallback;
import java.net.URI;

public final class ShopActivity extends Screen {
    private WebView store;
    private ProgressBar progress;
    private LinearLayout error;
    private String slug;
    private boolean failed;

    @SuppressLint("SetJavaScriptEnabled") // Só a vitrine HTTPS desta origem executa o carrinho. Sem ponte JavaScript.
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        slug=getIntent().getStringExtra("slug");
        if(slug==null || !Links.CODE.matcher(slug).matches()){finish();return;}
        LinearLayout root=root(),bar=stack(true);pad(bar,8,4);
        bar.addView(button("‹  Voltar",false,this::back));
        TextView title=text("KONAET",14,INK,true);title.setGravity(android.view.Gravity.CENTER);title.setLetterSpacing(.1f);
        title.setMaxLines(1);title.setEllipsize(TextUtils.TruncateAt.END);pad(title,12,0);
        bar.addView(title,lp(0,WRAP,1));
        bar.addView(button("Enviar loja",false,()->share(slug)));
        root.addView(bar,lp(MATCH,WRAP,0));
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        root.addView(progress,lp(MATCH,3,0));
        error=stack(false);pad(error,22,32);error.setVisibility(View.GONE);
        error.addView(text("Não foi possível abrir a loja",24,INK,true));
        gap(error,10);error.addView(text("Verifique a internet ou confirme se o endereço da loja ainda é o mesmo.",16,MUTED,false));
        gap(error,20);error.addView(button("Tentar de novo",true,this::open));
        root.addView(error,lp(MATCH,WRAP,0));

        store=new WebView(this);
        root.addView(store,lp(MATCH,0,1));
        WebSettings settings=store.getSettings();
        settings.setUserAgentString(settings.getUserAgentString()+" KonaetLojas/"+BuildConfig.VERSION_NAME);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSafeBrowsingEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setJavaScriptEnabled(true);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        CookieManager.getInstance().setAcceptThirdPartyCookies(store,false);
        WebView.setWebContentsDebuggingEnabled(false);
        store.setWebChromeClient(new WebChromeClient(){
            @Override public void onProgressChanged(WebView view,int n){progress.setProgress(n);progress.setVisibility(n==100||failed?View.INVISIBLE:View.VISIBLE);}
        });
        store.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){
                if(!req.isForMainFrame())return true;
                try{
                    URI target=URI.create(req.getUrl().toString());
                    if(Links.shopPage(target,slug))return false;
                    if(!"https".equalsIgnoreCase(target.getScheme()) || target.getHost()==null ||
                       target.getRawUserInfo()!=null || target.getPort()!=-1)return true;
                    if(!isFinishing())new AlertDialog.Builder(ShopActivity.this).setTitle("Abrir no navegador?")
                        .setMessage("Você está saindo da loja para "+target.getHost()+".")
                        .setPositiveButton("Abrir",(dialog,button)->web(target.toASCIIString())).setNegativeButton("Cancelar",null).show();
                }catch(IllegalArgumentException ignored){toast("Endereço inválido.");}
                return true;
            }
            @Override public void onPageStarted(WebView view,String url,Bitmap icon){
                try{if(Links.shopPage(URI.create(url),slug))return;}catch(IllegalArgumentException ignored){}
                view.stopLoading();fail();
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e){if(r.isForMainFrame())fail();}
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse e){if(r.isForMainFrame())fail();}
        });
        getOnBackPressedDispatcher().addCallback(this,new OnBackPressedCallback(true){
            @Override public void handleOnBackPressed(){back();}
        });
        open();
    }
    private void open(){
        failed=false;error.setVisibility(View.GONE);store.setVisibility(View.VISIBLE);
        store.loadUrl(Links.store(slug)+(getIntent().getBooleanExtra("orders",false)?"#pedidos":""));
    }
    private void fail(){failed=true;progress.setVisibility(View.INVISIBLE);store.setVisibility(View.GONE);error.setVisibility(View.VISIBLE);}
    private void back(){if(!failed&&store.canGoBack())store.goBack();else finish();}
    @Override protected void onDestroy(){
        if(store!=null){((LinearLayout)store.getParent()).removeView(store);store.stopLoading();store.destroy();}
        super.onDestroy();
    }
}
