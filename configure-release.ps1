param(
    [string]$KeyPath = "$env:LOCALAPPDATA/QuickDockSDK/preview.jks",
    [string]$Alias = "dock",
    [switch]$MakePublic
)
$ErrorActionPreference = 'Stop'
$repo = 'itsrekito-stack/QuickDock'
if (!(Test-Path -LiteralPath $KeyPath -PathType Leaf)) {
    throw "Signing key not found at $KeyPath. Specify the existing APK's keystore with -KeyPath."
}
function Check-Exit($step) { if ($LASTEXITCODE) { throw "$step failed" } }
gh auth status
if ($LASTEXITCODE) { gh auth login; Check-Exit 'GitHub login' }
gh repo view $repo --json nameWithOwner,visibility
Check-Exit 'Repository access'
if ($MakePublic) {
    $confirm = Read-Host "Publish the source code and full history of $repo? Type PUBLIC"
    if ($confirm -ne 'PUBLIC') { throw 'Visibility change cancelled.' }
    gh repo edit $repo --visibility public --accept-visibility-change-consequences
    Check-Exit 'Public visibility'
}
$pass = Read-Host 'Keystore password (default Windows preview key: android)' -AsSecureString
$plain = [System.Net.NetworkCredential]::new('', $pass).Password
if (!$plain) { throw 'Password is required.' }
try {
    [Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path -LiteralPath $KeyPath).Path)) | gh secret set QUICKDOCK_KEYSTORE_BASE64 --repo $repo
    Check-Exit 'Keystore secret'
    $plain | gh secret set QUICKDOCK_STOREPASS --repo $repo
    Check-Exit 'Store password secret'
    $plain | gh secret set QUICKDOCK_KEYPASS --repo $repo
    Check-Exit 'Key password secret'
    $Alias | gh secret set QUICKDOCK_KEY_ALIAS --repo $repo
    Check-Exit 'Key alias secret'
    gh workflow run release.yml --repo $repo --ref main
    Check-Exit 'Release workflow'
    Write-Host 'Release started. Check https://github.com/itsrekito-stack/QuickDock/actions'
} finally {
    $plain = $null
    $pass.Dispose()
}
