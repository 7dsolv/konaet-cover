package com.konaet.lojas;

import android.app.AlertDialog;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.*;
import android.widget.*;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import org.json.*;

public final class MainActivity extends Screen {
    private final Directory api=new Directory();
    private final String[] pages={"Início","Salvas","Pedidos","Painel","Órbita"};
    private final String[] titles={"Encontre uma loja","Lojas salvas","Seus pedidos","Área do lojista"};
    private final String[] segments={"mercado","comida","moda","beleza","farmacia","servicos","geral"};
    private final String[] labels={"Mercado","Restaurante","Moda","Beleza","Farmácia","Serviços","Outros"};
    private LinearLayout body,results,menu,recent;
    private boolean returning;
    private ScrollView scroll;
    private EditText input;
    private Vault vault;
    private Bitmap art;
    private JSONArray history=new JSONArray(),listed;
    private int page,request;
    private String pending="";
    private OnBackPressedCallback back;
    private final ActivityResultLauncher<Intent> browse=registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),result->{
        if(result.getResultCode()!=RESULT_OK||result.getData()==null)return;
        String slug=result.getData().getStringExtra("visited");
        if(slug==null||!Links.CODE.matcher(slug).matches())return;
        api.get(slug,rows->{
            if(isDestroyed()||rows==null||rows.length()==0)return;
            JSONObject shop=rows.optJSONObject(0);
            if(shop!=null&&slug.equals(shop.optString("slug"))&&remember(shop,saved(slug),true)&&page==0)showRecent();
        });
    });

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        vault=new Vault(this);
        try{history=vault.read();}catch(Exception e){toast("Não foi possível abrir as lojas salvas neste aparelho.");}
        art=BitmapFactory.decodeResource(getResources(),R.drawable.segmentos);
        LinearLayout root=root(), top=stack(true);
        pad(top,20,12);
        ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.bag);
        mark.setClipToOutline(true);
        mark.setBackground(fill(BRAND,13));
        top.addView(mark,lp(40,40,0));gap(top,10);
        TextView brand=text("KONAET",17,INK,true);brand.setLetterSpacing(.12f);
        top.addView(brand);gap(top,6);top.addView(text("Lojas",17,MUTED,false),lp(0,WRAP,1));
        Button more=button("•••",false,this::settings);more.setContentDescription("Privacidade e ajuda");
        top.addView(more,lp(50,48,0));root.addView(top,lp(MATCH,WRAP,0));
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
        body=stack(false);scroll.addView(body);
        scroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            int side=Math.max(dp(18),(r-l-dp(660))/2);body.setPadding(side,dp(6),side,dp(30));
        });
        root.addView(scroll,lp(MATCH,0,1));
        menu=stack(true);menu.setBackgroundColor(WHITE);pad(menu,8,8);root.addView(menu,lp(MATCH,WRAP,0));
        back=new OnBackPressedCallback(false){@Override public void handleOnBackPressed(){show(0);}};
        getOnBackPressedDispatcher().addCallback(this,back);
        if(state==null && Intent.ACTION_SEND.equals(getIntent().getAction())){
            String code=Links.code(getIntent().getStringExtra(Intent.EXTRA_TEXT));
            if(code==null)toast("Compartilhe o link de uma loja KONAET.");else pending=code;
        }
        show(state==null?0:state.getInt("tab",0));
        if(page==0 && !pending.isEmpty() && state==null) lookup();
    }
    private void show(int index){
        if(input!=null){
            pending=Links.code(input.getText().toString());if(pending==null)pending="";
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(input.getWindowToken(),0);
        }
        input=null;request++;page=index;back.setEnabled(index!=0);
        menu.removeAllViews();body.removeAllViews();scroll.scrollTo(0,0);
        int[] icons={R.drawable.home,R.drawable.heart,R.drawable.orders,R.drawable.panel,R.drawable.orbita};
        for(int i=0;i<pages.length;i++){
            final int pos=i;
            Button tab=button(pages[i],false,()->{if(pos==4)orbit();else show(pos);});
            tab.setSelected(i==page);tab.setTextSize(12);tab.setTextColor(i==page?BRAND:MUTED);
            Drawable icon=getDrawable(icons[i]).mutate();icon.setTint(i==page?BRAND:MUTED);
            tab.setCompoundDrawablesWithIntrinsicBounds(null,icon,null,null);tab.setCompoundDrawablePadding(dp(5));
            tab.setBackground(fill(i==page?0xfff0eeff:WHITE,18));pad(tab,1,9);menu.addView(tab,lp(0,WRAP,1));
        }
        body.addView(text(titles[index],30,INK,true));gap(body,10);
        if(index==0)home();
        if(index==1||index==2){
            body.addView(text(index==1?"As lojas que você marcou como favoritas.":"Abra uma loja visitada para acompanhar os pedidos feitos neste aparelho.",15,MUTED,false));
            int count=0;
            for(int i=0;i<history.length();i++){
                JSONObject shop=history.optJSONObject(i);
                if(shop!=null && shop.optBoolean(index==2?"visited":"saved")){card(body,shop,index==2);count++;}
            }
            if(count==0){gap(body,22);body.addView(button("Encontrar loja",true,()->show(0)),lp(MATCH,WRAP,0));}
        }
        if(index==3)owner();
    }
    private void home(){
        body.addView(text("Busque pelo código ou descubra lojas por cidade e categoria.",15,MUTED,false));gap(body,14);
        LinearLayout search=stack(true);pad(search,7,7);GradientDrawable edge=fill(WHITE,22);edge.setStroke(dp(1),0xffd7dbeb);search.setBackground(edge);
        input=new EditText(this);input.setTextSize(16);input.setBackground(null);input.setHint("Código ou link");input.setHintTextColor(MUTED);input.setTextColor(INK);
        input.setSingleLine();input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setText(pending);input.setSelection(pending.length());pad(input,11,12);
        input.setOnEditorActionListener((v,a,e)->{if(a==EditorInfo.IME_ACTION_SEARCH){lookup();return true;}return false;});
        search.addView(input,lp(0,WRAP,1));search.addView(button("Buscar",true,this::lookup));
        body.addView(search,lp(MATCH,WRAP,0));gap(body,14);
        LinearLayout actions=stack(true);
        actions.addView(button("Explorar",true,()->inside("/rede")),lp(0,WRAP,1));gap(actions,6);
        actions.addView(button("Conversas",false,()->inside("/rede#chat")),lp(0,WRAP,1));gap(actions,6);
        actions.addView(button("Carteira",false,()->inside("/rede#carteira")),lp(0,WRAP,1));
        body.addView(actions,lp(MATCH,WRAP,0));gap(body,14);
        results=stack(false);body.addView(results,lp(MATCH,WRAP,0));
        recent=stack(false);body.addView(recent,lp(MATCH,WRAP,0));
        showRecent();
        if(listed==null){
            int id=request;
            api.get(null,data->{if(id!=request||isDestroyed())return;listed=data;displayDirectory();});
        }
        displayDirectory();
    }
    private void showRecent(){
        recent.removeAllViews();int count=0;
        for(int i=0;i<history.length()&&count<3;i++){
            JSONObject shop=history.optJSONObject(i);
            if(shop==null||!shop.optBoolean("visited"))continue;
            if(count++==0){gap(recent,16);recent.addView(text("Visitadas recentemente",19,INK,true));}
            card(recent,shop,false);
        }
    }
    @Override protected void onResume(){
        super.onResume();
        if(returning){
            returning=false;
            if(page==0){pending="";input=null;show(0);}
            else show(page);
        }
    }
    private void displayDirectory(){
        results.removeAllViews();
        if(listed!=null && listed.length()>0){
            results.addView(text("Explore as lojas",19,INK,true));
            for(int i=0;i<listed.length();i++)card(results,listed.optJSONObject(i),false);
        }else{
            promo(results,1,"Descubra o bairro","Lanches, moda e novidades das suas lojas favoritas.");
            gap(results,10);results.addView(button("Ver stories, lives e brindes",true,()->inside("/rede#stories")),lp(MATCH,WRAP,0));
            if(history.length()==0){
                gap(results,24);results.addView(text("Como começar",20,INK,true));
                tip(results,"1","Receba o link de uma loja","Cole o link da vitrine ou compartilhe com KONAET Lojas.");
                tip(results,"2","Explore a Órbita","Entre no mapa interativo, aproxime e colete drops, mesmo sem internet.");
            }
            if(listed==null){
                gap(results,10);results.addView(button("Atualizar lojas",false,()->show(0)));
            }
        }
    }
    private void lookup(){
        String code=Links.code(input.getText().toString());
        if(code==null){input.setError("Confira o código ou cole o link completo da loja.");return;}
        input.setText(code);input.setSelection(code.length());input.clearFocus();
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(input.getWindowToken(),0);
        int id=++request;
        results.removeAllViews();results.addView(text("Buscando a loja…",15,MUTED,false));
        api.get(code,rows->{
            if(id!=request || isDestroyed())return;
            results.removeAllViews();
            if(rows==null||rows.length()==0){
                results.addView(text(rows==null?"Sem conexão com o catálogo. Tente novamente.":"Loja não encontrada. Confira o endereço.",15,INK,true));gap(results,10);
                results.addView(button(rows==null?"Tentar de novo":"Limpar busca",false,()->{if(rows==null)lookup();else{input.setText("");show(0);}}));
                return;
            }
            JSONObject shop=rows.optJSONObject(0);
            if(shop!=null && code.equals(shop.optString("slug"))){
                card(results,shop,false);gap(results,10);
                results.addView(button("Limpar busca",false,()->{input.setText("");show(0);}));
            }
        });
    }
    private void promo(LinearLayout parent,int pos,String title,String desc){
        FrameLayout hero=new FrameLayout(this);hero.setBackground(fill(0xff14182b,24));hero.setClipToOutline(true);
        ImageView image=new ImageView(this);
        int w=art.getWidth()/2,h=art.getHeight()/4;
        image.setImageBitmap(Bitmap.createBitmap(art,pos%2*w+2,pos/2*h+2,w-4,h-4));
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        hero.addView(image,new FrameLayout.LayoutParams(MATCH,MATCH));
        LinearLayout overlay=stack(false);overlay.setMinimumHeight(dp(170));overlay.setGravity(Gravity.CENTER_VERTICAL);
        overlay.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xed101224,0xb1121424,0x20101018}));
        overlay.setPadding(dp(20),dp(20),dp(90),dp(20));
        TextView heading=text(title,24,WHITE,true);heading.setMaxLines(3);heading.setEllipsize(android.text.TextUtils.TruncateAt.END);
        overlay.addView(heading);gap(overlay,7);overlay.addView(text(desc,14,WHITE,false));
        hero.addView(overlay,new FrameLayout.LayoutParams(MATCH,WRAP));parent.addView(hero,lp(MATCH,WRAP,0));
    }
    private void tip(LinearLayout parent,String number,String title,String copy){
        gap(parent,12);LinearLayout row=stack(true);row.setBackground(fill(WHITE,20));pad(row,16,17);
        TextView n=text(number,16,BRAND,true);n.setGravity(Gravity.CENTER);n.setBackground(fill(0xffeeecff,15));row.addView(n,lp(36,38,0));gap(row,12);
        LinearLayout col=stack(false);col.addView(text(title,16,INK,true));gap(col,5);col.addView(text(copy,14,MUTED,false));row.addView(col,lp(0,WRAP,1));parent.addView(row,lp(MATCH,WRAP,0));
    }
    private boolean saved(String slug){
        for(int i=0;i<history.length();i++){JSONObject item=history.optJSONObject(i);if(item!=null&&slug.equals(item.optString("slug")))return item.optBoolean("saved");}
        return false;
    }
    private boolean remember(JSONObject shop,boolean favorite,boolean visited){
        try{
            JSONObject place=new JSONObject().put("name",shop.getString("name")).put("slug",shop.getString("slug")).put("segment",shop.getString("segment")).put("saved",favorite);
            JSONArray next=new JSONArray();if(favorite||visited)next.put(place);
            int recent=0;
            for(int i=0;i<history.length();i++){
                JSONObject old=history.getJSONObject(i);
                if(old.getString("slug").equals(place.getString("slug"))){
                    if(!visited&&!favorite&&old.optBoolean("visited"))next.put(place);
                    if(old.optBoolean("visited"))visited=true;
                } else if(old.optBoolean("saved")||++recent<=18)next.put(old);
            }
            place.put("visited",visited);
            vault.save(next);history=next;return true;
        }catch(Exception e){toast("Não foi possível salvar neste aparelho.");return false;}
    }
    private void card(LinearLayout parent,JSONObject shop,boolean orders){
        if(shop==null)return;
        String slug=shop.optString("slug");if(!Links.CODE.matcher(slug).matches())return;
        int tile=java.util.Arrays.asList(segments).indexOf(shop.optString("segment"));if(tile<0)tile=6;
        String caption=labels[tile]+"  ·  "+slug;
        if(shop.has("openNow"))caption+="  ·  "+(shop.optBoolean("openNow")?"Aberta":"Fechada");
        gap(parent,12);
        LinearLayout item=stack(false);item.setBackground(fill(WHITE,24));pad(item,10,10);
        promo(item,tile,shop.optString("name"),caption);gap(item,10);
        LinearLayout row=stack(true);
        row.addView(button(orders?"Ver pedidos":"Abrir loja",true,()->{
            remember(shop,saved(slug),true);
            returning=true;
            startActivity(new Intent(this,ShopActivity.class).putExtra("slug",slug).putExtra("orders",orders));
        }),lp(0,WRAP,1));
        gap(row,8);
        Button save=button(saved(slug)?"Remover":"Salvar",false,()->{});
        save.setTag(slug);
        save.setOnClickListener(v->{
            boolean now=!saved(slug);
            if(remember(shop,now,false)){
                save.setText(now?"Remover":"Salvar");toast(now?"Loja salva":"Loja removida das favoritas");
                if(page==1)show(1);
                else if(page==0){
                    for(LinearLayout area:new LinearLayout[]{recent,results}){
                        Button peer=area.findViewWithTag(slug);
                        if(peer!=null)peer.setText(now?"Remover":"Salvar");
                    }
                }
            }
        });
        row.addView(save);item.addView(row,lp(MATCH,WRAP,0));parent.addView(item,lp(MATCH,WRAP,0));
    }
    private void inside(String path){
        listed=null;returning=true;
        browse.launch(new Intent(this,ShopActivity.class).putExtra("path",path));
    }
    private void orbit(){
        JSONArray items=new JSONArray();
        java.util.HashSet<String> known=new java.util.HashSet<>();
        for(JSONArray source:new JSONArray[]{history,listed}){
            if(source==null)continue;
            for(int i=0;i<source.length()&&items.length()<16;i++){
                JSONObject shop=source.optJSONObject(i);
                if(shop!=null&&known.add(shop.optString("slug")))items.put(shop);
            }
        }
        browse.launch(new Intent(this,ShopActivity.class).putExtra("orbit",items.toString()));
    }
    private void owner(){
        body.addView(text("Entre com e-mail ou crie sua loja aqui. Para conectar o GitHub, autorize no navegador e volte com o código.",15,MUTED,false));
        gap(body,18);promo(body,5,"Minha loja","Organize catálogo, pedidos e vendas.");
        gap(body,12);body.addView(button("Acessar minha loja",true,()->inside("/#loja")),lp(MATCH,WRAP,0));
        gap(body,10);body.addView(button("Criar minha loja",false,()->inside("/#criar-loja")),lp(MATCH,WRAP,0));
        gap(body,10);body.addView(button("Publicar story, brinde ou live",false,()->inside("/rede#estudio")),lp(MATCH,WRAP,0));
        String[][] targets={{"Pedidos","pedidos"},{"Produtos","produtos"},{"Aparência","aparencia"},{"Vendas e indicadores","numeros"}};
        for(int i=0;i<targets.length;i++){
            String[] target=targets[i];gap(body,12);
            body.addView(button(target[0],false,()->inside("/#loja/"+target[1])),lp(MATCH,WRAP,0));
        }
        gap(body,12);body.addView(button("Painel da conta",false,()->inside("/#overview")),lp(MATCH,WRAP,0));
        gap(body,12);body.addView(button("Conectar GitHub",false,()->inside("/acesso-app")),lp(MATCH,WRAP,0));
    }
    private void settings(){
        new AlertDialog.Builder(this).setTitle("KONAET Lojas  "+BuildConfig.VERSION_NAME)
            .setItems(new String[]{"Privacidade","Ajuda e contato","Solicitar exclusão da conta","Limpar dados do aplicativo"},(dialog,which)->{
                if(which<2){inside(which==0?"/app#privacidade":"/suporte");return;}
                if(which==2){inside("/rede#exclusao");return;}
                new AlertDialog.Builder(this).setTitle("Limpar neste aparelho?")
                    .setMessage("Remove lojas salvas, sacolas, favoritos e links dos pedidos neste app. Pedidos na loja e sessões do navegador continuam ativos.")
                    .setNegativeButton("Cancelar",null).setPositiveButton("Limpar",(d,w)->{
                        vault.clear();history=new JSONArray();listed=null;pending="";input=null;
                        WebStorage.getInstance().deleteAllData();
                        CookieManager.getInstance().removeAllCookies(null);
                        WebView temp=new WebView(this);temp.clearCache(true);temp.destroy();
                        show(0);toast("Dados locais removidos");
                    }).show();
            }).show();
    }
    @Override protected void onSaveInstanceState(Bundle b){
        b.putInt("tab",page);super.onSaveInstanceState(b);
    }
    @Override protected void onDestroy(){api.close();super.onDestroy();}
}
