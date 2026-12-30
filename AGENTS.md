# AGENTS.md · 味签

给在本仓库工作的 AI / 人类协作者的硬性说明。**与本文冲突的直觉一律以本文为准**；
本文没写的，先看 `docs/`，再问人。

## 1. 这是什么

自用的「这顿吃啥」安卓 App。打开 → 选餐次 → 3 秒出结果。
**纯本地**：无后端、无登录、除饭点推送通知与手动检查更新外不申请其他权限（INTERNET 仅在用户主动点「检查更新」时联网，不触发时全程离线；REQUEST_INSTALL_PACKAGES 仅用于把手动下载的新包交给系统安装器，不静默安装），数据只存在手机上。
界面以第一人称说话；**每日彩蛋已于 2026-11-03 移除，不要加回**。

## 2. 硬约束（违反即返工）

| # | 约束 | 原因 |
|---|------|------|
| 1 | 除手动检查更新外不联网：不引 OkHttp/Retrofit/Coil 等网络库，也不做远程图片加载；检查更新只走标准库 HttpURLConnection，且必须是用户主动触发（不后台轮询、不启动时自动检查） | 隐私卖点仍是"默认全程离线"，INTERNET 只为手动检查更新存在，从根上防止误加网络调用 |
| 2 | 不用 `Vibrator`，触感一律 `LocalHapticFeedback` | 避免 `VIBRATE` 权限，保持“除饭点推送通知外不申请其他权限”的口径（0.6 起） |
| 3 | 不用 `fallbackToDestructiveMigration()` | 用户数据只有这一份，升级清库等于丢历史 |
| 4 | 阈值/文案/色值的**唯一事实源是 `docs/04-常量与文案ID.md`** | 同一个数字写两处必漂 |
| 5 | 0.9.12 起已无内置食物库（`docs/foods_seed.json`、`SeedLoader` 等与 assets 同步任务均已删除），新装即空菜单；`AppDatabase` 种子清理靠 `FoodDao.deleteUntouchedSeeds()`（见 AppDatabase 注释）。1.3.4 可选模板菜库 `assets/template_foods.json` 不是种子：只有用户点「导入模板菜」按组勾选才写入，导入出来 `seedKey=null` 的普通自定义菜，删了不复活（规则见 docs/04 §5.10） | 预置菜会让新装不是空的，也会让"恢复菜单"复活删掉的条目 |
| 6 | 不升级 `kotlinx-serialization-json` 到 1.10+ | 见 §5 已知坑 |
| 7 | 封面图片只存应用内部 `covers/`，不联网、不加图片库依赖；旧 JSON v1 只存路径、不存图片本身 | 换设备导入后原图不在时 UI 显示占位，不崩；0.8 起导出是 zip v2，封面由 covers.json 映射进包，导入时以新随机文件名拷回 |

## 3. 环境与命令（本机 Windows + PowerShell 7）

```powershell
# SDK：C:\Env\android-sdk（platform-tools / platforms\android-37.0 / build-tools\36.0.0）
# local.properties 里写 sdk.dir，不进 git
# Gradle 用项目 wrapper，本机另有 C:\Env\gradle-9.8.2 可应急

# 日常出包走脚本：单测 + release 打包 + 权限断言 + apksigner 验签 + 归档一条龙
.\scripts\build.ps1 [-SkipTests] [-Install] [-NoProxy]

# 发布 APK 与更新清单到本仓 Release（weiqian-v<版本>）
.\scripts\publish-apk.ps1 -Notes "本次更新说明"

# 单独跑某一步
$env:GRADLE_OPTS="-Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=7890"
.\gradlew.bat assembleRelease
.\gradlew.bat testDebugUnitTest
.\gradlew.bat installRelease     # 需要设备/模拟器

# 权限断言（允许出现的是 DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION、饭点推送 POST_NOTIFICATIONS、检查更新 INTERNET、检查更新 REQUEST_INSTALL_PACKAGES）
apkanalyzer manifest permissions app\build\outputs\apk\release\app-release.apk
```

- **Java 不读 `HTTPS_PROXY`**：Gradle 走代理必须用 `GRADLE_OPTS` 的 `-Dhttps.proxyHost/Port`，
  或写进 `~/.gradle/gradle.properties` 的 `systemProp.*`。**不要**把代理写进仓库的 `gradle.properties`。
- 模拟器/真机操作：`adb` 在 `C:\Env\android-sdk\platform-tools\`。
- Git Bash 下 `adb pull /sdcard/x` 会被路径转换搞坏，先 `export MSYS_NO_PATHCONV=1`。

## 4. 代码约定

- 包结构：`data/{room,prefs,seed,repo}`、`domain/`、`ui/{theme,home,foods,history,settings,common}`。
- 单 Activity + Compose Navigation，5 个顶级 tab（首页 / 食物库 / 历史 / 小厨房 / 设置）；结果页是首页状态机，不做独立路由。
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
   验收标准是"没有 VIBRATE / 存储 / 相机权限"，INTERNET 仅随手动检查更新出现，REQUEST_INSTALL_PACKAGES 仅随检查更新出现，不是"输出为空"。
5. **拉数据库**：Room 开了 WAL，只拉 `fanfan.db` 会看到空库；要连 `-wal` 一起拉，
   且**不要**带 `-shm`（陈旧 shm 会让 sqlite 忽略 WAL），或者干脆 `run-as` 里用 `sqlite3`。
6. 模拟器窗口默认横屏 1920×1080，但可以用
   `adb shell wm size 1080x2340 && adb shell wm density 440 && adb shell settings put system user_rotation 0`
   强制成手机竖屏比例来验证布局；验证完记得 `wm size reset`。
7. **模拟器截图全黑 = 镜像问题，不是 swiftshader**：`aosp_atd`（旧 AVD `fanfan`）是测试专用镜像，**不渲染画面**，
   `screencap` / `screenrecord` / 窗口截图一律纯黑（2026-12-22 实测；之前记成 swiftshader 是误判）。
   验收 UI 用 `fanfan-ui`（`system-images;android-35;google_apis;x86_64`，Pixel 7，1080×2400/420dpi），
   启动命令：`C:\Env\android-sdk\emulator\emulator.exe -avd fanfan-ui -no-audio -no-boot-anim -no-snapshot`，
   装包后等首帧（首次启动会先停几秒启动页）再 `adb exec-out screencap -p > x.png`；控件坐标用 `uiautomator dump` 拿。
   别去截 Windows 桌面/窗口当 App 截图（会截到盖在上面的浏览器）。
8. **封面 `Bitmap` 绝不手动 `recycle()`**（2026-12-24 真机闪退根因）：封面位图由全局 `FoodCoverCache`（8MB `LruCache`）共享，且被 Compose `GraphicsLayer`/`BitmapPainter` 绘制列表引用。以前在 `onDispose`/换图时手动 `recycle()` 会让缓存残留已回收位图，下一帧抛 `Canvas: trying to use a recycled bitmap`（1.0.2 起就有，只在有 `coverUri` 的数据上出现，示例菜无封面测不出）。规则：封面位图只交给 LRU + GC 管理；取缓存走 `FoodCoverCache.getUsable()`（`sizeOf` 用 `width*height*4`，不能用会随回收归零的 `byteCount`）。回归测试见 `FoodCoverLifecycleTest`（宿主 Activity 在 `app/src/debug/`）。
9. **插着真机时别跑 `connectedDebugAndroidTest`**：它会在所有连接设备上跑并默认卸载目标 App——真机会被清空全部数据！改跑 `assembleDebug assembleDebugAndroidTest` 后手动 `adb -s emulator-5554 install -r` + `adb -s emulator-5554 shell am instrument`（每条 `adb` 显式带 `-s` 指定设备）。

## 6. 交付纪律

- 改完必须跑：`testDebugUnitTest`（引擎/契约有测试就必须绿）+ `assembleRelease`（含权限断言与 `apksigner verify`）。
- 动了 UI：装到模拟器截图看一眼再提交，别只凭编译通过就宣布完成。
- 动了文档：检查交叉引用（`§` 指向的章节真的存在）。
- 提交与发版遵循 §9，正文列要点。**不加任何 AI 署名**。
- 不提交清单见 §9；**要提交**：`app/schemas/*.json`（Room 结构，写迁移的依据；1/2/3/4.json 均由 KSP 真实导出，禁止手写占位 hash）。

## 7. 文档地图

| 文件 | 什么时候看 |
|------|-----------|
| `docs/01-PRD-产品需求.md` | 功能边界、验收标准、里程碑、权限清单 |
| `docs/02-技术设计.md` | 表结构、引擎伪代码、备份契约、构建命令、迁移策略 |
| `docs/03-页面与文案.md` | 页面状态机、空状态、文案调性、配色与动效 |
| `docs/04-常量与文案ID.md` | **改数值/文案/色值前必看**，含变更联动清单 |

## 8. 当前进度

- [x] 文档 v1.1 定稿
- [x] M1 骨架（构建链路、Room、导航、种子导入、7 条单测、模拟器跑通）
- [x] M2 推荐闭环（引擎 23 条单测、首页状态机、评价三态、历史页，模拟器全流程验证）
- [x] M3 完整 v1（食物库 CRUD、编辑页、设置、菜单恢复/重置、备份导入导出，38 条单测 + 1 条设备端往返测试）
- [x] M4 出包就绪（图标 + 启动页、竖屏布局验证、冷启动 1.0–1.5 s、APK 14 MB、权限断言通过）
- [x] 0.2.0～0.9.12 已提交（commit 2a84626）：食物封面、移除每日彩蛋、第一人称文案、主题 5 色×明暗、餐次记忆、历史统计、桌面小组件、饭点提醒横幅与推送、外卖 deeplink 三入口、备份自动化与含封面 zip、数据库 v3（新增 kitchen_dishes 小厨房）、0.9.12 去掉内置食物库。已跑 `assembleDebug` + `testDebugUnitTest` 通过，85 条 JVM 单测全绿。
- [x] 0.9.12 优化（2026-11-04，未提交）：移除 WorkManager 依赖（自动备份改 FanApp 启动时按约 7 天间隔检查触发），权限实测回到只有 DYNAMIC + POST_NOTIFICATIONS；Room schema 1/2/3 全部真实导出（2.json 用临时探针导出）；删除种子死代码（SeedLoader 等 4 个 kt + docs/foods_seed.json）；修导入回滚漏 kitchen_dishes；UI 文案全部收敛到 Copy.kt；文档同步到 0.9.12。迁移测试与真机落地页验证仍待做。
- [x] 0.9.13 收尾（2026-11-06）：数据库 **v4**——v3 加复合索引时漏涨版本号会导致 0.9.12 升级崩溃，已补 `MIGRATION_3_4` 与真实导出的 `4.json`；R2 待重传队列按条目增删（`PendingQueue` + 契约测试）；`MainActivity` 不再在旋转/重建时重放推送餐次；小厨房文案收进 `Copy.kt`。113 条单测全绿，AVD 实机验证 v3→v4 迁移与转屏不掉卡。
- [x] 0.9.13 UI 打磨（2026-11-06）：默认主题 `pink` 不再被映射到暮紫（根因），浅粉重调为 `#B25070` 并带专属粉中性面；全部输入框统一 14dp 圆角；图标换成粉色饭碗版，`scripts/make_icons.py` 入库可重生成；启动页/小组件色值跟默认主题同步。119 条单测全绿。
- [x] 0.9.13 可读性与排版（2026-11-06）：补齐 `tertiary`/`inverse*`/`surfaceDim`/`surfaceBright`（M3 基线紫不再漏进 Snackbar）；系统栏图标跟随 App 明暗；卡片统一 `FanfanCard` 实底色 + 1dp 描边；光晕收敛为单道；底部导航 80dp + 实心主色药丸选中态；首页餐次/筛选合成控制卡、主 CTA 唯一化。121 条单测全绿。
- [x] 1.0.0（2026-11-06）：`versionCode 24 / versionName "1.0.0"`；默认主题浅粉（`themeColor` 默认 `pink` → `ThemeColor.PINK`）；设置页版本号改读 `BuildConfig.VERSION_NAME`；首页空态提示与待重传张数文案按新布局/队列口径修正。121 条单测全绿。
- [x] 1.0.0 真机反馈修复（2026-11-06）：图标按描边重心居中、去掉悬浮爱心/闪光、底色压深并提饱和；首页标题改「吃啥呢」；「看看菜单」与底栏共用 `switchTab`（修进菜单后回不到首页）；底栏透明（修结果卡下方白缝）；食物库行改小胶囊标签 + 单行省略；历史热力改 GitHub 版式铺满宽度；淘宝按钮改按包名拉起淘宝（原来写死 eleme://home）。
- [x] 1.0.0 字体（2026-11-06）：设置新增「字体」二选一（系统 / 站酷快乐体，默认快乐体），字体打包在 `res/font` 不联网；`fanfanTypography` 逐个角色套 FontFamily，`eyebrowStyle` 跟随。黄油体因缺 `·`、小字糊、8MB 被剔除。121 条单测全绿，APK 18.4MB。
- [x] 1.0.0 结果卡动效（2026-11-06）：首张卡 scale 0.86→1 + 上浮 32dp，spring 阻尼 0.72 带轻微过冲；卡片内部 8 段按进度阈值依次抬起 8dp；「换一个」降级成 220ms 轻淡入；去掉 2° 旋转。系统动画比例为 0 时直接落位。
- [x] 1.0.2 液态玻璃（2026-12-21）：玻璃只上功能层（底部导航悬浮玻璃条 `GlassDock`、编辑页顶栏 `GlassTopBar`、对话框 `GlassDialog`、`GlassSnackbar`、`GlassFab`、下拉菜单回退档），内容卡 `FanfanCard` 仍实色；`Glass.kt` 用 `GraphicsLayer` 录背景源 + `BlurEffect` 真模糊（Android 12+，低版本抬 alpha 回退）；数值单一事实源 `GlassTokens.kt`，`GlassTokensTest` 钉住档位与玻璃上文字 AA 对比度（深色两档 alpha 因此抬到 0.72/0.78）。136 条单测全绿，AVD 上首页/食物库/设置/编辑页/对话框无崩溃。模拟器截图仍全黑（swiftshader 下 screencap 全 0，历史遗留），视觉未截图验收。
- [x] 1.0.2 主题收敛 + 换字体（2026-12-21）：只保留浅粉一套配色（删 6 套 `ACCENT_*`/`NEUTRAL_*`、`ThemeColor` 枚举只剩 PINK、`fromId` 一律回落 PINK、设置页删「配色」整组、`setThemeColor` 删、备份 `themeColor` 字段保留不读）；`secondary` 从冷蓝灰改暖灰玫 `#7A5A66`；页面背景加三团色斑（`blobA/B/C`，液态玻璃的模糊源，`glassBackdropSource` 把整页底色一起录进层）；字体换得意黑（`font_smiley.ttf` 2.5MB，OFL 文本在 `assets/licenses/`），`fanfanTypography` 只把 `display*`/`headline*` 换成展示字、正文/标签回系统字体，`baseTypography` 展示字统一 400；`SettingsStore.fontFamily` 默认 `smiley`、旧 `kuaile` 回落默认；设置页字体预览改成标题+正文两行。135 条单测全绿（`ThemeColorTest` 重写 + 新增色斑对比度断言）。
- [x] 1.0.3 液态玻璃几何 + 字体写死（2026-12-21）：按 iOS 26 三条几何规则重排——控件一律 capsule（`AppShape.Capsule`，按钮/FilterChip/输入框/导航条/Snackbar/FAB）、卡片 16dp / 结果卡 22dp / 弹层 28dp、卡内 concentric 小一档，`FanfanShapes` 覆盖 M3 默认 Shapes，描边统一 1dp；编辑页顶栏按钮换 40dp 圆形玻璃 `GlassIconButton`；FAB 文字改 `onPrimaryContainer`（primary 压玻璃只有 4.18）。字体方案写死（`FanfanFonts`：展示字得意黑 / 正文系统字体），删 `AppFont`、`Settings.fontFamily`、设置页「字体」分组与 `setFontFamily`。135 条单测全绿。
- [x] 1.0.4 功能层玻璃全量（P0–P2，2026-12-21）：`GlassButton`/`GlassField`/`GlassIconButton`/`GlassDialog`(遮罩+动效)/`GlassSheet`/`GlassFab`(按压态)/`scrollEdgeFade` 全部落地；15 个裸 FilterChip 收进 `SelectedChip`、16 个 OutlinedTextField 收进 `GlassField`、3 个裸 IconButton 换玻璃版、5 个 Slider 共用 `glassSliderColors()`；底栏升 L3 折射（Android 13+ AGSL RuntimeShader，低版本退回 L2）；`LocalReduceMotion`/`LocalReduceTransparency` 无障碍回退；删 10 个 Copy 死常量与 `AppShape.XS`/`AppControlShape`/`GlassRim.NONE`。138 条单测全绿。
- [x] 1.1.0 UI 整体重做（2026-12-22）：真机模拟器（AVD `fanfan-ui`，google_apis android-35）逐页截图审计后一次性重构——修深色模式纯黑字（`LocalContentColor` 兜底）、根 `Scaffold` 双倍状态栏 inset、主按钮改实心主色；液态玻璃退场（对话框/菜单/底栏/顶栏/按钮/输入全部实色，遮罩/描边/对比度按 docs/04 §7 新表）；新增 `FanfanSlider` 自绘滑块、`fanfanSwitchColors`、`PageHeader`、`SectionLabel`；食物库/小厨房的 FAB 改为标题右侧「添加」按钮（不再压列表）；编辑页顶栏改文字「保存」+ 删除收成红色图标；历史页补 `PageHeader` + 白卡 + 空热力格描边；设置页 PageHeader + 新滑块/开关。138 条单测通过，浅色/深色/弹层截图见 `C:\Workspace\Hermes6-12-22anfan-ui-review\shots`（v2-*）。
- [x] 味签 1.1.0 第二波（2026-12-22）：图标定版 B1 香气漩涡（樱粉 #F4D1D4 + 玻璃签条；values-night 同步 #F4D1D4）；品牌落地——CTA「抽一张」、结果卡签面（漩涡徽+「这一味」）、「再抽一张」「就它了」、首页未抽主视觉 `SignBarsHero` 三支签条；评价三态语义色（青绿/琥珀/砖红，`ratingTones`）；食物库占位色只用樱粉同族、行尾改图标按钮、底 padding 24+dock；小厨房空态插画 + 结论句；历史结论句 + 热力图去 min48 + 图例 + 「连续天数」；小组件文案改抽签口径。138 条单测通过。
- [x] 味签 1.1.0 第三波（2026-12-22）：首页筛选标题收成「口味筛选」、饭点横幅主按钮改「就抽{餐次}」、「看看菜单」降为居中次级胶囊、评价后 5 秒可撤销（`EatRecordDao.clearRating` 只清 rating/ratedAt，记录保留）；食物库分类标签改「全部分类 · N 道」、行尾改小厨房图标与「添加」区分、空态换签条插画；小厨房只有 1 道菜时不再显示「今晚抽一道」（2~3 道且无筛选时才出）；历史单条记录不在卡里重复「最常吃」、空态换签条插画；设置页备份说明移入「数据」、忌口拆成标题+说明行；`GlassIconButton` 外层统一 48dp 触控靶心（视觉圆形仍由 `size` 控制）；通知/小组件里的旧「帮我决定」文案清掉。138 条单测通过，AVD `fanfan-ui` 浅/深色逐页截图核验，评价撤销在历史页确认回到未评。
- [x] 味签 1.1.0 第四波（2026-12-22，功能）：历史页改评加「已记下」Snackbar + 5 秒撤销（`EatRecordDao.restoreRating` 恢复原 rating/ratedAt）；小厨房「就做这个」加 5 秒撤销（`KitchenDishDao.restoreCookedState` 恢复 cookedCount/lastCookedAt，写入改 runCatching 不崩）；外部入口回首页：通知点开、小组件空白处点击都经 `FanApp.openHome` 让 `FanfanRoot` 强制 `switchTab("home")`（App 停在历史/设置也不丢跳转），通知同时预选餐次。138 条单测通过，AVD 回归通知/小组件入口与两条撤销链路。
- [x] 推荐引擎改时间折扣 Thompson Sampling（2026-12-24，`53bb242`）：新增 `domain/RatingPosterior.kt`，按 30 天半衰期折扣累计已评记录的 Beta 后验，手写 Marsaglia–Tsang Gamma + Box–Muller 采样（固定 seed 可复现、零新依赖）；打分 = 后验采样分 × 筛选因子 × 分类多样性乘子后轮盘赌，旧线性 `W_*` 加减分全删；修「不想再吃」30 天冷却后权重反弹 3 倍的 bug，`latestRatings` 只取 `rating != 0` 的最新一条。148 条单测全绿。
- [x] 1.1.0 UI 打磨（2026-12-24～28）：`Copy.kt` 文案精简（「标签与口味」合并、推送开关改「到饭点提醒我」、R2 说明去外部产品口径）；动效换 M3 token（底栏 Fade Through 100/250ms、编辑页 Shared Axis 320/180ms、Snackbar 2.2s/3.5s）；深色 `surface` 系列整体提亮一档；底栏 5 图标换自绘实心矢量；`enableOnBackInvokedCallback`；选中芯片不再插 ✓（避免 FlowRow 重排）；Snackbar 改主题 surface 胶囊。148 条单测全绿。
- [x] 1.2.0 四套时令主题 + 玻璃回归（2026-12-28）：复用同一套四时主题色值（朝露 / 天青 亮 · 晚霞 / 星夜 暗），色值一比一搬运；主题即明暗，删 `ThemeMode`，`Settings.theme` 新键（auto + 4 id，默认 auto：浅→朝露、深→晚霞），旧 `themeColor`/`themeMode` 保留读写兼容备份；`ThemeColor` 扩 5 值、`AppColors` 加 cardTint/floatTint/blob alpha，`LocalAppColors` 给材质层；`FanfanCard`/Dock/TopBar/Dialog/Sheet/Button/Chip/IconButton/Snackbar 全部改玻璃（`Modifier.glass` 加 `card` 档，tint 取主题）；底栏选中态改 primary 实色 + onPrimary；开关滑块固定白色；设置页 2×2 `ThemeCard` + 跟随系统开关。暗色玻璃 alpha 抬到 .72/.80（压白盘底要过 AA）、光斑 alpha 下调（提示字过 AA），与源配色原值不同是味签自己的约束。首页三支签条 / 小厨房空态 / 抽签动效的漩涡全部改为主题派生色（原来写死樱粉 13 处，晚霞/星夜下突兀）；图标 / 启动页 / 小组件仍保持樱粉签条口径不跟主题。151 条单测全绿（`ThemeColorTest`/`GlassTokensTest` 四套矩阵重写），AVD 四套主题切换截图核验。
- [x] 1.2.0 主视觉换生图（2026-12-28）：`SignBarsHero`（C1 签筒抽起）与 `SingleStickHero`（C2 单支斜签绕光带）改为 `res/drawable-nodpi/hero_cup_*` / `hero_stick_*` 四套主题位图，按 `LocalResolvedTheme` 选图（AUTO 已在 `FanfanTheme` 解析）；原 Canvas 直绘的 `Stick`/`StickShape`/`stickColors` 删掉，`SignShuffleHero` 去掉叠在签条上的 SwirlMark；源图在 `docs/art/gen/`（按主题命名）。**图标保持 12-22 定版 B1 香气漩涡不动**（A1 尖头签、A 签筒候选均弃用）。
- [x] 1.2.0 字体换霞鹜文楷 + Caveat（2026-12-28）：展示字由得意黑换霞鹜文楷屏幕版（`res/font/font_wenkai.ttf`，3.4MB 子集）——得意黑偏海报感、与「签」的柔和调性不搭且只有 400 一档（菜名 SemiBold 是伪粗）；历史统计大数字换 Caveat 手写体（`font_caveat.ttf`，58KB）；删 `font_smiley.ttf` 与 SmileySans OFL，补 OFL-LXGWWenKai/OFL-Caveat。去掉中文负字距（`displaySmall -0.5sp` / `headlineMedium -0.3sp`）和菜名伪粗。151 条单测全绿，AVD 截图核验。
- [x] 1.2.0 底栏选中态重做（2026-12-28）：由「图标+文字整块进 primary 胶囊」改为 iOS 26 tab bar 语法——选中只给图标套 min 44dp × 28dp 的主色小胶囊（icon onPrimary）+ 文字 onSurface 加重；未选无胶囊（onSurfaceVariant）。`GlassDockItem` 里旧的 `pillBorder` 删除。151 条单测全绿，AVD 四套主题截图核验。
- [x] 1.3.0 奶油手账主题（2026-12-28）：主题收敛为奶油手账（`cream`，亮）+ 可可夜（`cream_dark`，暗）+ `auto`（旧 `zhaolu/tianqing`→奶油、`wanxia/xingye`→可可夜，读取映射不写回存储）；材质从液态玻璃换奶油纸贴纸（`Glass.kt` 签名保留、内部实色纸面 + 柔棕线 + 内圈贴纸白边 + 柔棕轻投影，模糊/AGSL 折射/`LocalReduceTransparency` 退役），`GlassTokens` 换纸面数值；主色草莓粉 `#BE4159`（浅粉放不下白字 4.5）；光斑删除改纸色微渐变+点阵纸纹；图标换签筒贴纸（底 `#F6E2C4`，B1 源图留 `icon-source-b1-legacy.png`），主视觉/空态换 4 张透明贴纸位图（`hero_*_cream/dark`），摇签改三支竹签手绘扇形；小组件颜色全走 `@color` 资源不代码写死（修系统切明暗时背景变字色不变的 bug）；字体文楷+Caveat、评价三态不动。149 条单测全绿，权限 3 条；覆盖安装 101 道菜与旧 theme id 原值保留实测通过，截图 `docs/screenshots/cream-1.3.0/`。注意：以后 `icon-source.png` 用 `scripts/make_icons.py` 重切，不要手动改各 mipmap。
- [x] 1.3.1 「邮票文具手账」全站重做（2026-12-28）：1.3.0 奶油换皮被 Master 评「小改」，先出 A/B 两套高保真概念稿（`docs/art/concept-2026-12-28/`）圈选 **B 日系邮票文具手账** 并认可首页真机链路后全站重铺——方格纸底 + 首页活页孔、邮票齿形餐次（`StampShape` 外凸圆齿 Path）、牛皮纸打孔标签条、连号票根结果签纸（票头/撕票虚线/邮戳 `PostmarkSeal`）、书签页签底栏 `JournalBookmarkBar`（五页签从底部凸出，选中顶红短线 + 手绘 1.9dp 细线图标）；食物库改菜谱索引卡（Caveat 编号 + 文楷菜名）、小厨房改食谱卡盒（双胶带食谱票 + 书脊色带行）、历史热力改圆章盖章格、主题卡改两本迷你活页手账预览；`StampActionButton` 用四角 L 角花代替完整内框（防压图标）且按钮文字 `softWrap=false`（防保存挤两行）；贴纸只留 3 张无字去背景 PNG（合计 <50KB），旧 `hero_*` 与死插画组件删除；版本 `1.3.1 (31)`。149 条单测全绿，权限 3 条，截图 `docs/screenshots/stamp-journal/`。
- [x] 1.3.2 手动检查更新（2026-12-30）：设置页「关于」新增「检查更新」按钮，默认全程离线，仅用户主动点才请求本仓 Release 的 `weiqian-latest.json`（标准库 HttpURLConnection，不引网络库、不后台轮询）；远端版本更新时下载 APK 到 `filesDir/updates`、校验 sha256 后经 FileProvider 交给系统安装器，未授权「安装未知应用」先跳系统授权页；新增 `REQUEST_INSTALL_PACKAGES`（不静默安装），`file_paths.xml` 只暴露 `updates/`；`scripts/publish-apk.ps1` 发布味签 APK 与清单；权限断言 4 条，单测全绿。
- [x] 1.3.3 开源单人化（2026-12-30）：MIT 许可公开本仓；删除 Cloudflare R2 拍照同步（SigV4 / SecretCrypto / 待重传队列 / exifinterface）与情侣语义功能（「对象的忌口」、小厨房主厨三档筛选与轮换、统计分段），保留 Room/备份旧列兼容旧库与旧备份；文档与文案收敛为单人自用；更新清单与发布脚本指回本仓 Release；权限 4 条，136 条单测全绿。
- [x] 1.3.3 对外命名统一为 weiqian（2026-12-30）：APK、更新清单、Release tag 与下载脚本全部改 `weiqian-*`（`weiqian-<ver>.apk` / `weiqian-latest.json` / `weiqian-v<ver>`），包名 `com.meayu.fanfan` 保持不变以保覆盖安装；136 条单测全绿。
- [x] 1.3.3 正式 release 签名（2026-12-30）：新增自有 keystore（`~/.android/weiqian-release.keystore`，仅本机 `local.properties` 配置，不入库），`build.ps1` 切 `assembleRelease` + `apksigner verify`（v2/v3），APK 去掉 `-debug` 后缀为 `weiqian-<版本>.apk`；补 R8 保 Room/serialization 规则，4.6MB，136 条单测全绿。
- [x] 1.3.3 设置页主题三选一与弹窗/提示修正（2026-12-30）：主题去掉两张预览卡改为「浅色 / 暗色 / 跟随系统」并列芯片；`GlassDialog` 改邮票票根语言（纸面 + 手撕胶带 + 撕票线 + 文楷标题 + 票根按钮），`GlassSnackbar` 改顶部贴纸便签（纸面实底 + 手撕胶带 + 柔棕描边，不压底栏）；更新失败统一走 `Copy.UPDATE_FAILED` 中文短句、异常只进 `Log.w`；136 条单测全绿，AVD 浅/深色截图验收。
- [x] 1.3.3 圆角与弹窗按钮全站收敛（2026-12-30）：89 处 `RoundedCornerShape` 与 `AppShape` 五档统一为 2dp 手账纸角（`Capsule` 也从圆形退场），删除/封印/确认弹窗的 M3 `Button`/`TextButton` 全换 `StampActionButton`/`TicketActionButton`；136 条单测全绿，AVD 浅/深色截图验收。
- [x] 1.3.3 设置项表现式改造（2026-12-30）：辣度/价格（设置页与食物编辑页）改分段纸票芯片，避免重复改票根刻度尺 + 邮戳拇指，4 处 M3 `Switch` 全换 2dp 纸票 `FanfanSwitch`；136 条单测全绿，AVD 浅/深色截图验收。
- [x] 1.3.4 食物库模板菜与批量添加（2026-12-30）：`assets/template_foods.json` 5 组 69 道可选模板（家常/外卖/粉面/轻食/早餐饮品，用户按组勾选才入库，`seedKey=null`，不是种子）；食物库页头「⋯ 更多」菜单 + 空菜单两个票根按钮（导入模板菜 / 批量添加）；导入后 Snackbar 3.5 秒撤销，常驻「清掉模板菜」只删该批次里没吃过、没收藏、没封印、没封面的行（`templateImportAt` 批次指针，空导入不写）；`BatchFoodInput` 一行一道 `菜名[,分类[,辣度]]` 粘贴解析；Android `ACTION_SEND text/plain` 分享菜名预填添加页（`SharedDishName.extract`）。新增 `TemplatePackTest` / `BatchFoodInputTest` / `SharedDishNameTest` 共 16 条，152 条单测全绿；版本 1.3.4 (34)。
- [x] 1.3.4 食物库滚动收起与网格视图（2026-12-30）：页头 + 搜索 + 分类牌 + 页签整块随滚动收起/展开（`FoodsHeaderAutoHide` 纯状态机，阈值 48dp、方向反转清零防抖；搜索框聚焦、切页签/分类/搜索/视图时强制展开并回顶；`AnimatedVisibility` expand/shrink 220/180ms，系统动画比例 0 直接落位）；页头加列表/网格切换钮（自绘 `ic_view_grid` / `ic_view_list`，图标显示「点了会切到什么」），网格为两列封面卡（`GridCells.Adaptive(150dp)`，1:1 封面/占位 + 文楷菜名两行 + 分类标签 + 价格辣度 + 收藏心 + 封面右下小厨房圆钮）；视图偏好存本机 `foodsViewMode`（不进备份）。`FoodsHeaderAutoHideTest` / `FoodsViewModeTest` 新增 8 条，160 条单测全绿；AVD 浅/深色实测滚动收起/展开、网格、重启持久化、搜索聚焦不收。
- [ ] 装机验证并收反馈

## 9. 提交与发版约定（2026-12-30 拍板）

- **提交身份**：统一 GitHub noreply 邮箱 `220037273+meayu-lomie@users.noreply.github.com`，不改用私人邮箱。
- **一次发版只提交一次**：先改 `app/build.gradle.kts` 里 `versionCode` / `versionName`（唯一版本事实源）→ 跑 `.\scripts\build.ps1` 确认单测、release 打包、权限断言、`apksigner verify` 全通过 → `git add -A && git commit` 把功能改动与版本号放进**同一条提交**（不再拆「功能提交 + chore(release) 版本号」两条）→ `git push origin main` → `.\scripts\publish-apk.ps1 -Notes "……"` 发布 `weiqian-<版本>.apk` 与 `weiqian-latest.json`。构建失败就不先提交，历史里不落半成品。
- **提交信息格式**（Conventional Commits + Chris Beams 正文规则）：
  `<type>(<scope>): <中文一句话摘要>（vX.Y.Z）`。
  type 用 `feat` / `fix` / `docs` / `test` / `chore` / `refactor` / `perf`；纯版本发布用 `chore(release)`。
  scope 写模块（`update` / `kitchen` / `foods` / `history` / `settings` / `theme` / `ui` / `backup` / `recommend` / `reminder` / `widget` / `build` / `release`）。
  摘要写用户可感知的结果（≤50 字，句末不加句号），发版提交标题末尾带 `(vX.Y.Z)`。
  正文空一行，用 `- ` 列要点（改了什么、为什么、副作用），每行 ≤72 列（中文约 30–40 字）；破坏兼容（存储/数据格式/旧升级路径）在末尾写 `BREAKING CHANGE: ……`。**严禁 `Co-Authored-By` 或任何 AI 署名**。
  例：`feat(update): 新增手动检查更新与正式签名打包（v1.3.2）`。
- **不入库**（见 `.gitignore`）：`local.properties`、`*.keystore`、`*.jks`、`.gradle/`、`build/`、`.kotlin/`、`dist/`、`*.apk`、`captures/`、`.idea/`、`*.iml`、`__pycache__/`、`.alma-snapshots/`、`.hermes/`。
  **要入库**：`app/schemas/*.json`、签名 R8 规则 `app/proguard-rules.pro`、`docs/`、发布与构建脚本。
