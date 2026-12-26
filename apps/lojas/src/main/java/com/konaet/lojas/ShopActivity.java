package com.konaet.lojas;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.*;
import android.widget.*;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import java.net.URI;
import java.util.*;

public final class ShopActivity extends Screen {
    private WebView store;
    private ProgressBar progress;
    private LinearLayout error;
    private String slug,path;
    private boolean failed;
    private PermissionRequest request;
    private ValueCallback<Uri[]> files;
    private GeolocationPermissions.Callback location;
    private String locationOrigin;
    private final ActivityResultLauncher<String[]> gps=registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),result->{
        resolveLocation(Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION))||
            Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION)));
    });
    private void resolveLocation(boolean allow){
        GeolocationPermissions.Callback cb=location;
        String origin=locationOrigin;
        location=null;locationOrigin=null;
        if(cb!=null)cb.invoke(origin,allow&&!isFinishing()&&store!=null&&Links.locationAllowed(store.getUrl(),origin),false);
    }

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
            return Links.local(page)&&Links.local(origin)&&"/rede".equals(page.getRawPath());
        }catch(IllegalArgumentException e){return false;}
    }
    private void media(PermissionRequest r){
        if(request!=null||!mayCapture(r)){r.deny();return;}
        List<String> needs=new ArrayList<>();
        for(String item:r.getResources()){
            if(PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(item))needs.add(Manifest.permission.RECORD_AUDIO);
            else if(PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(item))needs.add(Manifest.permission.CAMERA);
            else{r.deny();return;}
        }
        if(needs.isEmpty()){r.deny();return;}
        request=r;perms.launch(needs.toArray(new String[0]));
    }
    @SuppressLint("SetJavaScriptEnabled") // Somente páginas próprias HTTPS ou o mapa local isolado. Sem ponte nativa.
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        slug=getIntent().getStringExtra("slug");path=getIntent().getStringExtra("path");
        if(slug!=null){
            if(!Links.CODE.matcher(slug).matches()){finish();return;}
            path="/loja/"+slug+(getIntent().getBooleanExtra("orders",false)?"#pedidos":"");
        }
        if(path==null||!Links.inApp(URI.create(Links.BASE+path))){finish();return;}
        LinearLayout root=root(),bar=stack(true);pad(bar,8,1);
        bar.addView(button("‹  Voltar",false,this::back));
        TextView title=text("KONAET",14,INK,true);title.setGravity(android.view.Gravity.CENTER);title.setLetterSpacing(.1f);
        bar.addView(title,lp(0,WRAP,1));
        if(slug!=null)bar.addView(button("Enviar loja",false,()->share(slug)));
        else bar.addView(button("Início",false,this::finish));
        root.addView(bar,lp(MATCH,WRAP,0));
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        root.addView(progress,lp(MATCH,3,0));
        error=stack(false);pad(error,22,32);error.setVisibility(View.GONE);
        error.addView(text("Não foi possível abrir esta tela",24,INK,true));
        gap(error,10);error.addView(text("Confira sua conexão para carregar os dados da comunidade.",16,MUTED,false));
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
        settings.setGeolocationEnabled(true);
        settings.setJavaScriptEnabled(true);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        CookieManager.getInstance().setAcceptThirdPartyCookies(store,false);
        WebView.setWebContentsDebuggingEnabled(false);
        store.setWebChromeClient(new WebChromeClient(){
            @Override public void onGeolocationPermissionsShowPrompt(String origin,GeolocationPermissions.Callback cb){
                if(location!=null||store==null||!Links.locationAllowed(store.getUrl(),origin)||isFinishing()){
                    cb.invoke(origin,false,false);return;
                }
                location=cb;locationOrigin=origin;
                gps.launch(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION});
            }
            @Override public void onGeolocationPermissionsHidePrompt(){resolveLocation(false);}
            @Override public void onProgressChanged(WebView view,int n){progress.setProgress(n);progress.setVisibility(n==100||failed?View.INVISIBLE:View.VISIBLE);}
            @Override public void onPermissionRequest(PermissionRequest r){media(r);}
            @Override public void onPermissionRequestCanceled(PermissionRequest r){if(request==r)request=null;}
            @Override public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> cb,FileChooserParams params){
                if(files!=null||!allowed(view.getUrl()))return false;
                files=cb;
                try{chooser.launch(view.getUrl().startsWith(Links.BASE+"/rede")?new String[]{"image/*","video/*"}:new String[]{"image/*"});}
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
        try{return Links.inApp(URI.create(url));}catch(IllegalArgumentException e){return false;}
    }
    private void open(){
        failed=false;error.setVisibility(View.GONE);store.setVisibility(View.VISIBLE);
        store.loadUrl(Links.BASE+path);
    }
    private void fail(){failed=true;progress.setVisibility(View.INVISIBLE);store.setVisibility(View.GONE);error.setVisibility(View.VISIBLE);}
    private void back(){if(!failed&&store.canGoBack())store.goBack();else finish();}
    // The permission overlay pauses the activity while the page is still visible.
    // Pausing WebView here cancels the first location watch before it gets a fix.
    @Override protected void onPause(){
        if(store!=null&&location==null)store.onPause();
        super.onPause();
    }
    @Override protected void onStop(){
        if(location!=null){
            resolveLocation(false);
            if(store!=null)store.onPause();
        }
        super.onStop();
    }
    @Override protected void onResume(){super.onResume();if(store!=null)store.onResume();}
    @Override protected void onDestroy(){
        resolveLocation(false);
        if(files!=null){files.onReceiveValue(null);files=null;}
        if(request!=null){request.deny();request=null;}
        if(store!=null){((LinearLayout)store.getParent()).removeView(store);store.stopLoading();store.destroy();store=null;}
        super.onDestroy();
    }
}
