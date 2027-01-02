# HoYoGet 重写版 v2.5.4 · 更新弹窗一键下载 + 抗限流

修复更新弹窗显示一堆 `#`、`**` 标记且没有下载入口的问题；把已 404 的官网入口换成本仓库地址；并让「检查更新」在 GitHub API 被限流时仍能工作。

## 更新内容

- **一键下载**：发现新版本后弹窗内直接下载 APK（系统下载器，应用内显示进度），下载完成自动拉起系统安装界面；失败可点「重试下载」或改用浏览器。
- **更新说明去 Markdown 标记**：Release 说明改为分段渲染——标题加粗、要点带 ·、正文普通字号，不再出现 `#`、`##`、`**`、反引号。
- **检查更新抗限流**：`api.github.com` 未登录限流 60 次/小时/IP，打满后返回 403 会让「检查更新」直接失败。现在 API 失败自动改读 `releases.atom`（无限流）取最新 tag，再回退原接口。
- **失效链接修复**：原版 `hoyoget.com` 的使用文档 / 疑难解答 / 反馈与建议 / 赞助页面均已 404。更多页改为本仓库 README 与 Issues；关于页改为「GitHub 仓库」「GitHub Releases（一键下载）」与「赞赏码」。
- **赞赏码**：关于页新增赞赏码入口，应用内直接展示微信赞赏码；获取 N 次后的赞赏弹窗同样展示赞赏码。
- **保持不变**：v2.5.1 的新版扫码 / 明文短信验证码 / v2 凭据、液态玻璃 UI、随系统深浅色、ADB / 云游戏 / 抽卡链接逻辑均未改动。

## 验证

- 单元测试 57 / 57 通过（新增 MarkdownText 去标记 4 条、一键下载 DownloadManager 入队 3 条、releases.atom 兜底解析 3 条）。
- Android 7.0 ARMv7 模拟器安装运行最终 Release APK：更多页三条链接指向 GitHub；关于页显示 GitHub Releases 与赞赏码，赞赏码弹窗正常；「检查更新」在 GitHub API 被限流（实测 403、剩余额度 0）的情况下仍能取到最新版本号，弹窗正常弹出。
- 一键下载在模拟器内真实下载并进入安装流程（见 `验证报告.md` 第 5 节）。
- 签名与 v2.5.0-2.5.3 一致，可直接覆盖安装。

## 下载

- 文件：`HoYoGet-2.5.4-liquidglass-release.apk`
- 大小：1,830,876 字节
- SHA-256：`07874b7cf475940b23882e507f1ae529507316c6d10bcaeea567844101d78d13`
- 要求：Android 7.0+（minSdk 24）；包名 `com.stonejuntao.hoyoget`
- 版本：versionName `2.5.4` / versionCode `2005004`

一键下载：<https://github.com/Stonejuntao/HoYoGet-Rewrite/releases/latest>

详见仓库 `验证报告.md`。
