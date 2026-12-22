param([Parameter(Mandatory)][string]$Domain,[switch]$NewKey)
$ErrorActionPreference='Stop'
if($Domain -notmatch '^[a-z0-9-]+(\.[a-z0-9-]+)+$'){throw 'Informe somente o dominio de producao.'}
$folder=Join-Path $env:USERPROFILE '.konaet\android\com.konaet.lojas'
$store=Join-Path $folder 'lojas-upload.p12'
$secret=Join-Path $folder 'senha.dpapi'
$aliasName='lojas-upload'
if($NewKey){
    if((Test-Path -LiteralPath $store) -or (Test-Path -LiteralPath $secret)){throw 'Chave existente. Use sem NewKey.'}
    [IO.Directory]::CreateDirectory($folder)|Out-Null
    $sid=[Security.Principal.WindowsIdentity]::GetCurrent().User.Value
    & icacls.exe $folder /inheritance:r /grant:r "*${sid}:(OI)(CI)F" | Out-Null
    if($LASTEXITCODE){throw 'Permissoes'}
    $bytes=New-Object byte[] 36
    $generator=[Security.Cryptography.RandomNumberGenerator]::Create()
    $generator.GetBytes($bytes)
    $generator.Dispose()
    $secure=ConvertTo-SecureString ([Convert]::ToBase64String($bytes)) -AsPlainText -Force
    [Array]::Clear($bytes,0,$bytes.Length)
    $secure|ConvertFrom-SecureString|Set-Content -LiteralPath $secret -Encoding ASCII
}
if(!(Test-Path -LiteralPath $secret)){throw 'Chave nao encontrada'}
Push-Location $PSScriptRoot
try{
    $safe=ConvertTo-SecureString (Get-Content -LiteralPath $secret -Raw).Trim()
    $env:LOJAS_PASSWORD=([System.Net.NetworkCredential]::new('',$safe)).Password
    $env:LOJAS_STORE=$store
    $env:LOJAS_ALIAS=$aliasName
    $env:LOJAS_HOST=$Domain
    if($NewKey){
        & keytool.exe -genkeypair -keystore $store -storetype PKCS12 -storepass:env LOJAS_PASSWORD -keypass:env LOJAS_PASSWORD -alias $aliasName -keyalg RSA -keysize 3072 -sigalg SHA256withRSA -validity 10950 -dname 'CN=KONAET Lojas, O=KONAET, C=BR' -noprompt
        if($LASTEXITCODE){throw 'Falha ao gerar chave'}
    }
    if(!(Test-Path -LiteralPath $store)){throw 'Arquivo de assinatura ausente'}
    & ..\android\gradlew.bat --no-daemon --no-configuration-cache --console=plain --max-workers=3 testDebugUnitTest lintDebug assembleRelease bundleRelease
    if($LASTEXITCODE){throw 'Falha na compilacao'}
}finally{
    $env:LOJAS_PASSWORD=$null
    $env:LOJAS_STORE=$null
    $env:LOJAS_ALIAS=$null
    Pop-Location
}
