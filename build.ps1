param(
    [string]$Platform = "$env:ANDROID_HOME\platforms\android-35\android.jar",
    [string]$Tools = "$env:ANDROID_HOME\build-tools\35.0.1"
)
$ErrorActionPreference = 'Stop'
function Invoke-Checked([string]$program, [string[]]$parameters) {
    & $program @parameters
    if ($LASTEXITCODE -ne 0) { throw "$program failed ($LASTEXITCODE)" }
}
$Platform = (Resolve-Path -LiteralPath $Platform).Path
$Tools = (Resolve-Path -LiteralPath $Tools).Path
$src = Join-Path $PSScriptRoot 'app\src\main'
$sign = Join-Path $PSScriptRoot '.signing'
$dest = Join-Path $PSScriptRoot 'build'
$work = Join-Path $dest ([Guid]::NewGuid().ToString('N').Substring(0,10))
New-Item -Type Directory -Force -Path $sign, "$work\classes","$work\dex","$work\gen","$work\test" | Out-Null
Push-Location $work
try {
    $manifest = [IO.File]::ReadAllText("$src\AndroidManifest.xml").Replace('<manifest ', '<manifest package="cn.tapdot.clicker" ')
    [IO.File]::WriteAllText("$work\AndroidManifest.xml",$manifest)
    $pkg = "$src\java\cn\tapdot\clicker"
    Invoke-Checked javac @('-encoding','UTF-8','-d','test',"$pkg\Plan.java","$pkg\TapLoop.java","$PSScriptRoot\tests\LoopTest.java")
    Invoke-Checked java @('-cp','test','cn.tapdot.clicker.LoopTest')
    Invoke-Checked "$Tools\aapt2.exe" @('compile','--dir',"$src\res",'-o','resources.zip')
    Invoke-Checked "$Tools\aapt2.exe" @('link','-o','raw.apk','-I',$Platform,'--manifest','AndroidManifest.xml','--java','gen','--min-sdk-version','24','--target-sdk-version','35','--version-code','1','--version-name','1.0','resources.zip')
    $files = Get-ChildItem -Path "$src\java","$work\gen" -Recurse -Filter '*.java' | Select-Object -ExpandProperty FullName
    Invoke-Checked javac (@('-encoding','UTF-8','-source','8','-target','8','-bootclasspath',"$Platform;$Tools\core-lambda-stubs.jar",'-d','classes') + $files)
    Invoke-Checked jar @('cf','program.jar','-C','classes','.')
    Invoke-Checked java @('-cp',"$Tools\lib\d8.jar",'com.android.tools.r8.D8','--release','--lib',$Platform,'--min-api','24','--output','dex','program.jar')
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $archive = [IO.Compression.ZipFile]::Open("$work\raw.apk", [IO.Compression.ZipArchiveMode]::Update)
    try {
        [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive,"$work\dex\classes.dex",'classes.dex') | Out-Null
    } finally { $archive.Dispose() }
    Invoke-Checked "$Tools\zipalign.exe" @('-f','4','raw.apk','aligned.apk')
    $key = "$sign\tapdot.p12"
    $password = "$sign\local.pass"
    if (!(Test-Path -LiteralPath $key)) {
        $random = [Security.Cryptography.RandomNumberGenerator]::Create()
        $bytes = New-Object byte[] 32
        $random.GetBytes($bytes)
        $random.Dispose()
        [IO.File]::WriteAllText($password,[Convert]::ToBase64String($bytes),[Text.Encoding]::ASCII)
        Invoke-Checked keytool @('-genkeypair','-keystore',$key,'-storetype','PKCS12','-alias','tapdot','-storepass:file',$password,'-keyalg','RSA','-keysize','3072','-validity','10000','-dname','CN=TapDot Local')
    }
    $signer = "$Tools\lib\apksigner.jar"
    Invoke-Checked java @('-jar',$signer,'sign','--ks',$key,'--ks-pass',"file:$password",'--v4-signing-enabled','false','--out','TapDot.apk','aligned.apk')
    Invoke-Checked java @('-jar',$signer,'verify','--verbose','--print-certs','TapDot.apk')
    Invoke-Checked "$Tools\zipalign.exe" @('-c','4','TapDot.apk')
    Invoke-Checked "$Tools\aapt2.exe" @('dump','badging','TapDot.apk')
    Copy-Item -LiteralPath 'TapDot.apk' -Destination "$dest\TapDot.apk"
} finally { Pop-Location }
