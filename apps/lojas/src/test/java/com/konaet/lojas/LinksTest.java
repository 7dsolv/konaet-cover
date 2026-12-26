package com.konaet.lojas;

import java.net.URI;
import org.junit.Test;
import static org.junit.Assert.*;

public class LinksTest {
    @Test public void onlyLocationOnFirstPartyRoutes(){
        assertTrue(Links.locationAllowed(Links.BASE+"/rede#rotas",Links.BASE+"/"));
        assertTrue(Links.locationAllowed(Links.BASE+"/rede#rotas/loja/kl",Links.BASE));
        assertFalse(Links.locationAllowed(Links.BASE+"/rede#rotas","https://example.org"));
        for(String path:new String[]{"/rede","/rede#orbita","/rede#rotas/acesso/kl","/loja/kl#rotas","/rede#rotas-outro"})
            assertFalse(Links.locationAllowed(Links.BASE+path,Links.BASE));
    }
    @Test public void cleanSharedLink(){
        assertEquals("loja-1",Links.code(" LOJA-1 "));
        assertEquals("loja-1",Links.code(Links.BASE+"/loja/loja-1?c=privado&p=9"));
        assertNull(Links.code(Links.BASE+"/loja/loja-1/pedido/privado"));
        assertNull(Links.code("um código inválido"));
    }
    @Test public void onlyFirstPartyStore(){
        assertTrue(Links.shopPage(URI.create(Links.store("casa")),"casa"));
        assertTrue(Links.shopPage(URI.create(Links.store("casa")+"/pedido/12345678901234567890"),"casa"));
        for(String u:new String[]{"file:///loja/casa","http://"+BuildConfig.HOST+"/loja/casa",Links.BASE+".invalid/loja/casa",Links.BASE+"@example.org/loja/casa",Links.BASE+":9000/loja/casa",Links.BASE+"/loja/fora", Links.BASE+"/loja/casa/../outra",Links.BASE+"/#loja",Links.BASE+"/loja/casa%2Foutra"})
            assertFalse(Links.shopPage(URI.create(u),"casa"));
    }
    @Test public void navigation(){
        for(String path:new String[]{"/#loja","/rede#chat","/rede#orbita","/loja/kl?p=3","/loja/kl","/conversas/../rede","/acesso-app","/entrar","/loja/kl/totem"})
            assertEquals(path,!path.contains(".."),Links.inApp(URI.create(Links.BASE+path)));
        for(String u:new String[]{Links.BASE+"/auth/github/login",Links.BASE+"/api/me","https://orbita.invalid/",Links.BASE+"/%2Frede","https://github.com/rede","https://"+BuildConfig.HOST+"@example.org/rede","file:///rede"})
            assertFalse(Links.inApp(URI.create(u)));
    }
}
