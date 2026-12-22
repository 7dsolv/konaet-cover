package com.konaet.lojas;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.webkit.*;
import android.widget.*;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class ShopActivity extends Screen {
    private static final String LOCAL="https://orbita.invalid/";
    private WebView store;
    private ProgressBar progress;
    private LinearLayout error;
    private String slug,path,orbit;
    private boolean failed;
    private PermissionRequest request;
    private ValueCallback<Uri[]> files;

    private final ActivityResultLauncher<String[]> perms=registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),result->{
        PermissionRequest r=request;request=null;
        if(r==null)return;
        if(result.isEmpty()||result.containsValue(false)||!mayCapture(r)){r.deny();return;}
        r.grant(r.getResources());
    });
    private final ActivityResultLauncher<String[]> chooser=registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(),uris->{
        if(files==null)return;
        ArrayList<Uri> safe=new ArrayList<>();
        for(Uri uri:uris){
            if(safe.size()>=6||!"content".equals(uri.getScheme()))continue;
            try{
                String type=getContentResolver().getType(uri);
                if(type!=null&&type.matches("(image|video|audio)/[a-zA-Z0-9.+-]+"))safe.add(uri);
            }catch(SecurityException ignored){}
        }
        files.onReceiveValue(safe.isEmpty()?null:safe.toArray(new Uri[0]));files=null;
    });
    private boolean mayCapture(PermissionRequest r){
        if(store==null||store.getUrl()==null||isFinishing())return false;
        try{
            URI page=URI.create(store.getUrl()),origin=URI.create(r.getOrigin().toString());
            return orbit!=null?LOCAL.equals(store.getUrl())&&"orbita.invalid".equals(origin.getHost()):
                Links.local(page)&&Links.local(origin)&&"/rede".equals(page.getRawPath());
        }catch(IllegalArgumentException e){return false;}
    }
    private void media(PermissionRequest r){
        if(request!=null||!mayCapture(r)){r.deny();return;}
        List<String> needs=new ArrayList<>();
        for(String item:r.getResources()){
            if(PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(item))needs.add(Manifest.permission.RECORD_AUDIO);
            else if(orbit==null&&PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(item))needs.add(Manifest.permission.CAMERA);
            else{r.deny();return;}
        }
        if(needs.isEmpty()){r.deny();return;}
        request=r;perms.launch(needs.toArray(new String[0]));
    }
    @SuppressLint("SetJavaScriptEnabled") // Somente páginas próprias HTTPS ou o mapa local isolado. Sem ponte nativa.
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        slug=getIntent().getStringExtra("slug");path=getIntent().getStringExtra("path");orbit=getIntent().getStringExtra("orbit");
        if(slug!=null){
            if(!Links.CODE.matcher(slug).matches()){finish();return;}
            path="/loja/"+slug+(getIntent().getBooleanExtra("orders",false)?"#pedidos":"");
        }
        if(orbit==null&&(path==null||!Links.inApp(URI.create(Links.BASE+path)))){finish();return;}
        LinearLayout root=root(),bar=stack(true);pad(bar,8,4);
        bar.addView(button("‹  Voltar",false,this::back));
        TextView title=text(orbit!=null?"ÓRBITA":"KONAET",14,INK,true);title.setGravity(android.view.Gravity.CENTER);title.setLetterSpacing(.1f);
        bar.addView(title,lp(0,WRAP,1));
        if(orbit!=null)bar.addView(button("Sair",false,this::finish));
        else if(slug!=null)bar.addView(button("Enviar loja",false,()->share(slug)));
        else bar.addView(button("Início",false,this::finish));
        root.addView(bar,lp(MATCH,WRAP,0));
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        root.addView(progress,lp(MATCH,3,0));
        error=stack(false);pad(error,22,32);error.setVisibility(View.GONE);
        error.addView(text("Não foi possível abrir esta tela",24,INK,true));
        gap(error,10);error.addView(text("Verifique sua internet. O mapa Órbita funciona sem conexão.",16,MUTED,false));
        gap(error,20);error.addView(button("Tentar de novo",true,this::open));
        root.addView(error,lp(MATCH,WRAP,0));
        store=new WebView(this);
        root.addView(store,lp(MATCH,0,1));
        WebSettings settings=store.getSettings();
        settings.setUserAgentString(settings.getUserAgentString()+" KonaetLojas/"+BuildConfig.VERSION_NAME);
        settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSafeBrowsingEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setJavaScriptEnabled(true);
        settings.setBlockNetworkLoads(orbit!=null);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        CookieManager.getInstance().setAcceptThirdPartyCookies(store,false);
        WebView.setWebContentsDebuggingEnabled(false);
        store.setWebChromeClient(new WebChromeClient(){
            @Override public void onProgressChanged(WebView view,int n){progress.setProgress(n);progress.setVisibility(n==100||failed?View.INVISIBLE:View.VISIBLE);}
            @Override public void onPermissionRequest(PermissionRequest r){media(r);}
            @Override public void onPermissionRequestCanceled(PermissionRequest r){if(request==r)request=null;}
            @Override public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> cb,FileChooserParams params){
                if(files!=null||!allowed(view.getUrl()))return false;
                files=cb;
                try{chooser.launch(orbit!=null?new String[]{"image/*","video/*","audio/*"}:
                    view.getUrl().startsWith(Links.BASE+"/rede")?new String[]{"image/*","video/*"}:new String[]{"image/*"});}
                catch(android.content.ActivityNotFoundException e){files=null;cb.onReceiveValue(null);toast("Seletor de arquivos indisponível.");}
                return true;
            }
        });
        store.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){
                if(!req.isForMainFrame())return true;
                try{
                    String url=req.getUrl().toString();
                    URI target=URI.create(url);
                    if(orbit!=null){
                        if(target.getRawPath()!=null&&target.getRawPath().matches("/loja/[a-z0-9-]{1,48}")&&"orbita.invalid".equals(target.getHost())){
                            String code=target.getRawPath().substring(6);
                            setResult(RESULT_OK,new Intent().putExtra("visited",code));
                            startActivity(new Intent(ShopActivity.this,ShopActivity.class).putExtra("slug",code));
                        }
                        return true;
                    }
                    if(allowed(url))return false;
                    if(Links.local(target)){
                        if("/auth/github/login".equals(target.getRawPath())){
                            if(String.valueOf(target.getRawQuery()).matches("app=[a-f0-9]{64}"))web(url);
                            else v.loadUrl(Links.BASE+"/acesso-app");
                        }else toast("Este link não pode ser aberto no aplicativo.");
                        return true;
                    }
                    if(!"https".equalsIgnoreCase(target.getScheme())||target.getHost()==null||
                       target.getRawUserInfo()!=null||target.getPort()!=-1||!req.hasGesture())return true;
                    if(!isFinishing())new AlertDialog.Builder(ShopActivity.this).setTitle("Abrir no navegador?")
                        .setMessage("Serviço externo de "+target.getHost()+".")
                        .setPositiveButton("Abrir",(dialog,button)->web(target.toASCIIString())).setNegativeButton("Cancelar",null).show();
                }catch(IllegalArgumentException ignored){toast("Endereço inválido.");}
                return true;
            }
            @Override public void onPageStarted(WebView view,String url,Bitmap icon){
                if(!allowed(url)){view.stopLoading();fail();}
            }
            @Override public void onPageFinished(WebView view,String url){
                if(orbit!=null)return;
                CookieManager.getInstance().flush();
                String code=Links.code(url);
                if(!failed&&code!=null)setResult(RESULT_OK,new Intent().putExtra("visited",code));
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e){if(r.isForMainFrame())fail();}
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse e){if(r.isForMainFrame())fail();}
        });
        getOnBackPressedDispatcher().addCallback(this,new OnBackPressedCallback(true){
            @Override public void handleOnBackPressed(){back();}
        });
        open();
    }
    private boolean allowed(String url){
        if(url==null)return false;
        if(orbit!=null)return LOCAL.equals(url);
        try{return Links.inApp(URI.create(url));}catch(IllegalArgumentException e){return false;}
    }
    private void open(){
        failed=false;error.setVisibility(View.GONE);store.setVisibility(View.VISIBLE);
        if(orbit==null){store.loadUrl(Links.BASE+path);return;}
        try(InputStream in=getAssets().open("orbita.html");ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[8192];
            for(int n;(n=in.read(buf))!=-1;)out.write(buf,0,n);
            String data=Base64.encodeToString(orbit.getBytes(StandardCharsets.UTF_8),Base64.NO_WRAP);
            store.loadDataWithBaseURL(LOCAL,out.toString("UTF-8").replace("__KNT_SHOPS__",data),"text/html","utf-8",null);
        }catch(java.io.IOException e){fail();}
    }
    private void fail(){failed=true;progress.setVisibility(View.INVISIBLE);store.setVisibility(View.GONE);error.setVisibility(View.VISIBLE);}
    private void back(){if(!failed&&store.canGoBack())store.goBack();else finish();}
    @Override protected void onPause(){if(store!=null)store.onPause();super.onPause();}
    @Override protected void onResume(){super.onResume();if(store!=null)store.onResume();}
    @Override protected void onDestroy(){
        if(files!=null){files.onReceiveValue(null);files=null;}
        if(request!=null){request.deny();request=null;}
        if(store!=null){((LinearLayout)store.getParent()).removeView(store);store.stopLoading();store.destroy();store=null;}
        super.onDestroy();
    }
}
