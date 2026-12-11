# 开发与修复规范

## 修复提交要求

每个修复缺陷的提交必须同时满足以下三点，缺一不可：

1. **写明引入 commit**
   提交信息必须包含 trailer，格式如下：

   ```
   fix(scope): 修复内容

   Introduced-by: 1be7351 (feat(ui): add core theme, typography, and initial app configuration)
   ```

   引入 commit 用 `git log -S` 或 `git blame` 定位，而不是凭印象填写。

2. **更新修复记录**
   在本文档的「修复记录」表中新增一行：问题、引入 commit、修复 commit、回归覆盖。

3. **补充断言 / 测试 / 夹具**
   - 能在 JVM / Robolectric 层验证的，必须补回归测试；
   - 测试数据优先复用 `app/src/test/java/com/rt334/anyopen/testing/TestFixtures.kt` 中的夹具，避免复制粘贴；
   - 只能在设备上验证的（Activity 生命周期、系统弹窗、桌面图标等），在表中写清手工步骤，并说明为什么不能自动化。

## 定位引入 commit

```bash
# 按代码特征查找最早出现的提交
git log -S 'autoLaunch' --oneline -- app/src/main/java/com/rt334/anyopen/OpenRouterActivity.kt

# 按行追溯
git blame -L 210,230 -- app/src/main/java/com/rt334/anyopen/engine/IntentEngine.kt
```

## 修复记录

| # | 问题 | 引入 commit | 修复 commit | 回归覆盖 |
|---|------|-------------|-------------|----------|
| 1 | 自动直达失败后停留在加载态，未回退到选择器 | 1be7351 | ed75339 | 手工：把规则默认目标改成不可调起的包名后打开文件，应显示选择器（Activity 控制流，未做 UI 自动化） |
| 2 | 第二次打开/分享复用旧 Intent，界面不刷新 | 1be7351 | ed75339 | 手工：连续从两个应用分享不同文件，第二次应显示新内容（依赖 onNewIntent 生命周期） |
| 3 | Activity 重建（旋转/进程恢复）后重复自动直达 | 1be7351 | b67851b | `AutoLaunchPolicyTest`（6 例，含 recreation 回归） |
| 4 | 目标级 MIME 无法区分「继承 / 保持原类型 / 指定值」 | 1be7351 | ed75339 | `AnyOpenRepositoryTest.target mime override distinguishes inherit and keep original` |
| 5 | 目标级转发模式无法显式「保持原方式」 | 1be7351 | ed75339 | `AnyOpenRepositoryTest.target forward mode can explicitly keep original` |
| 6 | 仅通过 ClipData 传递的多文件分享/文本丢失 | 1be7351 | ed75339 | `IntentEngineTest.parse send multiple falls back to all clip data uris`、`parse send text falls back to clip data text` |
| 7 | 主线程解析 Intent/ContentResolver 导致首屏卡顿 | 1be7351 | ed75339 | 手工：从响应慢的 provider 分享文件，应先显示加载态而非黑屏（时序行为） |
| 8 | 预设种子的「先查后插」存在并发竞态 | 1be7351 | ed75339 | `AnyOpenRepositoryTest.concurrent seeding still inserts a single preset set` |
| 9 | 自定义规则排序错误 | 1be7351 | ed75339 | `AnyOpenRepositoryTest.custom rules are newest first and stay before presets` |
| 10 | 扫描失败仍写入缓存时间戳，导致无法立即重试 | 1be7351 | ed75339 | `AnyOpenViewModelTest.failed scan does not start the cache window` |
| 11 | 扫描成功结果未缓存，频繁触发全量扫描 | 1be7351 | ed75339 | `AnyOpenViewModelTest.successful scan is reused inside the ttl` |
| 12 | 转发失败仍记录打开历史 | 1be7351 | ed75339 | 手工：给规则配置已卸载应用，失败后历史不应新增（依赖 Activity 生命周期） |
| 13 | VIEW/SEND 也授予写 URI 权限，权限过宽 | 1be7351 | ed75339 | `ForwardPermissionsTest`（仅 EDIT 授予写权限） |
| 14 | 多文件转发在 FORCE_SEND 或降级为 SEND 时只保留第一个附件 | 1be7351 | bb33e51 | `IntentEngineTest.force send keeps every attachment of a multi share`、`send with several uris upgrades to send multiple` |
| 15 | 分享文件且无正文时把 `content://` URI 当作 `EXTRA_TEXT` 发送 | 1be7351 | bb33e51 | `IntentEngineTest.send without text does not put the uri into extra text` |
| 16 | 规则自测台的扩展名/MIME 样例使用 `file://` 假路径，Android 7+ 转发时抛 `FileUriExposedException` | 1be7351 | bc5b8f3 | `RuleSampleFileProviderTest`；手工：扩展名/MIME 规则点「测试弹窗」应弹出选择器且目标应用能读到缓存样例 |
| 17 | 自定义协议输入与规则样例被强制拼成 `https://`，`magnet`/`tel` 规则永远测不中 | 1be7351 | bc5b8f3 | `TestIntentSamplesTest`（4 例：输入归一化、协议样例、MIME 扩展名） |
| 18 | 删除全部规则后，预设会在下次启动或打开文件时重新种入 | 1be7351 | ccd14ea | `AnyOpenRepositoryTest.deleting every rule does not resurrect presets` |
| 19 | 停用导入的规则后再次导入同一备份，会追加一份启用状态的副本 | 307def8 | 1b5e9fd | `AnyOpenRepositoryTest.importing the same backup after disabling a rule is still skipped`、`a disabled backup does not duplicate an enabled existing rule` |
| 20 | 应用库展开按钮的无障碍文案仍写作「活动」，与界面其余「Activity 入口」不一致 | 1be7351 | 00aa10b | 手工：开启 TalkBack 或查看语义树，展开按钮应读作「展开指定 Activity 入口」（纯文案，无逻辑分支可断言） |
| 21 | 「接管与测试」的测试按钮与输入框描边、高度不一致，按钮比输入框短一截 | 1be7351 | d1397c9 | 手工：进入接管与测试，两组输入框右侧图标按钮应与输入框描边严格对齐（Compose 布局几何，未做 UI 自动化） |
| 22 | 应用内图标与桌面表现不一致：自适应图标按 108dp 全幅绘制，桌面只显示中央 72dp，应用内偏小；启动图标前景底色与背景不一致出现浅色方块，单色图标字形偏大 | 1be7351 | dc65228 | 手工：桌面与应用库对比同一自适应应用图标，字形占比应一致；Android 13+ 开启主题图标后单色字形应与彩色同比例；桌面图标不应出现比背景更浅的方块 |
| 23 | 启用「只看已停用」后，若停用规则被全部重新启用，筛选项隐藏但筛选仍生效，列表保持空白且无法退出 | 1be7351 | 3744dc8 | 手工：开启「只看已停用」，在规则详情启用最后一条停用规则后返回列表，筛选项应仍然可见并可点击关闭（Compose 条件渲染，未做 UI 自动化） |
| 24 | 应用库的搜索与筛选没有结果计数，空结果没有重置入口；搜索词、分类筛选、历史搜索与测试输入在旋转屏幕或切换标签后丢失 | 1be7351 | 3744dc8 | `AppLibrarySummaryTest`（9 例）；手工：筛选应用后旋转屏幕、切到规则页再返回，搜索词与筛选项应保留 |
| 25 | 应用库与选择器按小写字符串排序，中文应用名落在 Unicode 码点顺序，与桌面启动器的拼音顺序不一致 | 1be7351 | 909b7b5 | `AppLabelOrderTest`（4 例：拼音、英文大小写、大小写等价、用户/系统分组）；手工：对比桌面应用抽屉与应用库，常见中文应用顺序应一致 |
| 26 | 历史记录的搜索框带浮动标签、缺少前置图标，圆角与清空按钮尺寸也和规则/应用库不一致；无匹配结果时只有一句提示，没有清空入口 | 1be7351 | c51af3a | 手工：对比三处搜索框，应为同一构图；输入无匹配关键词后应显示查询词并可一键清空（纯 UI，无逻辑分支可断言） |
| 27 | 规则备份只包含打开方式与目标应用，换机或恢复后四个系统接管入口仍需手动重设 | 14277d0 | fd164f3 | `RuleBackupTest`（别名往返、旧备份兼容、非布尔值忽略、无别名不写字段）与 `BackupImportSummaryTest`（恢复数量拼接）；手工：导出备份后关闭一个入口，再导入同一备份，入口应恢复 |
| 28 | 新建/编辑规则的草稿在旋转屏幕或进程重建后丢失；从应用库或历史详情预填的「保存后自动添加目标」也会失效 | 1be7351 | f8024ac | `RuleEditorSeedTest`（5 例）；手工：新建规则输入名称与匹配内容后旋转，内容与所选分类应保留；从历史详情新建规则后旋转再保存，目标应用仍应加入 |
| 29 | 旋转屏幕或进程重建后，打开的历史详情与应用库的「添加到打开方式」面板会关闭，需要重新查找记录或应用 | 1be7351 | 2d42243 | 手工：打开一条历史记录详情后旋转，详情应恢复同一条；在应用库打开任一应用的分配面板后旋转，面板应仍显示该应用（纯 UI 状态，无逻辑分支可断言） |
| 30 | 规则详情的添加应用选择器、删除/目标移除确认与「单独配置转发参数」在旋转屏幕或进程重建后关闭；选择器搜索、系统应用开关、Activity 展开与手输包名，以及目标 MIME/转发草稿也会丢失 | 1be7351 | 26b67e4 | 手工：打开添加应用选择器输入搜索词并展开一个 Activity 后旋转，内容应保留；打开目标参数面板修改 MIME/转发方式后旋转，未保存草稿应保留（纯 UI 状态，无逻辑分支可断言） |
| 31 | 系统打开弹窗已选的 MIME 强转、分享模式、添加应用面板与「永久记住」开关在旋转屏幕或进程重建后丢失；重建后 `LaunchedEffect` 还会主动清空已选参数 | 1be7351 | d1e6acc | `RouterRequestIdentityTest`（5 例：同一请求、不同 URI、不同动作、多附件顺序、分享文本）；手工：选择 MIME 强转并打开添加应用面板后旋转，选择与面板状态应保留 |
| 32 | 规则列表卡片的「添加应用」选择器在旋转屏幕或进程重建后关闭；「接管与测试」的清空历史/恢复预设确认弹窗也会关闭 | 1be7351 | f57c936 | 手工：在规则列表点「添加应用」打开选择器后旋转，选择器应仍显示该规则；打开清空历史或恢复预设确认后旋转，确认弹窗应保留（纯 UI 状态，无逻辑分支可断言） |
| 33 | 历史日期分组折叠后，搜索命中的记录仍藏在折叠的日期标题下，只看到「日期 (N)」而看不到结果 | 9f3a9be | 4493b86 | `HistoryFoldStateTest`（13 例：搜索强制展开、保留原折叠、批量切换）；手工：折叠全部日期后搜索，命中条目应直接可见，清空搜索后恢复折叠 |
| 34 | 历史日期筛选生效时，已折叠的日期分组不会临时展开，命中记录仍藏在日期标题下，只看到「今天 (N)」而看不到结果 | 6337095 | 96b4985 | `HistoryFilterFoldUiTest`（Robolectric Compose：折叠全部后选「今天」应直接看到当天记录，清空筛选后恢复折叠）；`HistoryFoldStateTest` 13 例（筛选统一强制展开，不再只认搜索） |
| 35 | 搜索词与日期筛选叠加且无结果时，空态只提示「没有匹配『关键词』」，会让用户误以为关键词在全量历史中也不存在；日期筛选下的批量删除按钮仍写「只删命中」 | 6337095 | 98ba235 | `HistoryDateFilterTest` 8 例（日期范围+关键词的空态断言）、`HistoryClearPromptTest` 7 例（按钮文案改为「只删当前显示」）；手工：搜索一个只存在于「近 30 天」的词后切到「今天」，空态应写成「『今天』没有匹配『词』的历史记录」 |
| 36 | 日期筛选只有下界，「今天 / 近 7 天 / 近 30 天」会把未来日期的记录也算进窗口，与日期分组标签不一致 | 6337095 | f0bb713 | `HistoryDateFilterTest` 9 例（新增未来日期排除；当天稍晚于当前时刻的记录仍保留） |
| 37 | 系统分享弹窗里「永久记住」新建的规则一律写入 `ACTION_VIEW`（MIME 分支为 `ANY`），分享的文件下次再分享时无法命中，还会反复新建重复规则；编辑器从「系统分享」切到其他分类后，隐藏的来源动作仍是 `ACTION_SEND`，规则只收分享、不再匹配普通打开 | 1be7351 | c8fe2e3 | `RuleSourceActionTest`（10 例：新建与切换分类、保存归一化、请求动作映射、引擎命中与不命中）；`RuleEditorSourceActionUiTest`（3 例，Robolectric Compose：切离分享、分享种子、修复旧规则）；手工：分享一个 zip 并勾选「永久记住」，再次分享同一文件应直接出现上次应用且不新增重复规则 |
| 38 | 「外观模式」只作用于主界面，系统分享/打开选择器作为独立 Activity 始终跟随系统深浅色；系统开着深色而应用内选「浅色」时，选择器仍是深色，状态栏图标与弹窗配色不一致 | 78759ba | 03438fd | `RouterThemeModeTest`（2 例，Robolectric：强制深色时状态栏图标按深色模式反色、强制浅色时保持浅色）；手工：系统开深色，应用内选「浅色」后从文件管理器打开文件，选择器应为浅色 |
| 39 | 历史记录搜索只匹配记录里保存的旧规则名，规则改名后按新名称搜不到旧记录，与详情跳转按 ID 解析当前名称的行为不一致 | 27559c0 | f4fb53c | `HistoryQueryFilterTest`（10 例，新增改名后按新名称命中、旧名称仍可搜、映射不串到其他记录）；手工：打开一次文件后把命中规则改名，在「接管与测试」按新名称搜索应仍能看到该记录 |
| 40 | 备份导入预览用 `remember` 保存待确认状态，旋转屏幕或进程重建后预览弹窗直接消失，用户只能重新选择备份文件 | 2dd4aa4 | 8bf6588 | `PendingImportSaverTest`（4 例：正常预览往返、空状态、坏 payload、保存形状不符）；手工：选择备份文件弹出预览后旋转屏幕，预览条数与确认/取消按钮应保留 |
| 41 | 历史记录搜索与「查看命中规则」已按 ID 解析改名后的规则，但列表副标题和详情里的「命中规则」仍显示记录当时的旧名称，按新名称搜到后看到的却是旧名 | 47245ac | 0e06d95 | `HistoryRuleResolverTest`（9 例，新增改名后显示当前名称、规则删除后回退旧名、旧记录保持旧名）；手工：打开一次文件后重命名命中规则，历史列表与详情应显示新名称，点「查看命中规则」进入的规则标题一致 |

## 加固与优化记录

| 改动 | commit | 说明 |
|------|--------|------|
| 主题图标单色层 | f5a04b1 | 适配 Android 13+ 主题图标 |
| legacy 图标安全留白/圆形裁切 | 28e03e2 | 避免桌面遮罩裁切图形 |
| 装饰图转 WebP | 43dbe74 | Release APK 减小约 1MB |
| 包名清理 | 8e8459e | `com.aistudio.anyopen.kxrmtq` → `com.rt334.anyopen` |
| R8 代码/资源收缩 | c36a61c | 枚举名 keep 规则见 `app/proguard-rules.pro`；Release APK 约 1.7MB |
| Gradle wrapper 升级 | d26dd98 | 9.3.1 → 9.9.3，消除 CI 的过时注解 |
| 命名空间迁移 | d07315a | 源码与测试包由 `com.example` 迁移为 `com.rt334.anyopen`（applicationId 不变） |
| GitHub Actions CI | cd6c45e..9f62d3f | 单测、lint、Debug 构建 |
| 应用扫描批量加载 Activity | 6cb89ac | `getInstalledPackages` 一次 IPC 取代逐包查询；`InstalledAppScannerTest` 覆盖导出 Activity |
| 历史记录有界化 | 447a43f | 每次写入后仅保留最新 200 条；`AnyOpenRepositoryTest.history keeps only the newest entries` |
| 默认目标切换事务化 | 447a43f | `moveDefaultTarget` 原子清空并设置；`AnyOpenRepositoryTest.default target toggle leaves exactly one default` |
| 应用图标与标签缓存可失效 | 74b8a43 | 监听 `PACKAGE_*` 与 `LOCALE_CHANGED`，按包或全量清理缓存；`InstalledAppScannerTest.invalidate cache refreshes a renamed app label` |
| 规则列表即时搜索 | 98768e5 | 按规则名、匹配内容、分类/转发方式标签与已绑定应用（含应用名）过滤，多关键词需同时命中；`RuleQueryFilterTest` 覆盖空白查询、大小写、目标匹配与 AND 语义 |
| 选择器标签预取 | 1235c48 | 命中规则的固定目标应用名在 IO 线程批量解析，组合期不再触发 `PackageManager` IPC |
| CI 缓存 Robolectric SDK | b457ec5 | 缓存 `~/.m2` 下的 `android-all-instrumented`，避免运行时下载抖动造成假红 |
| 应用扫描失败提示 | 21eea51 | 应用库在扫描失败时显示横幅并可一键重试；`AnyOpenViewModelTest` 覆盖错误标志与重试清除 |
| 规则详情标签预取 | 9a8d7d4 | 详情页缺失的目标标签在 IO 线程解析；选择器点击回调不再兜底查询 `PackageManager` |
| 目标顺序调整 | 20177a2 | 规则详情支持上移/下移非首选目标；默认目标固定置顶，新增目标追加到末尾，`AnyOpenRepositoryTest` 覆盖重排、边界与追加 |
| 规则备份与迁移 | 14277d0 | 「接管与测试」支持导出全部规则为 JSON 并导入追加；导入始终生成自定义规则、保留目标顺序与首选标记，`RuleBackupCodec` 容错未知枚举与坏条目，`RuleBackupTest`、`AnyOpenRepositoryTest` 覆盖往返与重复导入 |
| 规则启用/停用 | fdc16b9 | 数据库版本升至 v2，迁移仅为 `open_rules` 增加 `enabled INTEGER NOT NULL DEFAULT 1`；停用规则不参与匹配，列表显示「已停用」，备份导入导出保留开关状态，`AnyOpenDatabaseMigrationTest` 验证 v1→v2 与重开后的停用状态 |
| 规则导入去重 | 307def8 | 导入前用内容指纹（规则名、分类、匹配内容、转发方式、自动直达、图标、目标顺序与首选标记；本地启用状态不参与）比对现有规则，完全相同则跳过；Toast 反馈导入/跳过数量，同一备份重复导入幂等，`AnyOpenRepositoryTest` 覆盖同备份、停用后重导、同现有规则与内容差异场景 |
| 历史记录快捷操作 | 75b05a2 | 历史条目可一键复制原始 URI；网页链接与 `magnet:`、`tel:` 等协议可再次经选择器打开；纯文本分享不提供复制/重开，`HistoryEntryActionsTest` 覆盖 URI 识别与协议白名单 |
| 历史记录即时搜索 | 27559c0 | 按名称、原始 URI、来源动作、MIME、目标应用名/包名与命中规则过滤，多关键词需同时命中；查询时标题显示命中数/总数，空结果有提示；`HistoryQueryFilterTest` 覆盖空白查询、URI/动作/目标/规则匹配与 AND 语义 |
| 历史记录单条删除 | 753ff48 | 点按历史条目查看完整 URI、来源动作、MIME、目标应用与命中规则，并可删除当前记录；`AnyOpenRepositoryTest` 覆盖删除后其余记录保留 |
| 规则重复匹配提示 | 45927ac | 新建或编辑规则时，同分类下匹配内容相同（忽略大小写、分隔符与顺序）会内联提示已有规则名称；`RuleConflictDetectorTest` 覆盖相同匹配、顺序/大小写归一、跨分类与编辑排除 |
| 匹配模式解析统一 | 36ce7a6 | 匹配引擎、重复检测与规则测试台共用 `MatchPatternTokens`（小写、按分隔符拆分、去空项与扩展名前导点），避免三处逻辑漂移；`MatchPatternTokensTest` 覆盖拆分/归一/URL/空输入，重复检测补充 `.md` 与 `md` 等价用例 |
| 历史记录按日期分组 | 55aacb7 | 历史列表按「今天 / 昨天 / 更早」分段展示（Calendar 实现，兼容 minSdk 24）；`HistoryDateGroupingTest` 覆盖跨日归类、同日合并、零点边界与跨年 |
| MIME 规则校验 | 024c4c8 | MIME 分类下缺少 `type/subtype` 的 token（如裸写 `image`）在编辑器中内联提示，避免保存后静默失效；`RulePatternValidationTest` 覆盖合法通配、混合列表、大小写归一、空输入与裸类型 |
| 历史清空二次确认 | f72f285 | 「清空」改为先弹确认；提示显示将删除的总条数，搜索中额外显示当前命中数，确认后重置搜索词并清空全部历史；`HistoryClearPromptTest` 覆盖无搜索、部分命中、全部命中、单条与脏输入 |
| 分享/扩展名模式校验 | 6af8fd2 | 系统分享规则与 MIME 规则共用 token 校验；扩展名规则按最后一个 `.` 后的片段匹配，复合后缀（`tar.gz`）、含标点或超过 10 位的 token 会内联提示；`RulePatternValidationTest` 增至 10 例 |
| 规则停用筛选 | f4c7440 | 规则列表新增「只看已停用」开关，与分类筛选和关键词搜索叠加；停用规则仍默认可见，空态给出停用引导；`RuleVisibilityFilterTest` 覆盖开/关、顺序保持、无停用规则与空输入 |
| 导入结果分类提示 | ac69a46 | 备份解码新增无效条目计数；导入 Toast 区分新增、重复与无效数量，全部条目损坏时明确提示；`RuleBackupTest` 增至 6 例，`BackupImportSummaryTest` 覆盖无跳过、仅重复、仅无效、混合与零导入 |
| 目标移除确认 | 431f96b | 移除目标应用前弹确认；文案区分首选目标与单独 MIME/转发覆盖，明确规则与其他目标不受影响；`TargetRemovalPromptTest` 覆盖普通、自定义、首选、组合与空标签回退 |
| 历史分组打磨 | 0fcde32 | 分组标题显示条数（如「今天 (3)」）；界面每分钟刷新时钟，跨午夜后自动重算今天/昨天；`HistoryDateGroupingTest` 增至 7 例 |
| 预设规则恢复 | 4003bf8 | 「接管与测试」可补回被删除的内置预设规则；按名称匹配，保留现有规则、目标应用与停用状态，仅规范化预设展示顺序；`AnyOpenRepositoryTest` 覆盖部分删除、目标/停用保留、重复恢复幂等与自定义规则不受影响 |
| 规则列表标记无效模式 | b433c30 | MIME、系统分享与扩展名规则若包含永远无法命中的 token，列表卡片直接显示「匹配模式可能无效」；`RulePatternValidation.isPatternUnmatchable` 统一分类判据，`RulePatternValidationTest` 增至 13 例 |
| 规则一键复制 | ae9e515 | 规则详情可复制整条规则：保留目标应用、排序、首选标记与目标级 MIME/转发覆盖；副本固定为自定义且默认停用，命名为「原名 副本」（重名时递增编号）；`RuleCopyNamingTest` 与 `AnyOpenRepositoryTest` 覆盖命名、覆盖复制与重复复制 |
| 应用改名即时刷新 | cc4f766 | 包变更/语言切换清空扫描缓存时同步推进缓存代际；ViewModel 在 30s TTL 内检测到代际变化也会重扫，应用或 Activity 改名、更新后无需等待或手动刷新；`AnyOpenViewModelTest` 覆盖缓存失效后的立即重扫 |
| 历史记录生成规则 | 7c1e541 | 历史详情新增「以此记录新建规则」：网页取域名（去 userinfo 与端口）、自定义协议取 scheme、文件取扩展名或 MIME、分享取 MIME；保存后自动把当时打开的应用加为首个目标；无法推断匹配内容时隐藏入口；`HistoryRuleDraftTest` 覆盖 11 个场景 |
| 历史与规则互链 | 40d9017 | 历史详情在命中规则仍存在时可一键跳转规则详情；规则详情新增「最近命中」，按规则名展示最近 3 次成功打开记录（内容、目标应用与时间）；`RuleHistoryHitsTest` 覆盖规则过滤、时间倒序、条数上限与空输入 |
| 选择器命中原因 | ea48f6d | 打开方式选择器在置顶应用副标题与顶部命中摘要中展示匹配原因（匹配域名、匹配协议、匹配扩展名、匹配类型或匹配系统分享）；`IntentEngineTest` 新增 1 例覆盖各类来源文案 |
| 历史命中规则按 ID 关联 | 47245ac | 数据库版本升至 v3，迁移仅为 `open_history` 增加 `matchedRuleId INTEGER NOT NULL DEFAULT 0`；历史详情跳转与规则详情「最近命中」优先按 ID，规则重名或改名后不再跳错或串记录，旧记录按名称回退；`HistoryRuleResolverTest` 6 例、`RuleHistoryHitsTest` 6 例、`AnyOpenDatabaseMigrationTest` 3 例 |
| 规则列表直接启停 | 773f805 | 规则卡片右侧新增启停开关，无需进入详情；停用后保留全部配置并立即退出匹配，卡片「已停用」标识、筛选与详情开关同步；纯 UI，无逻辑分支可断言 |
| 规则列表排序 | 2ea01f2 | 支持默认顺序、按名称（中文按拼音）与按分类（分类内再按名称）排序；排序在分类筛选、关键词搜索与停用筛选之后生效，选择在旋转屏幕或进程重建后保留；`RuleSortingTest` 覆盖默认顺序保持、拼音、英文大小写、分类分组与空输入 |
| 规则列表分类分组 | c2f8329 | 「按分类」排序时显示分类标题与每组条数；分组按分类枚举顺序排列，组内按名称（中文拼音）排序，空分类不显示；`RuleSortingTest` 覆盖分组顺序、组内排序与空输入 |
| 规则详情命中快捷操作 | 501a353 | 最近命中记录新增复制原始 URI 与再次选择应用打开；入口复用 `HistoryEntryActions` 的可复制/可重开判据，纯文本分享与 `content://` 不显示重开；`HistoryEntryActionsTest` 覆盖 URI 识别与协议白名单；手工：最近命中行时间旁应出现对应图标 |
| 备份导入预览确认 | 2dd4aa4 | 选择备份文件后先弹出预览：可导入条数、重复条数、无效条数与将恢复的接管入口，确认后才写入并恢复；预览与导入共用 `AnyOpenRepository.planImport` 去重策略；`BackupImportPreviewTest` 覆盖文案，`AnyOpenRepositoryTest` 覆盖现有/备份内重复计数且预览不落库 |
| 历史命中批量删除 | 9971ba5 | 历史搜索命中时，清空确认框提供「只删命中 N 条」，仅删除当前筛选结果并保留其余历史，删除后清空搜索词；无搜索、无命中或全部命中时不显示该入口；`HistoryClearPromptTest` 覆盖入口条件与文案，`AnyOpenRepositoryTest` 覆盖只删所选与空列表 |
| 历史旧记录按日分组 | 436d930 | 「更早」不再合并成一整段：今天/昨天之外的记录按自然日拆分，标题显示「12月8日」式日期，跨年显示「2025年12月30日」；日期键与展示共用同一 Calendar 快照，避免月/年边界漂移；`HistoryDateGroupingTest` 增至 9 例，覆盖同日合并、跨年日期与标题条数 |
| 未绑定应用筛选 | 4d174cb | 规则列表新增「未绑定应用」筛选，可与分类、关键词、只看已停用叠加；绑定最后一个应用后筛选仍可见可关闭，不会留下不可见状态；空态按单一/组合筛选给出对应文案；`RuleVisibilityFilterTest` 增至 8 例 |
| 按最近使用排序 | 4b32e6e | 规则列表排序新增「按最近使用」：从历史记录中取每条规则最近一次命中时间倒序排列，未使用过的规则保持默认顺序；与其他筛选叠加，选择在旋转/重建后保留；`RuleSortingTest` 增至 10 例，覆盖时间倒序、未使用保持与时间并列稳定性 |
| 匹配内容快捷示例 | e42b695 | 规则编辑器按当前分类展示常用匹配 token 芯片（md、image/*、https 等），点击追加到逗号分隔的匹配内容；与引擎共用 `MatchPatternTokens` 归一化，`MD`/`.md`/`md` 不会重复追加；`RulePatternPresetsTest` 覆盖分类示例、追加、去重与空 token |
| 历史日期分组折叠 | 9f3a9be | 点击日期标题折叠/展开当天记录，折叠后保留「日期 (N)」标题；折叠状态按年+年内日序保存，跨午夜标签从今天变昨天仍对应同一天；`HistoryDateGroupingTest` 增至 11 例 |
| 版本号按构建时间 | a9208a7 | versionName 改为 `1.0.MMDDHHMM`，versionCode 为年份尾数 + 时间戳，跨年仍递增且不超 32 位上限；支持 `-PversionStamp` 固定发布版本；「接管与测试」页底部显示当前版本；`BuildVersionTest` 校验格式与版本码后缀 |
| 历史分组批量折叠 | 4493b86 | 历史列表新增「全部折叠 / 全部展开」，一次处理所有可见日期；搜索时分组临时全部展开并显示命中条数，清空搜索后恢复原折叠状态；`HistoryFoldStateTest` 覆盖批量切换、搜索覆盖与折叠保留 |
| 应用库绑定规则筛选 | 3c1f791 | 应用库「添加到打开方式」面板新增规则搜索与「只看已加入」筛选；可按规则名、匹配内容与分类标签搜索，停用规则显示「已停用」；`RuleAssignmentFilterTest` 覆盖搜索、已加入过滤、精确包名与组合，`RuleQueryFilterTest` 增至 8 例 |
| 规则详情全部命中 | 7805847 | 「最近命中」显示该规则命中总数与最近 3 条，超过 3 条时提供「查看全部」底部面板；最近列表与完整列表共用同一行组件，复制/重开入口一致；`RuleHistoryHits.allFor` 返回未截断列表，`RuleHistoryHitsTest` 增至 9 例 |
| 外观模式 | 78759ba | 「接管与测试」新增跟随系统/浅色/深色切换；选择持久化到 SharedPreferences，重启与进程重建后仍生效；切换时同步更新状态栏/导航栏图标反色；`ThemeModeTest` 覆盖三种模式解析与非法存储值回退 |
| 规则最近使用提示 | 6b15177 | 「按最近使用」排序与卡片提示共用 `RuleUsage`：新记录按规则 ID 归属，旧记录在规则名唯一时回填，规则改名后仍按 ID 计数；命中过的规则卡片显示「最近使用 · 3 小时前」式相对时间并每分钟刷新；`RuleUsageTest` 6 例、`RuleUsageLabelTest` 6 例 |
| 历史日期筛选 | 6337095 | 「接管与测试」历史顶部新增「全部 / 今天 / 近 7 天 / 近 30 天」快捷筛选，按本地日历日窗口过滤，每分钟随时钟跨午夜更新，并与关键词搜索、日期分组、批量折叠叠加；筛选生效时标题显示当前/总数，空态提供「清空筛选」；清空历史确认在筛选生效时同样提供「只删当前显示」并在删除后重置筛选；`HistoryDateFilterTest` 9 例覆盖本地午夜、7/30 天窗口、未来时间、零时间戳、空输入与空态文案 |
| 规则来源动作一致性 | c8fe2e3 | 选择器「永久记住」按当前请求写入 `ACTION_VIEW` / `ACTION_SEND` / `ACTION_EDIT`；编辑器切换分类与保存时归一化隐藏的来源动作，离开「系统分享」不再残留只收分享的限制，旧版本留下的 `SEND` 脏规则在下次保存时自动修复；`RuleSourceActionTest` 10 例、`RuleEditorSourceActionUiTest` 3 例 |
| 选择器跟随外观模式 | 03438fd | 分享/打开选择器读取持久化的外观模式（跟随系统/浅色/深色），独立 Activity 不再固定跟随系统；强制深色或浅色时状态栏图标同步反色；`RouterThemeModeTest` 2 例 |

## 测试基线

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

- 单元测试：320 个（IntentEngine 13、RouterRequestIdentity 5、TestIntentSamples 4、RuleSampleFileProvider 1、Repository 30、RuleBackup 10、DatabaseMigration 3、InstalledAppScanner 2、AppLabelOrder 4、SystemAlias 3、ViewModel 5、AutoLaunchPolicy 8、RuleCopyNaming 4、ForwardPermissions 4、RuleQueryFilter 8、HistoryEntryActions 10、HistoryRuleDraft 11、RuleEditorSeed 5、RuleHistoryHits 9、HistoryRuleResolver 9、HistoryQueryFilter 10、RuleConflictDetector 7、MatchPatternTokens 5、HistoryDateGrouping 11、RulePatternValidation 13、HistoryClearPrompt 7、RuleVisibilityFilter 8、BackupImportSummary 7、BackupImportPreview 5、PendingImportSaver 4、TargetRemovalPrompt 6、AppLibrarySummary 9、RuleSorting 10、RulePatternPresets 5、BuildVersion 1、HistoryFoldState 13、RuleAssignmentFilter 9、ThemeMode 4、RuleUsage 6、RuleUsageLabel 6、HistoryDateFilter 9、HistoryFilterFoldUiTest 1、HistoryDateFilterRestoreTest 1、RuleSourceAction 10、RuleEditorSourceActionUi 3、RouterThemeMode 2）
- Lint：0 errors / 23 warnings（依赖升级与包可见性提示）
