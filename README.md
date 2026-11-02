# 饭饭决定器 🍚

> 给对象的"这顿吃啥"决策小工具 —— 打开、选餐次、3 秒出结果。

纯本地安卓 App：Kotlin + Jetpack Compose + Room，**不申请任何权限（含 INTERNET），全程离线，数据只存这台手机**。

## 文档

| 文档 | 内容 |
|------|------|
| [docs/01-PRD-产品需求.md](docs/01-PRD-产品需求.md) | 定位、场景、v1 功能范围与验收标准、评价三态语义、里程碑、权限清单 |
| [docs/02-技术设计.md](docs/02-技术设计.md) | 版本基线、数据表与迁移策略、推荐引擎伪代码、工程结构、备份契约、构建交付 |
| [docs/03-页面与文案.md](docs/03-页面与文案.md) | 页面流转与状态机、空状态、推荐理由/彩蛋文案库、配色与动效、开发顺序 |
| [docs/04-常量与文案ID.md](docs/04-常量与文案ID.md) | 枚举位值、引擎常量、筛选映射、忌口规则、文案 ID、种子数据契约、色值对比度 |
| [docs/foods_seed.json](docs/foods_seed.json) | 内置菜单（50 条，含 seedKey 与受控标签，内容待按对象口味定稿） |

> 阈值、文案、色值以 **04** 为准，其余文档引用它，避免同一个数字写三遍。

## 当前状态

- [x] 设计文档 v1.1 定稿（2026-11-02）
- [ ] M1 工程骨架（需先装 Android SDK command-line tools）
- [ ] M2 推荐核心闭环
- [ ] M3 v1 功能完整
- [ ] M4 APK 交付

## 构建（M1 之后适用）

```powershell
# 前置：Android SDK command-line tools
#   sdkmanager "platform-tools" "platforms;android-37"
#   （Build Tools 用 AGP 9.5 默认的 36.0.0，不用另装）
# 项目根写 local.properties：sdk.dir=D:\Android\Sdk
# 或设环境变量 ANDROID_HOME 指向 SDK

.\gradlew.bat assembleDebug          # PowerShell / CMD
./gradlew assembleDebug              # Git Bash / macOS

# 产物 app\build\outputs\apk\debug\app-debug.apk，传手机点开即装
# 出包后验权限（应当没有任何输出）：
apkanalyzer manifest permissions app\build\outputs\apk\debug\app-debug.apk
```

## 环境

- JDK 21（AGP 9.5 最低要求 17）
- Gradle 用项目自带 wrapper（9.8.2），本机不装
- Android SDK：`platforms;android-37` + `platform-tools`
