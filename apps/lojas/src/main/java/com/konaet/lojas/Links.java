package com.konaet.lojas;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

final class Links {
    static final String BASE = "https://" + BuildConfig.HOST;
    static final Pattern CODE = Pattern.compile("[a-z0-9-]{1,48}");
    private Links() {}

    static boolean locationAllowed(String url,String origin) {
        if(url==null||origin==null)return false;
        try{
            URI page=URI.create(url);
            return local(page)&&local(URI.create(origin))&&"/rede".equals(page.getRawPath())&&
                page.getRawFragment()!=null&&page.getRawFragment().matches("rotas(?:/loja/[a-z0-9-]{1,48})?");
        }catch(IllegalArgumentException e){return false;}
    }

    static boolean local(URI uri) {
        return "https".equalsIgnoreCase(uri.getScheme()) && BuildConfig.HOST.equalsIgnoreCase(uri.getRawAuthority())
            && uri.getUserInfo()==null && uri.getPort()==-1;
    }

    static String code(String text) {
        if (text == null || text.length()>2048) return null;
        String value=text.trim().toLowerCase(Locale.ROOT);
        if (CODE.matcher(value).matches()) return value;
        try {
            URI u=URI.create(value);
            if (!local(u) || !u.getRawPath().matches("/loja/[a-z0-9-]{1,48}/?")) return null;
            // Só o endereço público pode ser salvo ou compartilhado. Nunca copie tokens da conversa.
            return u.getRawPath().split("/")[2];
        } catch (IllegalArgumentException ignored) { return null; }
    }

    static boolean shopPage(URI uri,String slug) {
        String path=uri.getRawPath();
        return local(uri) && CODE.matcher(slug).matches() && path!=null &&
            path.matches("/loja/"+Pattern.quote(slug)+"(?:/pedido/[A-Za-z0-9_-]{20,40})?/?");
    }

    static String store(String slug) {
        if(!CODE.matcher(slug).matches()) throw new IllegalArgumentException();
        return BASE+"/loja/"+slug;
    }
    static boolean inApp(URI uri) {
        if(!local(uri))return false;
        String p=uri.getRawPath();
        return p!=null && (p.matches("/(?:entrar|acesso-app|rede|app|guias|privacidade|privacy|termos|terms|suporte|support|ajuda|index\\.html)?")
            || p.matches("/loja/[a-z0-9-]{1,48}(?:/totem|/chamada|/pedido/[A-Za-z0-9_-]{20,40})?/?"));
    }
}
