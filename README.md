# 任意打开 (AnyOpen)

一款基于 Kotlin + Jetpack Compose 构建的 Android 系统级「打开方式」自定义路由工具，可将手机上**任何已安装应用**（或应用内部的指定导出 Activity）添加到**任意文件扩展名、MIME 类型、网页链接协议与系统分享菜单**中。

## 核心特性

- **双向自由绑定**
  - 按「打开方式」管理：预设常见文本/代码、图片、视频、音频、PDF/办公文档、压缩包、HTTP/HTTPS 链接、系统分享与万能兜底规则，也支持随时新建自定义扩展名、域名、协议或 MIME 规则。
  - 按「应用库」反选：浏览本机所有桌面应用与系统应用，一键勾选将其加入任意一个或多个打开方式；支持展开指定应用内部导出的 Activity，也支持手动输入包名。
- **半透明底部弹窗路由器 (`OpenRouterActivity`)**
  - 当外部文件管理器、聊天软件或浏览器发起打开/分享请求时，以半透明弹窗形式呈现你绑定的应用与系统原生候选应用。
  - 支持弹窗内即时添加新应用并永久记住规则。
  - 支持开启「自动直达首选应用」，命中规则时自动跳过弹窗直接跳转。
- **智能兼容与强转引擎 (`IntentEngine`)**
  - 支持**强制伪装 MIME 类型**（例如将 `.md` / `.log` / `.conf` 伪装为 `text/plain` 交给任意文本编辑器打开）。
  - 支持**转发动作转换**（`ACTION_VIEW` ↔ `ACTION_SEND` ↔ `ACTION_EDIT` / 直接启动），并自动附带 `ClipData` 与 `FLAG_GRANT_READ_URI_PERMISSION`。
- **可独立开关的系统入口**
  - 通过 `PackageManager.setComponentEnabledSetting` 实时开关 4 个 `<activity-alias>`（文件打开、网页链接、系统分享、文件编辑）。
- **零敏感权限设计**
  - 无需 `QUERY_ALL_PACKAGES`、无需存储权限、无需悬浮窗权限、无需无障碍服务。
  - 使用精准 `<queries>` 与 `LauncherApps` 扫描应用，使用零权限 SAF (`OpenDocument`) 进行本地文件测试。

## 技术栈

- **语言与界面**：Kotlin、Jetpack Compose、Material 3（自适应手机与平板导航）
- **架构与持久化**：MVVM + Repository + Room (KSP) + Kotlin Coroutines & Flow
- **最低系统版本**：Android 7.0 (API 24) / Target SDK 36

## 本地构建

```bash
# 克隆仓库后直接构建 Debug APK
./gradlew :app:assembleDebug

# 运行本地单元测试
./gradlew :app:testDebugUnitTest
```

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。
