package com.konaet.lojas;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONArray;

/** A chave fica no Android Keystore. O arquivo contém somente o histórico cifrado do app. */
final class Vault {
    private static final String ALIAS="lojas.v1";
    private final SharedPreferences data;
    Vault(Context c){data=c.getSharedPreferences("places",Context.MODE_PRIVATE);}

    private SecretKey key() throws Exception {
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if(store.containsAlias(ALIAS)) return (SecretKey)store.getKey(ALIAS,null);
        KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return generator.generateKey();
    }

    JSONArray read() throws Exception {
        String value=data.getString("shops",null);
        if(value==null) return new JSONArray();
        byte[] blob=Base64.decode(value,Base64.NO_WRAP);
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,blob,0,12));
        return new JSONArray(new String(cipher.doFinal(blob,12,blob.length-12),StandardCharsets.UTF_8));
    }

    void save(JSONArray list) throws Exception {
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,key());
        byte[] encrypted=cipher.doFinal(list.toString().getBytes(StandardCharsets.UTF_8));
        byte[] iv=cipher.getIV();
        if(iv.length!=12) throw new java.security.GeneralSecurityException();
        byte[] result=Arrays.copyOf(iv,iv.length+encrypted.length);
        System.arraycopy(encrypted,0,result,iv.length,encrypted.length);
        data.edit().putString("shops",Base64.encodeToString(result,Base64.NO_WRAP)).apply();
    }

    void clear(){data.edit().clear().apply();}
}
