# Builds a local test fixture only. Run after build.ps1.
$ErrorActionPreference = 'Stop'
Set-Location "$PSScriptRoot/../.."
$root = if ($env:QUICKDOCK_SDK) { $env:QUICKDOCK_SDK } else { "$env:LOCALAPPDATA/QuickDockSDK" }
$b = "$root/tools/android-15"
$j = "$root/platform/android-35/android.jar"
function Invoke-FixtureStep($exe) {
    & $exe @args
    if ($LASTEXITCODE) { throw "$exe failed ($LASTEXITCODE)" }
}
New-Item -ItemType Directory -Force out/video | Out-Null
Invoke-FixtureStep javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$j;$b/core-lambda-stubs.jar" -d out/video tests/immersive/Video.java
Invoke-FixtureStep java -cp "$b/lib/d8.jar" com.android.tools.r8.D8 --min-api 30 --lib $j --output out/video out/video/dev/quickdock/test/youtube/Video.class
Invoke-FixtureStep "$b/aapt2.exe" link -I $j --manifest tests/immersive/AndroidManifest.xml -o out/video/base.apk
Invoke-FixtureStep jar uf out/video/base.apk -C out/video classes.dex
Invoke-FixtureStep "$b/zipalign.exe" -f 4 out/video/base.apk out/video/aligned.apk
Invoke-FixtureStep java -jar "$b/lib/apksigner.jar" sign --ks "$root/preview.jks" --ks-pass pass:android --out out/video/test.apk out/video/aligned.apk
