# 味签

> 抽一张，定这一味 —— 打开、选餐次、3 秒出结果。

纯本地安卓 App：Kotlin + Jetpack Compose + Room，**默认全程离线、数据只存这台手机**；仅饭点推送与手动检查更新会申请权限（INTERNET 只在用户主动点「检查更新」时联网，不后台轮询）。

## 文档

| 文档 | 内容 |
|------|------|
| [docs/01-PRD-产品需求.md](docs/01-PRD-产品需求.md) | 定位、场景、v1 功能范围与验收标准、评价三态语义、里程碑、权限清单 |
| [docs/02-技术设计.md](docs/02-技术设计.md) | 版本基线、数据表与迁移策略、推荐引擎伪代码、工程结构、备份契约、构建交付 |
| [docs/03-页面与文案.md](docs/03-页面与文案.md) | 页面流转与状态机、空状态、推荐理由文案库、配色与动效、开发顺序 |
| [docs/04-常量与文案ID.md](docs/04-常量与文案ID.md) | 枚举位值、引擎常量、筛选映射、忌口规则、文案 ID、色值对比度 |

> 阈值、文案、色值以 **04** 为准，其余文档引用它，避免同一个数字写三遍。

## 当前状态

- [x] 设计文档 v1.1 定稿（2026-11-02）
- [x] M1 工程骨架（2026-11-02）：AGP 9.5 + Gradle 9.8.2 构建通过，Room + KSP 打通，4 tab 导航，种子后台导入，7 条单测通过
- [x] M2 推荐核心闭环（2026-11-02）
- [x] M3 v1 功能完整（2026-11-02）
- [x] M4 出包就绪（图标/启动页、竖屏验证、冷启动 1.0–1.5 s、APK 大小以本地构建输出为准、权限断言通过）
- [x] 0.2.0～0.9.12 已提交：食物封面、移除每日彩蛋、第一人称文案、主题 5 色×明暗、餐次记忆、历史统计、桌面小组件、饭点提醒与推送、外卖 deeplink 三入口、备份自动化与含封面 zip、数据库 v3（新增 kitchen_dishes 小厨房）、0.9.12 去掉内置食物库。已跑 `assembleDebug` + `testDebugUnitTest` 通过，85 条 JVM 单测全绿。
- [x] 0.9.12 优化（2026-11-04，未提交）：移除 WorkManager 依赖（自动备份改 FanApp 启动时按约 7 天间隔检查触发），权限实测回到只有 DYNAMIC + POST_NOTIFICATIONS；Room schema 1/2/3 全部真实导出；删除种子死代码；修导入回滚漏 kitchen_dishes；UI 文案全部收敛到 Copy.kt；文档同步到 0.9.12。迁移测试与真机落地页验证仍待做。
- [x] 0.9.13 → 1.0.0（2026-11-06）：数据库升 v4（修 0.9.12 升级崩溃）、默认主题浅粉（修「看着发紫」的映射根因）与整套可读性打磨（色彩角色补全、卡片/导航/光晕、输入框圆角）、图标换粉色饭碗版；121 条 JVM 单测全绿。

## 图标与启动页

1.3.0「奶油手账」起应用图标换为签筒贴纸版：源图 `docs/art/icon-source.png`（与 `docs/art/icon-source-cream.png` 同源，奶油外底 + 奶白纸圆角块 + 签筒手绘贴纸 + 粉香气与小红心）。
`scripts/make_icons.py` 从源图抠出带白边的签筒贴纸主体（外圈纸底泛洪剔除 + 中心种子连通块保留，杂线不混入），切出五档密度的 `ic_launcher.png` / `ic_launcher_round.png` 与自适应 `ic_launcher_foreground.png`（前景长边约为画布 66%，居中，圆/圆角方/方遮罩均不裁切签筒，预览校验见脚本生成的 `build/icon-check/crop-check.png`）。

- 自适应图标背景 `ic_launcher_background` = 源图外圈实测色 `#F6E2C4`（`values/colors.xml` 与 `values-night/colors.xml` 均为此值，图标底不随夜间模式变深）。
- 启动页：Android 12+ 走 `windowSplashScreenBackground = @color/ic_launcher_background`（浅/夜配置下色值一致）+ `windowSplashScreenAnimatedIcon = @drawable/ic_splash_logo`（432px 奶白圆徽章 + 柔棕细环 + 居中贴纸主体）。冷启动窗口底 `window_background` 亮色为 `#FBF3E5`、夜间为 `#261A14`（与 Compose 奶油/可可夜纸底一致）。
- 桌面小组件颜色走 `colors.xml` 与 `values-night/colors.xml`：亮=奶油纸 `#FFF9F0` + 草莓粉主钮 `#BE4159`（白字），暗=可可纸 `#33241C` + 软粉主钮 `#F3A6B3`（深可可字）。
- 历史源图保留为 legacy：B1 香气漩涡版 `docs/art/icon-source-b1-legacy.png`（旧正式源图已备份改名），更早饭碗版 `icon-source-bowl-legacy.png`、深梅子玻璃卡版 `icon-source-darkcard-legacy.png`。换图标只需替换 `docs/art/icon-source.png` 后运行 `python scripts/make_icons.py`。

## 许可证

MIT，见 [LICENSE](LICENSE)。内置字体（霞鹜文楷屏幕版、Caveat）为 SIL OFL 1.1，许可文本见 `app/src/main/assets/licenses/`。

## 签名与自动更新

正式包使用自有签名密钥（存本机 `~/.android/weiqian-release.keystore`，配置在 gitignored 的 `local.properties`，不入库），开启 R8 压缩与资源裁剪；缺签名配置时 release 构建直接失败，不静默退回 debug key。首次从旧 debug 包升级需先卸载旧版（Android 不允许不同签名覆盖安装）。


设置页「关于」里的「检查更新」会读取本仓库 Release 的 `weiqian-latest.json`（标准库 HttpURLConnection，不引网络库、不后台轮询），发现新版本后下载 APK 校验 sha256，交给系统安装器（首次会请求「安装未知应用」授权）。发版流程：

```powershell
.\scripts\build.ps1
.\scripts\publish-apk.ps1 -Notes "本次更新说明"
```

## 环境

- JDK 21（AGP 9.5 最低要求 17，本机用 21）
- Android SDK：`C:\Env\android-sdk`（`platform-tools` + `platforms/android-37.0` + `build-tools/36.0.0`）
- Gradle 用项目自带 wrapper（9.8.2）为准，本机另有 Gradle 9.8.2 仅作应急
- 项目根 `local.properties` 写 `sdk.dir`（不进 git）

## 一键打包

```powershell
.\scripts\build.ps1                  # 检查环境 → 单测 → 打包 → 权限断言 → 归档到 dist/
.\scripts\build.ps1 -SkipTests        # 只打包，不跑单测
.\scripts\build.ps1 -Install         # 打完直接装到已连接设备
.\scripts\build.ps1 -NoProxy         # 不走代理
```

产物固定落在 `dist/weiqian-<版本>-debug.apk`，脚本会打印大小、完整 SHA256、单测条数；
权限断言不通过会直接失败退出（允许的只有 DYNAMIC、饭点推送 POST_NOTIFICATIONS、检查更新 INTERNET 与 REQUEST_INSTALL_PACKAGES）；apkanalyzer 缺失时断言标注为未执行，不假装通过。双击 `scripts/build.bat` 也能跑。

## 构建

```powershell
.\gradlew.bat assembleDebug        # PowerShell / CMD
./gradlew assembleDebug            # Git Bash

.\gradlew.bat testDebugUnitTest    # JVM 单测（种子契约等）

# 产物 app\build\outputs\apk\debug\app-debug.apk，传手机点开即装
# 出包后验权限：只允许 DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION、POST_NOTIFICATIONS、INTERNET（检查更新）与 REQUEST_INSTALL_PACKAGES
apkanalyzer manifest permissions app\build\outputs\apk\debug\app-debug.apk
```

> 本机 Gradle 走代理 `127.0.0.1:7890`：Java 不读 `HTTPS_PROXY`，需要 `GRADLE_OPTS="-Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=7890"`，
> 或写进 `~/.gradle/gradle.properties` 的 `systemProp.*`。仓库里不放代理配置。

## 踩坑备忘

- AGP 9.5 内置 Kotlin **2.2.10**：不要再 apply `org.jetbrains.kotlin.android`；但 `org.jetbrains.kotlin.plugin.compose` 必须显式挂 2.2.10。
- `kotlinx-serialization-json` 只能用到 **1.9.0**：1.10+ 要求 stdlib 2.3+、1.12 要求 2.4.10，内置编译器读不了会整条链路崩。
- SDK 平台包是 `platforms/android-37.0`（带次版本号），`sdkmanager` 已弃用，用 `android sdk install`。
