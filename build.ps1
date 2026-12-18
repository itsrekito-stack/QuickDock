$ErrorActionPreference = 'Stop'
$root = if ($env:QUICKDOCK_SDK) { $env:QUICKDOCK_SDK } else { "$env:LOCALAPPDATA/QuickDockSDK" }
$b = "$root/tools/android-15"
$j = "$root/platform/android-35/android.jar"
function Invoke-BuildStep($exe) {
    & $exe @args
    if ($LASTEXITCODE) { throw "$exe failed ($LASTEXITCODE)" }
}
Set-Location $PSScriptRoot
$classes = "out/classes-"+[guid]::NewGuid().ToString('N')
New-Item -ItemType Directory -Force $classes | Out-Null
Invoke-BuildStep javac -encoding UTF-8 -d out/test src/Rules.java tests/RulesTest.java
Invoke-BuildStep java -ea -cp out/test dev.quickdock.island.RulesTest
Invoke-BuildStep javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$j;$b/core-lambda-stubs.jar" -d $classes (Get-ChildItem src/*.java).FullName
Invoke-BuildStep jar cf out/app.jar -C $classes .
Invoke-BuildStep java -cp "$b/lib/d8.jar" com.android.tools.r8.D8 --min-api 30 --lib $j --output out out/app.jar
Invoke-BuildStep "$b/aapt2.exe" compile --dir res -o out/res.zip
Invoke-BuildStep "$b/aapt2.exe" link -I $j --manifest AndroidManifest.xml --rename-manifest-package dev.quickdock.preview -o out/raw.apk out/res.zip
Invoke-BuildStep jar uf out/raw.apk -C out classes.dex
Invoke-BuildStep "$b/zipalign.exe" -f 4 out/raw.apk out/aligned.apk
$key = "$root/preview.jks"
if (!(Test-Path $key)) {
    Invoke-BuildStep keytool -genkeypair -keystore $key -storepass android -alias dock -keyalg RSA -keysize 3072 -validity 10000 -dname CN=QuickDockPreview
}
Invoke-BuildStep java -jar "$b/lib/apksigner.jar" sign --ks $key --ks-pass pass:android --out QuickDock-0.4.3.apk out/aligned.apk
Invoke-BuildStep java -jar "$b/lib/apksigner.jar" verify --verbose QuickDock-0.4.3.apk
