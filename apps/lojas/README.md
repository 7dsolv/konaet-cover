# KONAET Lojas para Android

Aplicativo independente de compras e acesso do lojista. Usa o pacote `com.konaet.lojas`, Android 9 ou superior, versão 1.3.0 e API de destino 36. Compartilha o Gradle Wrapper com o projeto vizinho. O aplicativo de simulação Cover continua com seu próprio pacote e manifesto.

## Localização em Rotas

A localização é opcional. Em Rotas, você pode escolher os pontos manualmente ou autorizar o GPS enquanto a tela está aberta. O modo Só GPS usa a posição no aparelho. O mapa online informa ao OpenFreeMap seu IP e a região exibida. A busca por nome envia o texto ao Photon através do KONAET. Ao confirmar uma rota online, você envia origem e destino pelo KONAET ao serviço OSRM da FOSSGIS, que registra a consulta. O KONAET não mantém um histórico desses trajetos. Para atualizar uma rota online é preciso confirmar outra consulta.

O WebView autoriza o pedido somente para a origem HTTPS configurada em `/rede#rotas` e `/rede#rotas/loja/<slug>`. Aceita a escolha de localização aproximada do Android. Nenhuma permissão de localização em segundo plano é solicitada. O app requer a interface do Revenue Engine 1.18.0 para esta função.

## Funcionalidade

- O cliente pode procurar por código, colar o endereço HTTPS da loja ou compartilhar um link com o aplicativo. O app descarta a consulta e os parâmetros privados antes de salvar a loja.
- A tela inicial mostra até 40 lojas que ativaram a divulgação. Cada proprietário pode alterar a opção em **Loja → Aparência**. A busca por código também encontra vitrines que ficam fora da lista.
- Favoritos e histórico de lojas são armazenados com AES-GCM e Android Keystore. Sacola, produtos marcados e links de acompanhamento usam o armazenamento da vitrine dentro do WebView. O menu de três pontos limpa os dados locais.
- A vitrine abre no WebView com a origem HTTPS configurada. Links externos exigem confirmação e abrem no navegador. O painel e o cadastro por e-mail utilizam o WebView. Apenas a autorização OAuth do GitHub exige o navegador. O código de retorno expira em dois minutos e é de uso único.
- O endereço público de acesso pode ser observado no cliente. Credenciais e autorização pertencem ao servidor. Nunca use uma URL com token ou senha na construção.

- A comunidade em /rede oferece descoberta por categoria e cidade, conversas, chamadas entre duas pessoas, stories de lojas, lives pequenas e brindes. O painel de Aparência permite ao dono optar pela divulgação. Para chamadas, mantenha a comunidade aberta. A mídia usa WebRTC direto. Redes com NAT restritivo podem impedir a conexão.
- Toda conta tem sua carteira de benefícios. É possível guardar um endereço público da Base como referência. O app não gera chaves de criptoativos nem movimenta dinheiro.
- Órbita abre /rede#orbita dentro do aplicativo, usando a mesma sessão da comunidade. A tela é online e lista apenas lojas divulgadas e publicações reais. Não há personagens, bairros ou conversas de demonstração no pacote.
- Para excluir uma conta, use o menu do aplicativo ou /rede#exclusao. A equipe da plataforma recebe o pedido. Limpar apenas dados locais não cancela a conta.

## Compilar

Use JDK 17, Android SDK 36 e Build Tools 36.0.0. Execute a partir de `apps/lojas`. No Linux ou macOS, use `../android/gradlew`.

```powershell
$env:LOJAS_HOST = 'lojas.exemplo.com'
..\android\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

Sem domínio, a variante de desenvolvimento usa um endereço reservado para testes. O servidor deve fornecer `GET /api/lojas-app` e `GET /api/lojas-app/{codigo}` com uma coleção `shops` contendo `slug`, `name`, `segment` e `openNow`. As demais páginas são `/loja/{codigo}`, `/loja/{codigo}#pedidos`, `/#loja`, `/app` e `/suporte`.

## Assinar

`release.ps1 -Domain lojas.exemplo.com` usa a chave local do usuário. Apenas ao começar um pacote sem chave existente, `-NewKey` cria um arquivo PKCS#12 e uma senha protegida pelo Windows no perfil do usuário em `.konaet/android/com.konaet.lojas`. A senha protegida por DPAPI depende deste perfil. Guarde cópia da chave e da senha em cofre seguro antes de trocar de computador. Não envie esses arquivos ao GitHub.

Para outros ambientes de assinatura, configure `LOJAS_HOST`, `LOJAS_STORE`, `LOJAS_PASSWORD` e `LOJAS_ALIAS` no ambiente protegido. Execute `assembleRelease bundleRelease`. Verifique a assinatura do APK com `apksigner verify` e o pacote de envio com `bundletool validate`. Os arquivos ficam em `build/outputs`. Incremente `versionCode` para cada atualização da Play.
