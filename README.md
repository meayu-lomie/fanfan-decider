# 吃啥呢 🍚

> 「这顿吃啥」决策小工具 —— 打开、选餐次、3 秒出结果。

纯本地安卓 App：Kotlin + Jetpack Compose + Room，**除饭点推送通知外不申请其他权限（含 INTERNET 仍不申请），全程离线，数据只存这台手机**。

## 文档

| 文档 | 内容 |
|------|------|
| [docs/01-PRD-产品需求.md](docs/01-PRD-产品需求.md) | 定位、场景、v1 功能范围与验收标准、评价三态语义、里程碑、权限清单 |
| [docs/02-技术设计.md](docs/02-技术设计.md) | 版本基线、数据表与迁移策略、推荐引擎伪代码、工程结构、备份契约、构建交付 |
| [docs/03-页面与文案.md](docs/03-页面与文案.md) | 页面流转与状态机、空状态、推荐理由文案库、配色与动效、开发顺序 |
| [docs/04-常量与文案ID.md](docs/04-常量与文案ID.md) | 枚举位值、引擎常量、筛选映射、忌口规则、文案 ID、种子数据契约、色值对比度 |
| [docs/foods_seed.json](docs/foods_seed.json) | 内置菜单（50 条，含 seedKey 与受控标签，内容待按对象口味定稿） |

> 阈值、文案、色值以 **04** 为准，其余文档引用它，避免同一个数字写三遍。
> 种子数据以 `docs/foods_seed.json` 为唯一事实源，构建时由 Gradle 任务同步进 `assets/`。

## 当前状态

- [x] 设计文档 v1.1 定稿（2026-11-02）
- [x] M1 工程骨架（2026-11-02）：AGP 9.5 + Gradle 9.8.2 构建通过，Room + KSP 打通，4 tab 导航，种子后台导入，7 条单测通过
- [x] M2 推荐核心闭环（2026-11-02）
- [x] M3 v1 功能完整（2026-11-02）
- [x] M4 出包就绪（图标/启动页、竖屏验证、冷启动 1.0–1.5 s、APK 大小以本地构建输出为准、权限断言通过）
- [ ] 2026-11-03 改动待本地验证：食物封面、移除每日彩蛋、第一人称文案、0.2.0 打磨、0.3.0（主题/记忆/统计/分享卡）、0.4.0（桌面小组件）、0.5.0（饭点提醒应用内横幅）、0.6.0（饭点推送通知）、0.7.0（外卖 deeplink）、0.7.1（外卖链路修正：美团、京东、淘宝闪购）、0.8.0（备份自动化与含封面 zip，数据库仍 v2）、0.9.0（审查修复：构建脚本、不限餐次、延迟回调、导入事务、备份校验与文档同步，数据库仍 v2）、0.9.1（编译修复：块注释嵌套、封面采样变量顺序、委托属性智能转换、分享卡配色提升，数据库仍 v2）、0.9.2（主题改食物名与舒适配色、删分享卡、设置页减说明、历史删除按钮防挤压、应用名改吃啥呢，数据库仍 v2）、0.9.3（UI/UX 两批：整行可点、搜索清除、收藏封印文字、评价反馈、空菜单去添加、编辑页顶部保存、滑杆数值徽标、横幅合并、统计 7/30 天、小组件跟深浅，数据库仍 v2）、0.9.4（外卖拆成美团/京东/淘宝闪购三个独立入口，不再自动串联兜底，数据库仍 v2）、0.9.5（分类标签筛选大修：能吃辣改硬过滤、便宜点给理由、标签逗号拆分与建议补全、首页分组标题、食物库空文案与默认分类，数据库仍 v2）、0.9.6（推荐算法主流式优化：好评指数衰减、一般降权、分类多样性重排、忌口补分类，数据库仍 v2）、0.9.7（小厨房第一批单机版：新表 kitchen_dishes、数据库升 v3、备份含小厨房、独立入口、主厨难度耗时食材步骤、今晚自己做、食物库一键加入）、0.9.8（小厨房第二批：主厨轮换、统计卡、两人分开忌口，仍单机不联机）、0.9.9（全项目批：通知小图标矢量、历史统计最常吃分类、食物库分类菜数）、0.9.10（0.9.9 构建修复：combine 六流退化、SettingsScreen 缺 RoundedCornerShape import、通知图标 tint 属性、推荐引擎单测三处过期断言）、0.9.11（用户实测反馈：首页整页滚动修底部遮挡、外卖按钮与提示文案淘宝闪购改淘宝、食物库分类改下拉）、0.9.12（去掉内置食物库：新装空菜单、启动清理没动过的预置菜、删除 SeedLoader 与恢复菜单入口）
- [ ] 装机验证并收反馈

## 图标与启动页

应用图标由 `docs/art/icon-source.png`（AI 生成）切成各密度与自适应图标，背景抠成透明；
启动页用 Android 12+ 的 `windowSplashScreen*`，暖色底 + 饭碗。改图标只需替换源图后重跑切图脚本思路。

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
权限断言不通过会直接失败退出（允许的只有自动生成的 DYNAMIC 和饭点推送 POST_NOTIFICATIONS）；apkanalyzer 缺失时断言标注为未执行，不假装通过。双击 `scripts/build.bat` 也能跑。

## 构建

```powershell
.\gradlew.bat assembleDebug        # PowerShell / CMD
./gradlew assembleDebug            # Git Bash

.\gradlew.bat testDebugUnitTest    # JVM 单测（种子契约等）

# 产物 app\build\outputs\apk\debug\app-debug.apk，传手机点开即装
# 出包后验权限：只允许出现本应用自生成的 DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION 和饭点推送 POST_NOTIFICATIONS
apkanalyzer manifest permissions app\build\outputs\apk\debug\app-debug.apk
```

> 本机 Gradle 走代理 `127.0.0.1:7890`：Java 不读 `HTTPS_PROXY`，需要 `GRADLE_OPTS="-Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=7890"`，
> 或写进 `~/.gradle/gradle.properties` 的 `systemProp.*`。仓库里不放代理配置。

## 踩坑备忘

- AGP 9.5 内置 Kotlin **2.2.10**：不要再 apply `org.jetbrains.kotlin.android`；但 `org.jetbrains.kotlin.plugin.compose` 必须显式挂 2.2.10。
- `kotlinx-serialization-json` 只能用到 **1.9.0**：1.10+ 要求 stdlib 2.3+、1.12 要求 2.4.10，内置编译器读不了会整条链路崩。
- SDK 平台包是 `platforms/android-37.0`（带次版本号），`sdkmanager` 已弃用，用 `android sdk install`。
