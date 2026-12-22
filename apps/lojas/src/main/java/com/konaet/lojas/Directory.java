package com.konaet.lojas;

import android.os.Handler;
import android.os.Looper;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONArray;
import org.json.JSONObject;

final class Directory {
    private final ExecutorService executor=Executors.newFixedThreadPool(2);
    private final Handler ui=new Handler(Looper.getMainLooper());

    void get(String code, Consumer<JSONArray> render) {
        if(code!=null && !Links.CODE.matcher(code).matches()) throw new IllegalArgumentException();
        executor.execute(()->{
            try {
                JSONArray rows=load(code==null?"/api/lojas-app":"/api/lojas-app/"+code);
                ui.post(()->render.accept(rows));
            } catch(Exception ignored) { ui.post(()->render.accept(null)); }
        });
    }

    private JSONArray load(String path) throws Exception {
        HttpsURLConnection connection=(HttpsURLConnection)new URL(Links.BASE+path).openConnection();
        connection.setConnectTimeout(7000);
        connection.setReadTimeout(9000);
        connection.setUseCaches(false);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("Accept","application/json");
        try {
            int status=connection.getResponseCode();
            if(status==404) return new JSONArray();
            if(status!=200) throw new java.io.IOException();
            try(InputStream input=connection.getInputStream(); ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
                byte[] buf=new byte[4096];
                for(int n;(n=input.read(buf))!=-1;){
                    if(bytes.size()+n>256*1024) throw new java.io.IOException();
                    bytes.write(buf,0,n);
                }
                return new JSONObject(bytes.toString("UTF-8")).getJSONArray("shops");
            }
        } finally {connection.disconnect();}
    }

    void close(){executor.shutdownNow();ui.removeCallbacksAndMessages(null);}
}
