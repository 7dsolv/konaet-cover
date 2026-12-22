package com.konaet.lojas;

import java.net.URI;
import org.junit.Test;
import static org.junit.Assert.*;

public class LinksTest {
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
}
