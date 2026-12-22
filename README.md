# 味签

> 抽一张，定这一味 —— 打开、选餐次、3 秒出结果。

纯本地安卓 App：Kotlin + Jetpack Compose + Room，**默认全程离线、数据只存这台手机**；仅饭点推送与 0.9.13 可选的照片同步会申请权限（INTERNET 只为用户主动开启的照片上传存在）。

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
- [x] 0.9.13 → 1.0.0（2026-11-06）：数据库升 v4（修 0.9.12 升级崩溃）、R2 待重传队列按对象增删、默认主题浅粉（修「看着发紫」的映射根因）与整套可读性打磨（色彩角色补全、卡片/导航/光晕、输入框圆角）、图标换粉色饭碗版；121 条 JVM 单测全绿。

## 图标与启动页

应用图标由 `docs/art/icon-source.png`（AI 生成，2026-12-22 定版 B1「香气漩涡」：樱粉底 + 三支液态玻璃签条，中间一支被抽起，签面是香气漩涡纹 + 印点，扣「抽一张，定这一味」）切成各密度与自适应图标；
自适应 foreground 是源图缩到中央 2/3 贴在模糊延展的同色渐变底上，圆角/圆形/方形裁切都不切签。启动页用 Android 12+ 的 `windowSplashScreen*`，樱粉底 #F4D1D4（`values-v31/themes.xml`），图标为圆形签条徽章。
旧版源图留作 legacy：粉色饭碗 `docs/art/icon-source-bowl-legacy.png`、深梅子玻璃卡 `docs/art/icon-source-darkcard-legacy.png`。改图标只需替换源图后重跑切图脚本思路。

**候选版增益（2026-12-22 Meayu 圈选，已正式装入）**：在 B1 源图切出的各档资源上统一做 +8% 居中放大、对比度 ×1.22、饱和度 ×1.28（5 档 ic_launcher / ic_launcher_round / ic_launcher_foreground 与 `drawable/ic_splash_logo.png` 同一套处理），让小尺寸下三支签条和漩涡纹更清晰；`docs/art/icon-source.png` 仍是 B1 原图，`ic_launcher_background` 维持 #F4D1D4。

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

产物固定落在 `dist/fanfan-decider-<版本>-debug.apk`，脚本会打印大小、完整 SHA256、单测条数；
权限断言不通过会直接失败退出（允许的只有 DYNAMIC、饭点推送 POST_NOTIFICATIONS 与拍照同步 INTERNET）；apkanalyzer 缺失时断言标注为未执行，不假装通过。双击 `scripts/build.bat` 也能跑。

## 构建

```powershell
.\gradlew.bat assembleDebug        # PowerShell / CMD
./gradlew assembleDebug            # Git Bash

.\gradlew.bat testDebugUnitTest    # JVM 单测（种子契约等）

# 产物 app\build\outputs\apk\debug\app-debug.apk，传手机点开即装
# 出包后验权限：只允许出现 DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION、饭点推送 POST_NOTIFICATIONS 与拍照同步 INTERNET
apkanalyzer manifest permissions app\build\outputs\apk\debug\app-debug.apk
```

> 本机 Gradle 走代理 `127.0.0.1:7890`：Java 不读 `HTTPS_PROXY`，需要 `GRADLE_OPTS="-Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=7890"`，
> 或写进 `~/.gradle/gradle.properties` 的 `systemProp.*`。仓库里不放代理配置。

## 踩坑备忘

- AGP 9.5 内置 Kotlin **2.2.10**：不要再 apply `org.jetbrains.kotlin.android`；但 `org.jetbrains.kotlin.plugin.compose` 必须显式挂 2.2.10。
- `kotlinx-serialization-json` 只能用到 **1.9.0**：1.10+ 要求 stdlib 2.3+、1.12 要求 2.4.10，内置编译器读不了会整条链路崩。
- SDK 平台包是 `platforms/android-37.0`（带次版本号），`sdkmanager` 已弃用，用 `android sdk install`。
