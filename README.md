# HoYoGet 重写版 v2.5.0 · 液态玻璃

## 更新亮点

- **全新液态玻璃 UI**：极光渐变背景、半透明玻璃面板（高光描边 + 内阴影）、玻璃按钮按压弹簧缩放、悬浮胶囊式 Tab 栏、全屏底部玻璃 Bottom Sheet、玻璃 AlertDialog。
- **随系统深浅色切换**：默认「跟随系统」，在系统日间 / 夜间模式间自动切换；设置中仍可手动选择 浅色 / 深色 / 极夜 / 跟随系统，以及原有的强调色、卡片透明度等外观选项。
- **可动液态玻璃开关（LiquidSwitch）**：滑动时玻璃球拉伸滑行，同时一圈流光圆环旋转扫过，模拟 iPhone 液态玻璃的开关动效。
- **新增 GitHub 更新检查**：设置 → 检查更新 优先读取本仓库的 Latest Release（解析 `tag_name` 与 APK 资产），失败时回退到原版更新接口；关于页新增「GitHub 仓库」入口。
- **原有功能全部保留**：账号登录获取、ADB 获取、云游戏获取、更多页面，以及所有登录方式、弹窗与设置项均与 2.4.2 重写版一致。

## 下载

- **GitHub Releases**：<https://github.com/Stonejuntao/HoYoGet-Rewrite/releases/latest>
- 最新版本：`v2.5.0`（versionCode `2005000`），`minSdk 24`（Android 7.0 及以上）
- 资产文件名：`HoYoGet-2.5.0-liquidglass-release.apk`
- 实机验证用的本地构建产物：1,605,780 字节，SHA-256 `36b9ad0a80704d7606cf80dafafdccdf870d384c718d955c7f04fd3a42ba8390`（由本仓库同一份源码构建）。
- Release 资产由 GitHub Actions 用同一份源码重新构建，大小与 SHA-256 以 Release 页面显示的资产摘要（及发布说明末尾的 CI 校验值）为准。
- 仓库内的 GitHub Actions 工作流会在推送到 `main` 后自动构建 Release APK 并发布到 Releases（见 `.github/workflows/release.yml`）。

> 改动说明：v2.5.0 相对 v2.4.2 只改界面表现与更新检查来源，不改动任何抽卡链接获取协议与接口；数据仍全部保存在本机，不收集任何用户信息。

## 界面预览

无需安装即可预览液态玻璃设计稿：用浏览器打开 [`design/liquid-glass/concept_glass.html`](design/liquid-glass/concept_glass.html)（浅色、深色、登录 Bottom Sheet 三种状态），概念板为 `design/liquid-glass/HoYoGet_LiquidGlass_概念板.png`。

## 功能一览

| 模块 | 能力 |
|---|---|
| 账号登录获取（原神 / 绝区零） | 短信验证码登录、账号密码登录、扫码登录（自绘二维码 + 1.5s 轮询 / 过期刷新）、Cookies 登录、极验 v4 人机验证、设备指纹、多用户管理（切换 / 添加 / 删除 / 导出 Cookies）、游戏账号列表、获取链接（`genAuthKey` + DS(5)）、成功弹窗与一键复制 / 跳转、赞助弹窗与获取计数 |
| ADB 获取（全部米游） | Shizuku（推荐）/ Root / 兼容模式，截取日志流并解析抽卡链接，Shizuku 用户服务（AIDL `IShellService`）、`AdbCaptureService` 前台服务、日志循环读取与兼容模式 |
| 云游戏获取（原神 / 崩铁） | 云游戏环境下的链接获取流程，与账号页共用登录与链接生成逻辑 |
| 更多 | 常用工具入口、公告、用户协议、隐私政策、第三方声明、开发者信息、关于与更新检查 |
| 设置 | 随系统 / 浅色 / 深色 / 极夜主题、强调色、卡片透明度滑块（同步调节玻璃透明度）、默认页、获取成功弹窗三开关（复制链接 / 显示获取到的链接 / 显示跳转按钮）、重置、检查更新 |
| 首次启动 | 内置用户协议与隐私政策同意页，同意后进入主界面 |

### 液态玻璃实现要点

- `ui/Glass.kt`：`AuroraBackground` 极光渐变背景；`glassSurface` 玻璃材质（半透明底色 + 顶部高光描边 + 内阴影，支持 `SolidBase` 用于弹窗/底部弹层避免透明窗口透底）；`GlassPanel`、`GlassIconButton`、`GlassPrimaryButton` / `GlassOutlinedButton` / `GlassTonalButton`（均带按压弹簧缩放）；`LiquidSwitch` 可动液态玻璃开关；`LiquidTabBar` 悬浮胶囊 Tab 栏（弹簧滑动指示器 + 流光扫过）；玻璃版 `AlertDialog`。
- `ui/Theme.kt`：HoyoTheme 跟随系统深浅色（`isSystemInDarkTheme()`），内置 `AuroraBackground`；`HoyoColors.glassScale` 受设置里的卡片透明度滑块影响。
- `ui/HoYoRoot.kt`：顶栏渐变圆点 + HoYoGet 标题 + 玻璃设置 / 更多圆按钮；底部悬浮 `LiquidTabBar`；子页面玻璃返回键与大标题。
- `ui/AccountTab.kt`：游客页按概念稿重排；登录方式改为全屏底部液态玻璃 Bottom Sheet（扫码登录带「推荐」徽章）；二维码弹窗使用 `GlassPanel(solidBase = true)` 并给二维码保留白色圆角底。
- `core/Models.kt`：`VERSION_NAME = 2.5.0`、`VERSION_CODE = 2005000`、`GITHUB_REPO = Stonejuntao/HoYoGet-Rewrite`。
- `net/BackendApi.kt`：`checkGithubUpdate()` 读取 `https://api.github.com/repos/Stonejuntao/HoYoGet-Rewrite/releases/latest`（`tag_name` → 版本号，APK 资产 `browser_download_url` / `size`，`body` → 更新说明）；`parseVersionCode()` 把 `2.5.0` 解析为 `2005000`；`checkUpdate()` 先 GitHub 后原接口兜底。

## 项目结构

```
HoYoGet-Rewrite/
├── app/src/main/
│   ├── AndroidManifest.xml              # 权限、ShizukuProvider、AdbCaptureService、GeetestActivity
│   ├── aidl/com/stonejuntao/hoyoget/adb/IShellService.aidl
│   ├── assets/gt4/                      # 极验 v4 人机验证 H5 资源
│   ├── java/com/stonejuntao/hoyoget/
│   │   ├── MainActivity.kt / HoYoGetApp.kt
│   │   ├── core/                        # Models / Prefs / CookieExport
│   │   ├── net/                         # Http / Ds / DeviceFp / PassportApi / TakumiApi / GachaUrl / BackendApi
│   │   ├── adb/                         # AdbController / ShellUserService / AdbCaptureService / GachaLinkParser / AdbState
│   │   └── ui/                          # Glass / Theme / HoYoRoot / 4 个 Tab / Settings / Dialogs / InfoScreens / GeetestActivity 等
│   └── res/
├── app/src/test/                        # 40 个 JUnit / Robolectric / Compose 测试（含浅色、深色截图测试与更新版本号测试）
├── design/liquid-glass/                 # 液态玻璃概念稿 HTML 与渲染脚本、概念板
├── keystore/rewrite-release.jks         # release 签名（alias hoyoget，口令 hoyoget123；仅用于本重写版签名）
├── .github/workflows/release.yml        # 推送到 main 后自动构建并发布 Release
├── RELEASE_NOTES.md                     # v2.5.0 Release 说明
├── 验证报告.md                           # 2.5.0 验证记录
└── README.md
```

## 构建

环境要求：JDK 17 及以上（推荐 21）、Android SDK Platform 36、Build-Tools 36.0.0。

```bash
# 1. 单元测试（Robolectric 首次运行需要联网下载 android-all 运行时）
./gradlew :app:testDebugUnitTest

# 2. 构建已签名 Release APK
./gradlew :app:assembleRelease
# 产物：app/build/outputs/apk/release/app-release.apk
```

- 若本机设置了 `ANDROID_HOME` 可不再写 `local.properties`；`local.properties` 已在 `.gitignore` 中。
- 签名配置在 `app/build.gradle.kts` 的 `signingConfigs.release`，指向仓库内 `keystore/rewrite-release.jks`。
- 直接向 `main` 分支推送会触发 GitHub Actions 自动构建并把 APK 发布到 Releases（若 `v2.5.0` Release 不存在）。

## 更新检查逻辑

「设置 → 检查更新」调用 `BackendApi.checkUpdate()`：

1. 首先请求 `https://api.github.com/repos/Stonejuntao/HoYoGet-Rewrite/releases/latest`，解析 `tag_name`（去掉 `v` → `2.5.0` → 2005000）与 APK 资产下载地址、大小、更新说明；
2. 与当前 `VERSION_CODE` 比较，更大则弹出更新说明与下载入口（默认前往 GitHub Releases 下载新版本）；
3. GitHub 接口不可用（无发布 / 限流 / 断网）时自动回退到原版更新接口。

## 验证

- 40 / 40 单元测试通过（含 `UpdateVersionTest` 版本号解析、`CookieAndPrefsTest` 主题默认跟随系统与 2.5.0 版本常量、浅色 / 深色两套 Robolectric 截图测试）。
- Release APK 已签名并校验（`versionName 2.5.0` / `versionCode 2005000`，实机验证用本地构建 SHA-256 见上）。
- 在 Android 7.0（API 24）ARMv7 模拟器上实机安装运行验证：浅色主界面、登录 Bottom Sheet、扫码登录拿到真实二维码、ADB / 云游戏 / 更多 Tab、设置页、开关切换并持久化、深色（极夜）界面。详见 [验证报告.md](验证报告.md)。

## 免责声明与致谢

- 原版 **HoYoGet 2.4.2**（`com.playerdeveloper.yuanshenget`，作者 **masm611 & TRIM5829**）因官方原因已停止维护；本项目是对其的反编译参照重写，仅供学习、研究与个人使用，与原版作者、米哈游 / HoYoverse 均无关。
- 请勿将本工具用于商业用途或任何违反相关服务条款的行为；由此产生的任何后果由使用者自行承担。
- 本应用不收集任何用户信息，登录 Cookie、设置等数据仅保存在本机。
- 极验 v4 H5 资源取自原版 APK，仅用于还原原版的人机验证流程。