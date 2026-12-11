# 任意打开 (AnyOpen)

一款基于 Kotlin + Jetpack Compose 构建的 Android 系统级「打开方式」自定义路由工具，可将手机上**任何已安装应用**（或应用内部的指定导出 Activity）添加到**任意文件扩展名、MIME 类型、网页链接协议与系统分享菜单**中。

## 核心特性

- **双向自由绑定**
  - 按「打开方式」管理：预设常见文本/代码、图片、视频、音频、PDF/办公文档、压缩包、HTTP/HTTPS 链接、系统分享与万能兜底规则，也支持随时新建自定义扩展名、域名、协议或 MIME 规则。
  - 按「应用库」反选：浏览本机所有桌面应用与系统应用，一键勾选将其加入任意一个或多个打开方式；支持展开指定应用内部导出的 Activity，也支持手动输入包名。
  - 应用库的「添加到打开方式」面板在旋转屏幕或进程重建后保留当前应用，可继续勾选多个规则。
  - 绑定面板支持按规则名、匹配内容或分类搜索，也可只看该应用已加入的规则；停用规则会标注「已停用」，避免绑定后误以为立即生效。
  - 规则列表可筛出「未绑定应用」的打开方式，与分类、搜索、只看已停用叠加，快速完成应用绑定。
  - 规则详情支持上移/下移目标应用；首选目标固定置顶，新增目标总是追加到末尾。
  - 规则详情可一键复制整条规则（含目标应用、单目标 MIME/转发覆盖与首选顺序）；副本默认停用，并自动命名为「原名 副本」避免重名。
  - 规则详情显示命中总数与最近 3 次记录（内容、目标应用与时间），超过 3 条时可「查看全部」展开完整列表；每条记录均可复制原始 URI 或再次选择应用打开，便于确认规则是否按预期工作。
  - 移除目标应用前会确认，并提示该目标的单独 MIME/转发配置与首选状态将一并清除。
- **重复匹配提示**
  - 新建或编辑规则时，若同分类下已存在相同匹配内容（忽略大小写、分隔符、顺序与扩展名前导点），编辑器会提示已有规则名称，避免误建重复路由。
- **规则编辑草稿保留**
  - 新建或编辑规则时，名称、匹配维度、匹配内容与转发选项在旋转屏幕或进程重建后保留；从应用库或历史详情预填的目标应用在保存后仍会自动加入。
- **弹层状态保留**
  - 规则详情的添加应用选择器、删除确认、目标移除确认与「单独配置转发参数」面板在旋转屏幕或进程重建后保留。
  - 选择器的搜索词、系统应用开关、Activity 展开与手动输入的包名/Activity 会一起恢复；目标专属 MIME 与转发方式的未保存草稿也不会丢失。
  - 规则列表「添加应用」选择器与「接管与测试」的清空历史/恢复预设确认弹窗同样会保留。
- **匹配模式校验**
  - 新建或编辑规则时，匹配内容下方提供当前分类的常用示例芯片（如 md、image/*、https），点击即可追加，重复 token 会自动忽略。
  - MIME 与系统分享规则缺少 `type/subtype`（如只填 `image`）时，编辑器会内联提示无法匹配的 token。
  - 扩展名规则只匹配最后一个 `.` 后的片段，`tar.gz`、含标点或超长 token 会提示无法命中，避免保存后静默失效。
  - 规则列表会为可能永远无法命中的 MIME、系统分享或扩展名模式标注「匹配模式可能无效」，导入或历史遗留的配置问题一眼可见。
- **规则启用/停用**
  - 规则列表卡片右侧与规则详情均可一键启停；停用后保留全部配置但不参与匹配，列表显示「已停用」标识，可随时恢复。
  - 规则列表可切换「只看已停用」，快速找到当前不生效的规则。
- **规则备份与迁移**
  - 「接管与测试」页可将全部打开方式、目标应用配置与接管入口开关导出为 JSON；导入前会先预览可导入、重复与无效条目数量以及将恢复的接管入口，确认后才写入。
  - 导入会以自定义规则追加，保留目标顺序与首选标记，恢复接管入口开关，完全相同规则自动跳过，且不会覆盖现有规则。
  - 导入结果会分别提示新增、重复与无效条目的数量，损坏条目不会中断整份备份。
- **内置预设恢复**
  - 可一键补回被删除的内置预设规则；现有规则、已绑定应用与停用状态不会被覆盖。
- **规则列表即时搜索**
  - 按规则名、扩展名/MIME/协议内容、分类标签或已绑定应用名过滤，多个关键词需同时命中。
- **规则列表排序**
  - 支持默认顺序、按最近使用、按名称与按分类排序；最近使用取自历史记录里命中的规则，未使用过的规则保持原顺序，中文名称按拼音排序，分类内再按名称排序。
  - 命中过的规则卡片会显示「最近使用 · 3 小时前」式提示并每分钟刷新；旧版历史记录在规则名唯一时也会计入，规则改名后仍按 ID 归属。
  - 按分类排序时显示「文件扩展名 / MIME 类型 / 网页与协议 / 系统分享」分组标题与每组条数。
  - 排序与分类筛选、搜索、停用筛选叠加生效，选择在旋转屏幕或进程重建后保留。
- **打开历史快捷操作**
  - 「接管与测试」页的历史记录可一键复制原始 URI；网页链接与 `magnet:`、`tel:` 等协议可再次通过选择器打开。
  - 点按历史条目可查看完整 URI 与来源信息，并可删除单条记录；旋转屏幕或进程重建后详情会自动恢复到同一条。
  - 历史详情可「以此记录新建规则」：网页自动取域名、自定义协议取 scheme、文件取扩展名或 MIME、分享取 MIME，并把当时打开的应用一并加为目标。
  - 历史详情可直接跳转到命中的规则：记录命中规则 ID，两规则重名或规则改名后也不会跳错；旧记录仅在名称唯一时提供入口。
- **历史记录即时搜索**
  - 「接管与测试」页可按名称、原始 URI、目标应用或命中规则过滤历史记录，多个关键词需同时命中。
- **历史记录按日期分组**
  - 历史列表按「今天 / 昨天 / 具体日期」分段展示，标题显示该段条数，跨午夜会自动刷新分组；更早的记录按自然日拆开，跨年日期会带上年份。
  - 点击日期标题可折叠或展开当天记录；折叠状态按日期保存，跨午夜标签变化后仍对应同一天。
  - 顶部支持「全部折叠 / 全部展开」；搜索时所有分组会临时展开，命中记录不会被折叠标题藏住，清空搜索后恢复原来的折叠状态。
- **清空历史二次确认**
  - 「清空」会先弹出确认并显示将删除的总条数（搜索中还会显示当前命中数），避免误删全部记录。
  - 搜索中可改为只删除当前命中的记录，其余历史保留；删除后自动清空搜索词并回到完整列表。
- **半透明底部弹窗路由器 (`OpenRouterActivity`)**
  - 当外部文件管理器、聊天软件或浏览器发起打开/分享请求时，以半透明弹窗形式呈现你绑定的应用与系统原生候选应用。
  - 旋转屏幕或进程重建后，已选的 MIME 强转、分享模式、添加应用面板与「永久记住」开关都会保留，不必重新选择。
  - 命中规则的应用会显示匹配原因（域名、协议、扩展名、MIME 或系统分享），置顶逻辑一目了然。
  - 支持弹窗内即时添加新应用并永久记住规则。
  - 支持开启「自动直达首选应用」，命中规则时自动跳过弹窗直接跳转。
  - 开启「自动直达」但尚未绑定应用时，编辑器与规则列表会提示「直达待绑定」，绑定首选应用后自动生效。
- **智能兼容与强转引擎 (`IntentEngine`)**
  - 支持**强制伪装 MIME 类型**（例如将 `.md` / `.log` / `.conf` 伪装为 `text/plain` 交给任意文本编辑器打开）。
  - 支持**转发动作转换**（`ACTION_VIEW` ↔ `ACTION_SEND` ↔ `ACTION_EDIT` / 直接启动），并自动附带 `ClipData` 与 `FLAG_GRANT_READ_URI_PERMISSION`。
- **可独立开关的系统入口**
  - 通过 `PackageManager.setComponentEnabledSetting` 实时开关 4 个 `<activity-alias>`（文件打开、网页链接、系统分享、文件编辑）。
- **零敏感权限设计**
  - 无需 `QUERY_ALL_PACKAGES`、无需存储权限、无需悬浮窗权限、无需无障碍服务。
  - 使用精准 `<queries>` 与 `LauncherApps` 扫描应用，使用零权限 SAF (`OpenDocument`) 进行本地文件测试。

- **外观模式**
  - 「接管与测试」页可切换「跟随系统 / 浅色 / 深色」三种外观；手动选择会持久保存，重启应用或进程重建后仍然生效。
  - 切换后状态栏与导航栏图标会自动反色，保证深色背景下的时间、电量与手势提示清晰可见。

- **构建版本号**
  - 版本名采用 `1.0.MMDDHHMM`（构建时间），「接管与测试」页底部显示当前版本；发布时可用 `-PversionStamp=MMDDHHMM` 固定。
  - versionCode 由年份尾数与时间戳组成，跨年后仍保持递增，避免覆盖安装被判定为降级。

## 技术栈

- **语言与界面**：Kotlin、Jetpack Compose、Material 3（自适应手机与平板导航）
- **架构与持久化**：MVVM + Repository + Room (KSP) + Kotlin Coroutines & Flow
- **最低系统版本**：Android 7.0 (API 24) / Target SDK 36

## 项目结构

```
app/src/main/java/com/rt334/anyopen/
├── AnyOpenApplication.kt        # 进程级依赖与 applicationScope
├── MainActivity.kt              # Compose 导航（打开方式 / 应用库 / 接管与测试）
├── OpenRouterActivity.kt        # 半透明打开方式选择器
├── data/
│   ├── local/                   # Room 数据库、DAO、预设播种标记
│   ├── model/                   # 规则、规则目标、打开历史实体
│   └── repository/              # 规则/历史读写与展示排序
├── engine/
│   ├── AutoLaunchPolicy.kt      # 重建后不重复自动直达的纯策略
│   ├── ForwardPermissions.kt    # 按转发动作收敛 URI 读写权限
│   ├── InstalledAppScanner.kt   # 应用、图标、导出 Activity 扫描（缓存按包失效）
│   ├── IntentEngine.kt          # Intent 解析、规则打分、分级转发
│   ├── SystemAliasManager.kt    # 4 个系统入口 alias 开关
│   └── TestIntentSamples.kt     # 规则自测台的 URI/MIME 样例构造
└── ui/
    ├── components/              # 应用选择器、规则编辑器等共享组件
    ├── screens/                 # 打开方式 / 应用库 / 规则详情 / 系统设置
    ├── theme/                   # Material 3 主题、字体、配色
    └── viewmodel/               # 状态、扫描节流与业务操作
app/src/test/java/com/rt334/anyopen/
├── RuleSampleFileProviderTest.kt             # 规则样例 content:// provider 验证
├── data/repository/AnyOpenRepositoryTest.kt  # 预设种子 / 展示排序 / 并发回归测试
├── engine/AutoLaunchPolicyTest.kt            # 自动直达重建回归测试
├── engine/ForwardPermissionsTest.kt          # URI 权限范围回归测试
├── engine/InstalledAppScannerTest.kt         # 应用扫描与导出 Activity 回归测试
├── engine/IntentEngineTest.kt                # 规则匹配 / Intent 解析的 Robolectric 测试
├── engine/SystemAliasManagerTest.kt          # 系统 alias 契约与开关测试
├── engine/TestIntentSamplesTest.kt           # 自测台 URL/协议/MIME 样例测试
├── testing/TestFixtures.kt                   # 共享测试夹具
├── ui/RuleQueryFilterTest.kt                 # 规则列表搜索过滤测试
└── ui/viewmodel/AnyOpenViewModelTest.kt      # 应用扫描缓存与失败重试测试
```

## 本地构建

前置条件：JDK 17+、Android SDK Platform 36.1。

```bash
# Debug APK（使用标准 Android debug keystore，开箱即可构建）
./gradlew :app:assembleDebug

# 运行本地单元测试
./gradlew :app:testDebugUnitTest
```

Release 构建使用独立发布密钥，keystore 保存在仓库外（例如
`~/.config/anyopen/release-upload.jks`），alias 固定为 `upload`；密钥与密码都不入库：

```bash
export KEYSTORE_PATH=/path/to/release-upload.jks
export STORE_PASSWORD=...
export KEY_PASSWORD=...
./gradlew :app:assembleRelease
```

换用新密钥后 Android 会视为不同应用，安装新包前需先卸载旧签名的版本。

Release 默认开启 R8 代码与资源收缩，产物约 1.7MB；Room 中持久化的枚举名
（`MatchCategory`、`ForwardActionMode`）通过 `proguard-rules.pro` 的 keep 规则保持稳定。

## 持续集成

`.github/workflows/android.yml` 在 push 与 PR 时运行单元测试、lint 和 Debug 构建，
失败时上传测试与 lint 报告。

## 开发与修复规范

修复提交流程（引入 commit、开发文档、断言/测试/夹具）与历史修复记录见
[docs/development.md](docs/development.md)。

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。
