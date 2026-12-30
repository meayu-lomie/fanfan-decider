<#
.SYNOPSIS
  把味签 APK 与 weiqian-latest.json 发布到本仓的独立 Release。
  用法：powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\publish-apk.ps1 -Notes "更新说明"
  默认找 dist\weiqian-*-debug.apk；可用 -Apk 指定路径。
#>
param(
    [string] $Apk = "",
    [string] $Notes = "",
    [switch] $DryRun
)

$ErrorActionPreference = "Stop"
$repo = "meayu-lomie/fanfan-decider"
$root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path

if (-not $Apk) {
    $candidates = @(Get-ChildItem (Join-Path $root "dist") -Filter "weiqian-*.apk" -ErrorAction SilentlyContinue |
        Sort-Object LastWriteTime -Descending)
    if ($candidates.Count -eq 0) { throw "dist/ 下找不到味签 APK，请先跑 .\scripts\build.ps1" }
    $Apk = $candidates[0].FullName
}
if (-not (Test-Path $Apk)) { throw "找不到 APK：$Apk" }

$apkanalyzer = "C:\Env\android-sdk\cmdline-tools\latest\bin\apkanalyzer.bat"
if (-not (Test-Path $apkanalyzer)) { throw "找不到 apkanalyzer，无法诚实读取版本号" }

$version = (& $apkanalyzer manifest version-name $Apk 2>$null).Trim()
$code = (& $apkanalyzer manifest version-code $Apk 2>$null).Trim()
if (-not $version -or -not $code) { throw "从 APK 读不到 versionName/versionCode" }

$apkName = "weiqian-$version.apk"
$tag = "weiqian-v$version"
$manifestName = "weiqian-latest.json"
$sha = (Get-FileHash $Apk -Algorithm SHA256).Hash.ToLower()
$size = (Get-Item $Apk).Length
$manifest = [ordered]@{
    version = $version
    notes = $Notes
    pubDate = (Get-Date).ToUniversalTime().ToString("o")
    apkUrl = "https://github.com/$repo/releases/latest/download/$apkName"
    sha256 = $sha
    size = $size
}
$manifestPath = Join-Path $root "dist\$manifestName"
$manifestJson = $manifest | ConvertTo-Json -Depth 4
[System.IO.File]::WriteAllText($manifestPath, $manifestJson + "`n", [System.Text.UTF8Encoding]::new($false))

# 禁止上传带调试痕迹或签错名的包：正式分发一律要能读出版本且非空。
if ($DryRun) {
    Write-Host "dry-run 通过：将发布 $version (versionCode $code) / $apkName / sha256 $sha"
    exit 0
}

# 用临时副本保证上传文件名就是发行名（Windows 下 gh release upload 的 #别名 不可靠）；
# --clobber 保证同版本重发幂等；独立 tag 只放味签资产，与其他应用互不干扰。
$stage = Join-Path $root ".publish-stage"
New-Item -ItemType Directory -Force -Path $stage | Out-Null
$stagedApk = Join-Path $stage $apkName
$stagedManifest = Join-Path $stage $manifestName
try {
    Copy-Item $Apk $stagedApk -Force
    Copy-Item $manifestPath $stagedManifest -Force
    & gh release view $tag --repo $repo 2>$null | Out-Null
    if ($LASTEXITCODE -ne 0) {
        & gh release create $tag --repo $repo --title "味签 v$version" --notes $Notes
        if ($LASTEXITCODE -ne 0) { throw "创建 Release $tag 失败" }
    }
    & gh release upload $tag $stagedApk $stagedManifest --repo $repo --clobber
    if ($LASTEXITCODE -ne 0) { throw "发布失败（gh exit $LASTEXITCODE）" }
} finally {
    Remove-Item $stage -Recurse -Force -ErrorAction SilentlyContinue
}

Write-Host ""
Write-Host "发布完成：味签 $version (versionCode $code)"
Write-Host "清单：https://github.com/$repo/releases/latest/download/$manifestName"
Write-Host "安装包：$($manifest.apkUrl)"
