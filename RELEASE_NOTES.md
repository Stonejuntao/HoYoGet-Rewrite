# HoYoGet 重写版 v2.5.1 · 登录协议修复

修复 2027-01 官方登录升级导致的扫码登录与短信验证码登录故障；液态玻璃界面与其它功能保持不变。

## 修复内容

- **扫码登录**：旧 `ddxf5dufpuyo` App 扫码通道已被官方下线（米游社扫旧码会提示「请使用最新的网页来登录」）。改用新版 Passport App 扫码流程：`app_id=bll8iq97cem8`、`client_type=3`、`2.90.1` 版本头、4X DS 签名（`salt=xV8v4Qu54lUKrEYFZkJhB8cuOh9Asafs`）；确认后从 `tokens[]` 取 `token_type=1` 的 stoken。
- **短信验证码**：修复 `captcha` 被错误 RSA 加密的问题，改为明文提交（仅手机号与区号 RSA）。官方接口对错误验证码由稳定的 `-3205 验证码错误` 变为正常的 `-3209 验证码已失效，请重新获取`。
- **v2 凭据资料获取**：登录后优先通过官方 SDK `exchangeToken(stoken → ltoken_v2)` + `profileByLtoken` 读取 uid / 昵称 / 头像，失败回退旧 `getCookieAccountInfoBySToken`；账号 SDK 头升级为 `2.120.0` / `2.44.0` 并补上 DS2 与 `x-rpc-lifecycle_id`。

## 验证

- 单元测试 46 / 46 通过（新增 4X DS、SDK DS2 固定向量、新扫码 token 解析与过期判断测试）。
- Android 7.0 ARMv7 模拟器安装运行 Release 包：扫码二维码可解码为 `user.mihoyo.com/login-platform/mobile.html?...&token_types=1#/login/qr`；短信登录错误验证码提示「验证码已失效，请重新获取」；启动与液态玻璃界面无回归。
- 使用 App 真实代码直连官方接口：`createQrLogin` 返回 `token_types=1` 二维码、轮询状态 `Created`；`loginBySms` 返回 `-3209`；`exchangeToken` / `getCookieAccountInfoBySToken` 对无效 token 返回 `-100` 而非签名参数错误。
- 真机实扫与真实短信验证码登录仍需用户用本人账号完成最后一步（自动化环境无真实账号）。

## 下载

- 文件：`HoYoGet-2.5.1-liquidglass-release.apk`
- 大小：1,605,780 字节
- SHA-256：`bf5fecfcc0692efd0a405c6e77bf2374a2f9f68d3241dd9bb72ff73addaee1a9`
- 要求：Android 7.0+（minSdk 24）；包名 `com.stonejuntao.hoyoget`
- 版本：versionName `2.5.1` / versionCode `2005001`

详见仓库 `验证报告.md`。
