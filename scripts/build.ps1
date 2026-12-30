#Requires -Version 7.0
<#
.SYNOPSIS
    味签 · 一键打包脚本

.DESCRIPTION
    检查环境 → 跑单测 → 打 release APK → 权限断言 → 验签 → 复制到 dist/ 并输出摘要。
    可选 -Install 直接装到已连接的设备。

.PARAMETER SkipTests
    跳过单元测试（只打包，快一点）

.PARAMETER Install
    打包完成后安装到设备（需要 adb 能看到设备）

.PARAMETER Serial
    指定设备序列号（多设备时用），配合 -Install

.PARAMETER NoProxy
    不注入 Gradle 代理（默认会探测 127.0.0.1:7890）

.PARAMETER ProxyHost
.PARAMETER ProxyPort
    自定义代理地址，默认 127.0.0.1:7890

.EXAMPLE
    .\scripts\build.ps1

.EXAMPLE
    .\scripts\build.ps1 -SkipTests -Install
#>
[CmdletBinding()]
param(
    [switch]$SkipTests,
    [switch]$Install,
    [string]$Serial = "",
    [switch]$NoProxy,
    [string]$ProxyHost = "127.0.0.1",
    [int]$ProxyPort = 7890
)

# 控制台统一 UTF-8，避免中文在 GBK 终端/管道里变乱码
try {
    [Console]::OutputEncoding = [System.Text.Encoding]::UTF8
    $OutputEncoding = [System.Text.Encoding]::UTF8
} catch {
    # 某些宿主（如 IDE 内置终端）不允许改编码，忽略即可
}

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$apkPath = "app\build\outputs\apk\release\app-release.apk"
$sizeLimitMb = 15

function Write-Step([string]$Message) { Write-Host "`n==> $Message" -ForegroundColor Cyan }
function Write-Ok([string]$Message) { Write-Host "    $Message" -ForegroundColor Green }
function Write-Note([string]$Message) { Write-Host "    $Message" -ForegroundColor DarkGray }
function Write-Warn([string]$Message) { Write-Host "    ! $Message" -ForegroundColor Yellow }
function Fail([string]$Message) { Write-Host "`n!! $Message" -ForegroundColor Red; exit 1 }

function Test-TcpPort([string]$HostName, [int]$Port, [int]$TimeoutMs = 500) {
    $client = [System.Net.Sockets.TcpClient]::new()
    try {
        $task = $client.ConnectAsync($HostName, $Port)
        if ($task.Wait($TimeoutMs)) { return $client.Connected }
        return $false
    } catch {
        return $false
    } finally {
        $client.Dispose()
    }
}

Push-Location $projectRoot
try {
    # ---------------------------------------------------------------- 环境
    Write-Step "检查环境"

    if (-not $env:JAVA_HOME) { Fail "JAVA_HOME 未设置（需要 JDK 17 或更高）" }
    $javaExe = Join-Path $env:JAVA_HOME "bin\java.exe"
    if (-not (Test-Path $javaExe)) { Fail "JAVA_HOME 指向的目录里没有 java.exe：$env:JAVA_HOME" }
    $javaVersion = (& $javaExe -version 2>&1 | Select-Object -First 1) -replace '.*version "([^"]+)".*', '$1'
    Write-Ok "JDK $javaVersion（$env:JAVA_HOME）"

    $sdkDir = $null
    if (Test-Path "local.properties") {
        $match = Select-String -Path "local.properties" -Pattern '^sdk\.dir=(.*)$' | Select-Object -First 1
        if ($match) {
            $sdkDir = $match.Matches[0].Groups[1].Value.Trim()
            $sdkDir = $sdkDir -replace '\\\\', '\' -replace '\\:', ':'
        }
    }
    if (-not $sdkDir) { $sdkDir = $env:ANDROID_HOME }
    if (-not $sdkDir) { $sdkDir = $env:ANDROID_SDK_ROOT }
    if (-not $sdkDir) { Fail "找不到 Android SDK：local.properties 没有 sdk.dir，环境变量 ANDROID_HOME 也没设" }
    if (-not (Test-Path $sdkDir)) { Fail "SDK 目录不存在：$sdkDir" }
    Write-Ok "SDK $sdkDir"

    $apkanalyzer = Join-Path $sdkDir "cmdline-tools\latest\bin\apkanalyzer.bat"
    $adb = Join-Path $sdkDir "platform-tools\adb.exe"
    if (-not (Test-Path $apkanalyzer)) { Write-Warn "找不到 apkanalyzer，权限断言会跳过：$apkanalyzer" }
    $apksigner = Join-Path $sdkDir "build-tools\36.0.0\apksigner.bat"
    if (-not (Test-Path $apksigner)) { $apksigner = Join-Path $sdkDir "build-tools\36.0.0\apksigner" }
    if (-not (Test-Path $apksigner)) { Write-Warn "找不到 apksigner，正式签名校验会跳过：$apksigner" }

    # ---------------------------------------------------------------- 代理
    if (-not $NoProxy) {
        if (Test-TcpPort -HostName $ProxyHost -Port $ProxyPort) {
            $env:GRADLE_OPTS = "-Dhttps.proxyHost=$ProxyHost -Dhttps.proxyPort=$ProxyPort -Dhttp.proxyHost=$ProxyHost -Dhttp.proxyPort=$ProxyPort"
            Write-Ok "代理 $ProxyHost`:$ProxyPort 可用，已注入 GRADLE_OPTS"
        } else {
            Write-Note "代理 $ProxyHost`:$ProxyPort 不可用，按直连构建"
        }
    }

    # ---------------------------------------------------------------- 单测
    $testTotal = 0
    if (-not $SkipTests) {
        Write-Step "跑单元测试"
        & .\gradlew.bat testDebugUnitTest --console=plain
        if ($LASTEXITCODE -ne 0) { Fail "单元测试没通过，先修再打包（要跳过加 -SkipTests）" }

        $results = Get-ChildItem "app\build\test-results\testDebugUnitTest\*.xml" -ErrorAction SilentlyContinue
        foreach ($file in $results) {
            [xml]$xml = Get-Content $file.FullName
            $testTotal += [int]$xml.testsuite.tests
        }
        Write-Ok "单测通过（$testTotal 条）"
    } else {
        Write-Note "跳过单元测试（-SkipTests）"
    }

    # ---------------------------------------------------------------- 打包
    Write-Step "打包 release APK"
    & .\gradlew.bat assembleRelease --console=plain
    if ($LASTEXITCODE -ne 0) { Fail "构建失败" }
    if (-not (Test-Path $apkPath)) { Fail "构建说成功了，但没找到产物：$apkPath" }

    # ---------------------------------------------------------------- 权限
    Write-Step "权限断言"
    $permissions = @()
    if (Test-Path $apkanalyzer) {
        $permissions = & $apkanalyzer manifest permissions $apkPath 2>$null |
            Where-Object { $_.Trim() -ne "" } |
            ForEach-Object { $_.Trim() }
    }

    # 允许的权限只有：androidx.core 自动生成的 DYNAMIC、饭点推送 POST_NOTIFICATIONS、
    # 手动检查更新的 INTERNET、检查更新装包用的 REQUEST_INSTALL_PACKAGES。
    # 以前这里只放行 DYNAMIC，POST_NOTIFICATIONS 与 INTERNET 都会在断言步被误杀，
    # 表现是「打包脚本报错、dist/ 里找不到新 APK」。
    $allowed = @()
    $unexpected = @()
    foreach ($perm in $permissions) {
        if ($perm -like "*.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION") { $allowed += $perm }
        elseif ($perm -eq "android.permission.POST_NOTIFICATIONS") { $allowed += $perm }
        elseif ($perm -eq "android.permission.INTERNET") { $allowed += $perm }
        elseif ($perm -eq "android.permission.REQUEST_INSTALL_PACKAGES") { $allowed += $perm }
        else { $unexpected += $perm }
    }
    if ($unexpected.Count -gt 0) {
        Fail ("出现了不该有的权限：" + ($unexpected -join ", ") + "`n    允许的只有自动生成的 DYNAMIC、饭点推送 POST_NOTIFICATIONS、手动检查更新的 INTERNET、检查更新的 REQUEST_INSTALL_PACKAGES")
    }
    # 补 expected 存在性检查：误删声明时也要 Fail，不能静默绿。
    if (Test-Path $apkanalyzer) {
        $expectedPresent = @("android.permission.POST_NOTIFICATIONS", "android.permission.INTERNET", "android.permission.REQUEST_INSTALL_PACKAGES")
        foreach ($exp in $expectedPresent) {
            if ($exp -notin $permissions) {
                Fail ("期待存在的权限缺失：" + $exp + "`n    四类允许权限（DYNAMIC / POST_NOTIFICATIONS / INTERNET / REQUEST_INSTALL_PACKAGES）应都在，不能误删。")
            }
        }
    }
    if (-not (Test-Path $apkanalyzer)) {
        # apkanalyzer 缺失时不能假装断言通过：明确标注未执行，让看摘要的人知道产物未经权限检查。
        Write-Warn "权限断言未执行：找不到 apkanalyzer，产物未经权限检查"
    } elseif ($allowed.Count -gt 0) {
        Write-Ok "权限断言通过：只有 DYNAMIC / POST_NOTIFICATIONS / INTERNET（检查更新）/ REQUEST_INSTALL_PACKAGES（共 $($allowed.Count) 条）"
    } else {
        Write-Ok "没有任何权限"
    }

    # ---------------------------------------------------------------- 验签
    if (Test-Path $apksigner) {
        Write-Step "正式签名校验"
        & $apksigner verify --verbose --print-certs $apkPath 2>&1 | Out-String | Write-Host
        if ($LASTEXITCODE -ne 0) { Fail "APK 签名校验失败，拒绝归档" }
        Write-Ok "APK 使用正式签名且校验通过"
    }

    # ---------------------------------------------------------------- 归档
    Write-Step "归档到 dist/"
    # 版本优先读 apkanalyzer 的产物信息；没有 apkanalyzer 时从 build.gradle.kts 里读，
    # 不再回落成 0.0.0/0 假装成功归档一个名字都不对的产物。
    $versionName = ""
    $versionCode = ""
    if (Test-Path $apkanalyzer) {
        $versionName = (& $apkanalyzer manifest version-name $apkPath 2>$null).Trim()
        $versionCode = (& $apkanalyzer manifest version-code $apkPath 2>$null).Trim()
    }
    if (-not $versionName -or -not $versionCode) {
        $gradleText = Get-Content "app\build.gradle.kts" -Raw
        if ($gradleText -match 'versionName\s*=\s*"([^"]+)"') { $versionName = $Matches[1] }
        if ($gradleText -match 'versionCode\s*=\s*(\d+)') { $versionCode = $Matches[1] }
    }
    if (-not $versionName) { $versionName = "unknown" }
    if (-not $versionCode) { $versionCode = "unknown" }

    $sizeMb = [math]::Round((Get-Item $apkPath).Length / 1MB, 1)
    $hash = (Get-FileHash $apkPath -Algorithm SHA256).Hash.ToLower()

    New-Item -ItemType Directory -Force -Path "dist" | Out-Null
    # 清掉同名前缀的旧包：归档后 dist/ 只保留本次的产物，避免传错版本。
    Get-ChildItem "dist" -Filter "weiqian-*.apk" -ErrorAction SilentlyContinue | Remove-Item -Force
    $outputApk = Join-Path "dist" "weiqian-$versionName.apk"
    Copy-Item $apkPath $outputApk -Force
    Write-Ok $outputApk

    # ---------------------------------------------------------------- 摘要
    Write-Step "完成"
    Write-Host ("    版本    {0} ({1})" -f $versionName, $versionCode)
    Write-Host ("    大小    {0} MB" -f $sizeMb)
    Write-Host ("    SHA256  {0}" -f $hash)
    if ($testTotal -gt 0) { Write-Host ("    单测    {0} 条通过" -f $testTotal) }
    if ($sizeMb -gt $sizeLimitMb) {
        Write-Warn "超过 $sizeLimitMb MB 目标，考虑裁剪图标或资源"
    }

    # ---------------------------------------------------------------- 安装
    if ($Install) {
        Write-Step "安装到设备"
        if (-not (Test-Path $adb)) { Fail "找不到 adb：$adb" }
        $devices = & $adb devices | Select-String "\sdevice$"
        if (-not $devices) { Fail "没有已连接的设备（开模拟器或插手机并开 USB 调试）" }

        $adbArgs = @()
        if ($Serial) { $adbArgs += @("-s", $Serial) }
        $adbArgs += @("install", "-r", (Resolve-Path $outputApk).Path)
        & $adb $adbArgs
        if ($LASTEXITCODE -ne 0) { Fail "安装失败" }
        Write-Ok "已安装，可以点开用了"
    } else {
        Write-Note "想直接装到手机：.\scripts\build.ps1 -Install"
    }
} finally {
    Pop-Location
}
