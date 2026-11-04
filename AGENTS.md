# AGENTS.md · 吃啥呢

给在本仓库工作的 AI / 人类协作者的硬性说明。**与本文冲突的直觉一律以本文为准**；
本文没写的，先看 `docs/`，再问人。

## 1. 这是什么

自用的「这顿吃啥」安卓 App。打开 → 选餐次 → 3 秒出结果。
**纯本地**：无后端、无登录、**除饭点推送通知外不申请其他权限**（含 INTERNET 仍不申请，0.6 起），数据只存在手机上。
界面以第一人称说话；**每日彩蛋已于 2026-11-03 移除，不要加回**。

## 2. 硬约束（违反即返工）

| # | 约束 | 原因 |
|---|------|------|
| 1 | 不声明 `android.permission.INTERNET`，不加任何网络依赖（OkHttp/Retrofit/Coil 远程加载等） | 隐私卖点是"全程离线"，且从根上防止误加网络调用 |
| 2 | 不用 `Vibrator`，触感一律 `LocalHapticFeedback` | 避免 `VIBRATE` 权限，保持“除饭点推送通知外不申请其他权限”的口径（0.6 起） |
| 3 | 不用 `fallbackToDestructiveMigration()` | 用户数据只有这一份，升级清库等于丢历史 |
| 4 | 阈值/文案/色值的**唯一事实源是 `docs/04-常量与文案ID.md`** | 同一个数字写两处必漂 |
| 5 | 种子数据的**唯一事实源是 `docs/foods_seed.json`**，`app/src/main/assets/` 下的是构建产物 | 有 Gradle 任务自动同步，别手改 assets 里那份 |
| 6 | 改 `seedKey` 等于新增条目 | 用户删过的条目会被"恢复推荐菜单"复活 |
| 7 | 不升级 `kotlinx-serialization-json` 到 1.10+ | 见 §5 已知坑 |
| 8 | 封面图片只存应用内部 `covers/`，不联网、不加图片库依赖；旧 JSON v1 只存路径、不存图片本身 | 换设备导入后原图不在时 UI 显示占位，不崩；0.8 起导出是 zip v2，封面由 covers.json 映射进包，导入时以新随机文件名拷回 |

## 3. 环境与命令（本机 Windows + PowerShell 7）

```powershell
# SDK：C:\Env\android-sdk（platform-tools / platforms\android-37.0 / build-tools\36.0.0）
# local.properties 里写 sdk.dir，不进 git
# Gradle 用项目 wrapper，本机另有 C:\Env\gradle-9.8.2 可应急

# 日常出包走脚本：单测 + 打包 + 权限断言 + 归档一条龙
.\scripts\build.ps1 [-SkipTests] [-Install] [-NoProxy]

# 单独跑某一步
$env:GRADLE_OPTS="-Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=7890"
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat installDebug        # 需要设备/模拟器

# 权限断言（允许出现的是自动生成的 DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION 和饭点推送 POST_NOTIFICATIONS）
apkanalyzer manifest permissions app\build\outputs\apk\debug\app-debug.apk
```

- **Java 不读 `HTTPS_PROXY`**：Gradle 走代理必须用 `GRADLE_OPTS` 的 `-Dhttps.proxyHost/Port`，
  或写进 `~/.gradle/gradle.properties` 的 `systemProp.*`。**不要**把代理写进仓库的 `gradle.properties`。
- 模拟器/真机操作：`adb` 在 `C:\Env\android-sdk\platform-tools\`。
- Git Bash 下 `adb pull /sdcard/x` 会被路径转换搞坏，先 `export MSYS_NO_PATHCONV=1`。

## 4. 代码约定

- 包结构：`data/{room,prefs,seed,repo}`、`domain/`、`ui/{theme,home,foods,history,settings,common}`。
- 单 Activity + Compose Navigation，4 个顶级 tab；结果页是首页状态机，不做独立路由。
- 常量集中在 `domain/Constants.kt`（`MealBits` / `EngineConstants` / `RatingValue` / `PriceLevel` / `SpicyLevel` / `FoodKind`），
  数值必须与 `docs/04` 一致。
- 文案集中在 `Copy.kt` 的具名常量里，不把中文句子散落在 UI 里（E/R/T 编号是文档概念编号，不是代码 ID）。
- 推荐引擎是**纯函数**：输入纯数据、`Random` 外部注入，禁止在里面访问 DB / Context / 时钟单例。
- 时间：按天分组；"最近 N 天"用 epoch millis 差值。
- 错误处理：DAO 异常就近转 `Result`，UI 用 Snackbar；**禁止空 catch、禁止伪成功**。
- 日志：`Log.i/w/e` 只打关键分支（种子导入条数、推荐回退、导入导出结果、迁移），不打完整数据、不打昵称。
- 文件 UTF-8 无 BOM + LF（`.gitattributes` 已锁定）。

## 5. 已知坑（都踩过，别重踩）

1. **AGP 9.5 内置 Kotlin 2.2.10**：不要 apply `org.jetbrains.kotlin.android`；
   但 `org.jetbrains.kotlin.plugin.compose` **必须显式挂**且版本对齐 2.2.10，否则 `buildFeatures.compose` 直接失败。
2. **`kotlinx-serialization-json` 只能 1.9.0**：1.10+ 要求 stdlib 2.3/2.4，内置编译器读不了元数据，
   会报 `Module was compiled with an incompatible version of Kotlin`，连 KSP 生成的 Room 代码一起炸。
   **不要**用 `-Xskip-metadata-version-check` 掩盖。任何新依赖都要先看它要求的 stdlib 版本。
3. **SDK 包名**：API 37 是 `platforms/android-37.0`（带次版本号）；`sdkmanager` 已弃用，用 `android sdk install`。
4. **`apkanalyzer manifest permissions` 不会为空**：会有一条
   `com.meayu.fanfan.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`（androidx.core 自动生成，signature 级）。
   验收标准是"没有 INTERNET / VIBRATE / 存储权限"，不是"输出为空"。
5. **拉数据库**：Room 开了 WAL，只拉 `fanfan.db` 会看到空库；要连 `-wal` 一起拉，
   且**不要**带 `-shm`（陈旧 shm 会让 sqlite 忽略 WAL），或者干脆 `run-as` 里用 `sqlite3`。
6. 模拟器窗口默认横屏 1920×1080，但可以用
   `adb shell wm size 1080x2340 && adb shell wm density 440 && adb shell settings put system user_rotation 0`
   强制成手机竖屏比例来验证布局；验证完记得 `wm size reset`。
7. **无头模拟器截不到图**：`-no-window` + swiftshader 时 `screencap` 输出全黑。
   要截图必须带窗口启动；本机已有 AVD `fanfan`（`system-images;android-35;aosp_atd;x86_64`），
   启动命令：`C:\Env\android-sdk\emulator\emulator.exe -avd fanfan -no-audio -no-boot-anim -no-snapshot`。
   控件坐标用 `uiautomator dump` 拿，别凭截图猜。

## 6. 交付纪律

- 改完必须跑：`assembleDebug`（能编）+ `testDebugUnitTest`（引擎/契约有测试就必须绿）。
- 动了 UI：装到模拟器截图看一眼再提交，别只凭编译通过就宣布完成。
- 动了文档：检查交叉引用（`§` 指向的章节真的存在）。
- 提交信息用中文，格式 `feat/fix/docs/test/chore: 一句话`，正文列要点。**不加任何 AI 署名**。
- 不提交：`local.properties`、`build/`、`.gradle/`、`assets/foods_seed.json`、`*.apk`。
  **要提交**：`app/schemas/*.json`（Room 结构，写迁移的依据）。

## 7. 文档地图

| 文件 | 什么时候看 |
|------|-----------|
| `docs/01-PRD-产品需求.md` | 功能边界、验收标准、里程碑、权限清单 |
| `docs/02-技术设计.md` | 表结构、引擎伪代码、备份契约、构建命令、迁移策略 |
| `docs/03-页面与文案.md` | 页面状态机、空状态、文案调性、配色与动效 |
| `docs/04-常量与文案ID.md` | **改数值/文案/色值前必看**，含变更联动清单 |
| `docs/foods_seed.json` | 菜单内容（待按对象口味定稿） |

## 8. 当前进度

- [x] 文档 v1.1 定稿
- [x] M1 骨架（构建链路、Room、导航、种子导入、7 条单测、模拟器跑通）
- [x] M2 推荐闭环（引擎 23 条单测、首页状态机、评价三态、历史页，模拟器全流程验证）
- [x] M3 完整 v1（食物库 CRUD、编辑页、设置、菜单恢复/重置、备份导入导出，38 条单测 + 1 条设备端往返测试）
- [x] M4 出包就绪（图标 + 启动页、竖屏布局验证、冷启动 1.0–1.5 s、APK 14 MB、权限断言通过）
- [ ] 2026-11-03 改动待本地验证：食物封面、移除每日彩蛋、第一人称文案、0.2.0 打磨、0.3.0（主题 5 色×明暗、餐次记忆、历史统计、分享卡）、0.4.0（桌面小组件）、0.5.0（饭点提醒应用内横幅）、0.6.0（饭点推送通知）、0.7.0（外卖 deeplink）、0.7.1（外卖链路修正：美团、京东、淘宝闪购）、0.8.0（备份自动化与含封面 zip；数据库仍 v2，`schemas/2.json` 的 identityHash 以首次构建生成为准）、0.9.0（审查修复，数据库仍 v2）、0.9.1（编译修复：块注释嵌套、封面采样变量顺序、委托属性智能转换、分享卡配色提升，数据库仍 v2）、0.9.2（主题改食物名与舒适配色、删分享卡、设置页减说明、历史删除按钮防挤压、应用名改吃啥呢，数据库仍 v2）、0.9.3（UI/UX 两批：整行可点、搜索清除、收藏封印文字、评价反馈、空菜单去添加、编辑页顶部保存、滑杆数值徽标、横幅合并、统计 7/30 天、小组件跟深浅，数据库仍 v2）、0.9.4（外卖拆成美团/京东/淘宝闪购三个独立入口，不再自动串联兜底，数据库仍 v2）、0.9.5（分类标签筛选大修：能吃辣改硬过滤、便宜点给理由、标签逗号拆分与建议补全、首页分组标题、食物库空文案与默认分类，数据库仍 v2）、0.9.6（推荐算法主流式优化：好评指数衰减、一般降权、分类多样性重排、忌口补分类，数据库仍 v2）、0.9.7（小厨房第一批单机版：新表 kitchen_dishes、数据库升 v3、备份含小厨房、独立入口、主厨难度耗时食材步骤、今晚自己做、食物库一键加入）、0.9.8（小厨房第二批：主厨轮换、统计卡、两人分开忌口，仍单机不联机）、0.9.9（全项目批：通知小图标矢量、历史统计最常吃分类、食物库分类菜数）、0.9.10（0.9.9 构建修复：combine 六流退化、SettingsScreen 缺 RoundedCornerShape import、通知图标 tint 属性、推荐引擎单测三处过期断言）、0.9.11（用户实测反馈：首页整页滚动修底部遮挡、外卖按钮与提示文案淘宝闪购改淘宝、食物库分类改下拉）、0.9.12（去掉内置食物库：新装空菜单、启动清理没动过的预置菜、删除 SeedLoader 与恢复菜单入口）
- [ ] 装机验证并收反馈
