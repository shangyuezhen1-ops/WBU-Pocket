#Requires -Version 7.2
# Windows / PowerShell 7 / JDK 21, Android SDK platform and build-tools 36.
[CmdletBinding()]
param([string]$Sdk = $env:ANDROID_HOME, [string]$Photo = "", [switch]$TestsOnly)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version 3
if (!$Sdk) { $Sdk = $env:ANDROID_SDK_ROOT }
if (!$Sdk) { $Sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$platform = Join-Path $Sdk 'platforms\android-36\android.jar'
$bt = Join-Path $Sdk 'build-tools\36.0.0'
$jar = 'build\deps\core-3.5.4.jar'
$hash = '71DE5D89341B5FCF5DD89DA7F44E84D825D0E084CDF3EC77C9ABE26B0F0CEB13'
function Invoke-BuildTool {
    param([string]$Program, [string[]]$Arguments)
    & $Program @Arguments
    if ($LASTEXITCODE -ne 0) { throw "Build stopped at $Program, code $LASTEXITCODE" }
}
Push-Location $PSScriptRoot
try {
    $null=New-Item -ItemType Directory -Force 'build\deps','dist'
    if (!(Test-Path -LiteralPath $jar)) {
        Invoke-WebRequest 'https://repo.maven.apache.org/maven2/com/google/zxing/core/3.5.4/core-3.5.4.jar' -OutFile $jar
    }
    if ((Get-FileHash -Algorithm SHA256 -LiteralPath $jar).Hash -ne $hash) { throw 'ZXing hash mismatch' }
    $src = 'src\io\github\wbupocket'
    $out = "build\out-$([guid]::NewGuid().ToString('N').Substring(0,8))"
    $null=New-Item -ItemType Directory -Force "$out\tests","$out\classes","$out\gen","$out\dex","$out\assets"
    Invoke-BuildTool javac @('-encoding','UTF-8','-cp',$jar,'-d',"$out\tests","$src\Decoder.java","$src\Route.java",'tests\CoreTests.java')
    $testArgs = @('-cp',"$out\tests;$jar",'io.github.wbupocket.CoreTests')
    if ($Photo) { $testArgs+=$Photo }
    Invoke-BuildTool java $testArgs
    Invoke-BuildTool node @('tests/adapter.test.js')
    Invoke-BuildTool node @('tests/appearance.test.js')
    if ($TestsOnly) { return }
    $version = ([xml](Get-Content -LiteralPath 'AndroidManifest.xml' -Raw -Encoding utf8)).manifest.versionName
    if ($version -notmatch '^[0-9A-Za-z][0-9A-Za-z._+-]*$') { throw 'Invalid APK versionName' }
    if (!(Test-Path -LiteralPath $platform)) { throw 'Set ANDROID_HOME to SDK with Android 36 installed' }
    Copy-Item -LiteralPath 'assets\scan.js','assets\appearance.js','assets\appearance.css','assets\campus.svg','licenses\Apache-2.0.txt','licenses\NOTICE.txt' -Destination "$out\assets"
    Invoke-BuildTool "$bt\aapt2.exe" @('compile','--dir','res','-o',"$out\resources.zip")
    Invoke-BuildTool "$bt\aapt2.exe" @('link','-o',"$out\base.apk",'-I',$platform,'--manifest','AndroidManifest.xml','--java',"$out\gen",'-A',"$out\assets","$out\resources.zip")
    $sources = @(Get-ChildItem -Path $src,"$out\gen" -Recurse -Filter '*.java' | ForEach-Object { $_.FullName })
    Invoke-BuildTool javac (@('-encoding','UTF-8','--release','11','-g:none','-classpath',"$platform;$jar",'-d',"$out\classes") + $sources)
    Invoke-BuildTool jar @('--create','--file',"$out\app.jar",'-C',"$out\classes",'.')
    Invoke-BuildTool java @('-cp',"$bt\lib\d8.jar",'com.android.tools.r8.D8','--release','--min-api','26','--lib',$platform,'--output',"$out\dex","$out\app.jar",$jar)
    Invoke-BuildTool jar @('uf',"$out\base.apk",'-C',"$out\dex",'classes.dex')
    Invoke-BuildTool "$bt\zipalign.exe" @('-P','16','-f','4',"$out\base.apk","$out\aligned.apk")

    # Dedicated per-Windows-user signing key. The password is encrypted with Windows DPAPI.
    $private = Join-Path $env:LOCALAPPDATA 'WbuPocket\signing'
    $null = New-Item -ItemType Directory -Force $private
    $keys = Join-Path $private 'local.p12'
    $protected = Join-Path $private 'local.dpapi'
    if (!(Test-Path -LiteralPath $protected)) {
        if (Test-Path -LiteralPath $keys) { throw 'Missing password for the existing local key' }
        $bytes = [Security.Cryptography.RandomNumberGenerator]::GetBytes(36)
        $sec = ConvertTo-SecureString ([Convert]::ToBase64String($bytes)) -AsPlainText -Force
        ConvertFrom-SecureString $sec | Set-Content -LiteralPath $protected -Encoding ASCII
    }
    $secure = ConvertTo-SecureString (Get-Content -LiteralPath $protected -Raw).Trim()
    $env:WBU_LOCAL_SIGN_PASS = [Net.NetworkCredential]::new('', $secure).Password
    if (!(Test-Path -LiteralPath $keys)) {
        Invoke-BuildTool keytool @('-genkeypair','-keystore',$keys,'-alias','wbupocket','-dname','CN=WBU Pocket Local Test','-keyalg','RSA','-keysize','3072','-validity','10000','-storetype','PKCS12','-storepass:env','WBU_LOCAL_SIGN_PASS','-noprompt')
    }
    $apk = "dist\WBU-Pocket-$version.apk"
    $sign = @('-jar',"$bt\lib\apksigner.jar")
    Invoke-BuildTool java ($sign + @('sign','--ks',$keys,'--ks-key-alias','wbupocket','--ks-pass','env:WBU_LOCAL_SIGN_PASS','--v4-signing-enabled','false','--out',$apk,"$out\aligned.apk"))
    Invoke-BuildTool java ($sign + @('verify','--verbose','--print-certs',$apk))
    Invoke-BuildTool "$bt\zipalign.exe" @('-c','-P','16','4',$apk)
    $digest=(Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash.ToLowerInvariant()
    Write-Output "$digest  $apk"
} finally {
    Remove-Item -LiteralPath Env:\WBU_LOCAL_SIGN_PASS -ErrorAction SilentlyContinue
    Pop-Location
}
