# Auto Arrange Tabs JetBrains 迁移计划

## 目标

把 VS Code 扩展 `auto-arrange-tabs` 迁移为 JetBrains Platform 插件，使用现代 Kotlin 实现，并尽量保持原扩展的真实行为与用户可配置项。

## 原仓库探索结论

### 仓库结构

源仓库地址：`https://github.com/smallStall/auto-arrange-tabs.git`

核心文件：

- `extension.js`：唯一真实功能入口。
- `package.json`：VS Code 扩展清单、激活事件、配置项和开发依赖。
- `README.md`：功能说明和历史版本说明。
- `test/**`：VS Code 模板测试，只包含示例断言，没有覆盖标签移动逻辑。
- `Makefile`：旧的打包辅助脚本，版本号仍是 `0.4.0`，和当前 `package.json` 的 `0.6.0` 不一致。
- `CHANGELOG.md`：模板化内容，没有同步 README 里的实际版本历史。

### 原扩展功能行为

扩展功能一句话：当用户切换到某个编辑器标签后，等待一段时间，把当前活动标签移动到当前标签组最左侧的可移动位置。

运行流程：

1. VS Code 在 `onStartupFinished` 后激活扩展。
2. `activate()` 读取 `vscode.workspace.getConfiguration("auto-arrange-tabs")`。
3. 注册 `vscode.window.onDidChangeActiveTextEditor(leftTab)`。
4. 每次活动编辑器变化时：
   - 如果已有定时器，先 `clearTimeout(timeout)`。
   - 按配置 `millis` 重新设置延迟执行。
5. 延迟到达后：
   - 找到当前活动的 tab group：`vscode.window.tabGroups.all.filter(group => group.isActive)[0]`。
   - 在该 group 的 `tabs` 中用 `tab.input.uri === activeTab.input.uri` 找到当前活动标签位置。
   - 如果当前标签位置 `< fixTabs`，直接返回，不移动。
   - 找到第一个非 pinned 标签的位置。
   - 执行 `moveActiveEditor`，参数为 `{ by: "tab", to: "left", value: tabNum - notPinnedNum }`。

配置项：

- `auto-arrange-tabs.millis`
  - 默认值：`3000`
  - 最小值：`0`
  - 最大值：`100000`
  - 含义：从标签激活到移动标签的延迟毫秒数。
- `auto-arrange-tabs.fixTabs`
  - 默认值：`3`
  - 最小值：`1`
  - 最大值：`9`
  - 含义：当前活动标签如果位于左侧前 N 个标签内，则不触发移动。

### 从 Git 历史确认的行为演进

关键提交：

- `7dd92ab`：初始功能，延迟后无条件把活动编辑器移动到第一个标签。
- `6c1653c`：配置变更时重新读取配置并重建监听。
- `f791f97`：新增 `fixTabs`，活动标签位于左侧固定数量内时不移动。
- `7760be4`：引入 pinned 标签处理，把移动方式从 `to: "first"` 改为向左移动固定步数，避免穿过 pinned 区域。
- `f436069`：把配置命名从拼写错误的 `auto-arrage-tabs` 改成 `auto-arrange-tabs`，把秒改为毫秒，并允许 `0` 延迟。
- `6ac5a69`：把默认延迟改为 `3000` 毫秒。
- `701e8a5`：用 `input.uri` 取代 `label` 匹配，解决同名文件无法准确移动的问题。

### 需要迁移的真实语义

后续实现应保留这些语义：

- 监听“活动编辑器标签变化”，而不是监听文件内容变化。
- 延迟移动，新的切换事件会取消上一次未执行的移动。
- `millis = 0` 时应尽快移动。
- 只处理当前活动标签组或当前 editor split，不影响其他 split/window。
- 使用文件身份匹配当前标签，不能用文件名匹配，避免同名文件误判。
- pinned 标签不应被移动，也不应被活动标签跨越。
- 当活动标签位于左侧 `fixTabs` 范围内时，不移动。
- 默认配置值和边界值保持一致。

### 原实现的边界和瑕疵

这些点迁移时应明确处理，而不是盲目复制 JS 的未定义行为：

- `getActiveTabNum()` 找不到标签时会返回 `undefined`，后续计算可能得到 `NaN`。
- `getNotPinnedNum()` 在全部标签 pinned 时会返回 `undefined`。
- README 对 `fixTabs` 的描述是“左侧固定标签不会移动”，但实际代码只是在“当前活动标签位于前 N 个位置”时跳过；当一个右侧标签移动到第一个非 pinned 位置时，仍可能把非 pinned 的左侧标签向右挤。迁移要优先保持“pinned 不跨越”和“前 N 个活动时不移动”的真实行为；如果要强化为真正保留左侧 N 个位置，需要另行确认。
- 原测试没有覆盖核心逻辑，迁移测试不能以原测试为标准。

## JetBrains 插件开发要点

官方文档已查阅，后续实现以这些约束为准：

- 使用 IntelliJ Platform Gradle Plugin 2.x。官方当前文档显示插件 ID 是 `org.jetbrains.intellij.platform`，当前版本为 `2.16.0`，用于构建、测试、验证和发布插件。
- 2.x Gradle 插件要求较新的 Gradle；当前目标平台 `2025.2.6.2` 要求 Java 21。工程已按模板加入 Foojay toolchain resolver，让 Gradle 可在 Java 17 或更新版本启动时自动解析 Java 21 toolchain。
- Kotlin 插件开发建议使用 Kotlin 2.x；面向 2025.1 及以后平台时 Kotlin 2.x 是要求。插件 `plugin.xml` 中声明的扩展实现不能用 Kotlin `object`。
- 不使用旧 Components。状态管理使用 Service；持久化设置使用 `PersistentStateComponent`，Kotlin 中优先考虑 `SerializablePersistentStateComponent` 或 `SimplePersistentStateComponent`。
- 设置页使用 `applicationConfigurable` 或 `projectConfigurable`，UI 用 Kotlin UI DSL v2（`com.intellij.ui.dsl.builder`），数值输入使用 `intTextField` 或 `spinner` 并设置范围。
- 编辑器事件使用项目级 `FileEditorManagerListener`，官方文档明确它用于监听文件打开、关闭和 selection changed。
- Listener 应保持无状态，不实现生命周期；定时器、取消任务和移动逻辑放入 project service 或 application service。
- 项目打开时如需启动逻辑，优先用 `ProjectActivity` 或 `postStartupActivity`，避免拖慢应用启动。
- `plugin.xml` 要声明插件元信息、平台依赖、扩展、listener、settings configurable 等。配置文件中未公开文档化的元素不应使用。
- 测试上，Gradle 插件的 `test` task 会为 IntelliJ Platform 测试配置依赖和 sandbox；还应运行 `verifyPluginProjectConfiguration`、`verifyPluginStructure`、`buildPlugin`，必要时用 `runIde` 做手工 smoke test。

参考官方文档：

- IntelliJ Platform Gradle Plugin 2.x: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin.html
- 配置 Gradle 插件: https://plugins.jetbrains.com/docs/intellij/configuring-gradle.html
- Kotlin 支持: https://plugins.jetbrains.com/docs/intellij/using-kotlin.html
- Editors / FileEditorManagerListener: https://plugins.jetbrains.com/docs/intellij/editors.html
- Listeners: https://plugins.jetbrains.com/docs/intellij/plugin-listeners.html
- Services: https://plugins.jetbrains.com/docs/intellij/plugin-services.html
- Persisting State: https://plugins.jetbrains.com/docs/intellij/persisting-state-of-components.html
- Settings / Kotlin UI DSL: https://plugins.jetbrains.com/docs/intellij/settings-guide.html and https://plugins.jetbrains.com/docs/intellij/kotlin-ui-dsl-version-2.html
- Plugin Configuration File: https://plugins.jetbrains.com/docs/intellij/plugin-configuration-file.html
- Testing Overview: https://plugins.jetbrains.com/docs/intellij/testing-plugins.html

## 迁移实现方案

### 1. 工程脚手架

在当前目录创建 JetBrains 插件工程：

- `settings.gradle.kts`
- `build.gradle.kts`
- `gradle.properties`
- `src/main/kotlin/...`
- `src/main/resources/META-INF/plugin.xml`
- `src/test/kotlin/...`
- `README.md`

建议技术选型：

- Gradle Plugin: `org.jetbrains.intellij.platform` `2.16.0`
- Kotlin JVM: 使用 Kotlin 2.x，具体版本先选择和 Gradle/平台兼容的稳定版本。
- Target Platform: IntelliJ IDEA Community `2025.2.6.2`，`sinceBuild = 252`。
- JVM toolchain: Java 21，Kotlin JVM target 21。
- `depends`: `com.intellij.modules.platform`，避免绑定 Java/Python/Web 等具体 IDE 模块。

### 2. 设置模型

实现 `AutoArrangeTabsSettings`：

- 应用级设置优先，默认所有项目共用同一行为，接近 VS Code 的全局/工作区配置。
- 字段：
  - `millis: Int = 3000`
  - `fixTabs: Int = 3`
- 写入时强制 clamp：
  - `millis` 在 `0..100000`
  - `fixTabs` 在 `1..9`

实现 `AutoArrangeTabsConfigurable`：

- Settings 路径建议：`Settings | Tools | Auto Arrange Tabs`
- UI 控件：
  - 延迟毫秒数：数字输入，范围 `0..100000`
  - 左侧固定标签数：数字输入，范围 `1..9`

### 3. 监听和调度

实现项目级 listener：

- `AutoArrangeTabsFileEditorListener : FileEditorManagerListener`
- 监听 `selectionChanged(event)`。
- 只把事件委托给 `project.service<AutoArrangeTabsProjectService>()`。

实现项目级 service：

- 保存当前待执行任务。
- 每次 selection changed 时取消旧任务。
- 使用注入的 `CoroutineScope` 加 `delay(settings.millis)` 实现现代 Kotlin 调度。
- 延迟完成后切回 EDT 执行标签移动。

需要防护：

- project disposed 时不执行。
- 没有活动文件、没有活动 editor window、只有一个标签时不执行。
- active file 是 pinned 时不移动。
- 找不到 active file 的 tab index 时不执行。
- 全部标签 pinned 或找不到第一个非 pinned 标签时不执行。
- `activeIndex < fixTabs` 时不执行。

### 4. 标签移动逻辑

JetBrains 端已验证可用 API，结论如下：

- JetBrains 没有和 VS Code `moveActiveEditor` 等价的公开 editor-manager 层移动接口。
- 鼠标拖动 tab 的源码路径不是简单公开 `moveTab`：
  - `EditorTabbedContainerDragOutDelegate` 记录起始 index/window/pinned 并把拖动 tab 隐藏。
  - `DockableEditorTabbedContainer.add()` 获取 drop index。
  - drop 端走内部 `FileEditorOpenOptions(index = ...)` 打开流程。
- `FileEditorOpenOptions` 标记为 `@ApiStatus.Internal`，且同 window 已打开文件不会仅靠 `index` 重新移动；平台拖动能移动是因为源 tab 已经离开原位置。
- `EditorTabbedContainer.setTabs()` / `JBTabsImpl.setTabs()` 只适合启动恢复，运行时调用会撞上“当前 tab 列表应为空”的假设。
- 当前实现选择 `JBTabsEx.sortTabs(comparator)`：它是 `JBTabsEx` 上的重排方法，内部直接排序 `visibleInfos` 并 relayout。相比 remove/add 或 close/reopen，代码更小，状态破坏面更低。

实际实现路径：

1. 用 `FileEditorManagerEx.getInstanceExIfCreated(project)?.currentWindow` 定位当前 editor split。
2. 从 `window.tabbedPane.tabs` 转成 `JBTabsEx`。
3. 使用 `tabs.selectedInfo` 和 `tabs.tabs` 获取当前 tab 与可见顺序。
4. 用 `TabInfo.isPinned` 计算第一个非 pinned tab。
5. 计算出目标顺序后调用 `tabs.sortTabs(comparator)`。

目标算法：

```text
onSelectionChanged:
  cancel previous pending task
  schedule after settings.millis

arrangeActiveTab:
  window = active editor split/window
  tabs = current window visible tabs
  activeTab = selected tab
  activeIndex = tabs.indexOf(activeTab)
  firstMovableIndex = first index where tab is not pinned

  if activeIndex < 0: return
  if active tab is pinned: return
  if activeIndex < settings.fixTabs: return
  if firstMovableIndex < 0: return
  if activeIndex <= firstMovableIndex: return

  sort tabs so active tab is at firstMovableIndex
```

这个算法保留了原扩展 0.6.0 的“移动到第一个非 pinned 位置”的实际效果，并补齐了原 JS 中缺失的空值防护。

### 5. 测试策略

测试不能沿用原仓库模板测试，需要新增可证明核心行为的测试：

- 纯 Kotlin 单元测试：
  - active 标签在 `fixTabs` 内：不移动。
  - active 标签在右侧：目标位置是第一个非 pinned 标签。
  - 多个 pinned 标签在最左侧：不跨越 pinned 区域。
  - 同名文件：用文件身份而非显示名定位。
  - 全部 pinned：不移动。
  - `millis = 0`：调度允许立即执行。
  - 配置越界：clamp 到合法范围。
- IntelliJ Platform 级测试：
  - 验证 settings service 能持久化默认值和修改值。
  - 验证 plugin.xml、service、listener、configurable 能加载。
- 构建验证：
  - `./gradlew test`
  - `./gradlew verifyPluginProjectConfiguration`
  - `./gradlew verifyPluginStructure`
  - `./gradlew buildPlugin`
  - 可行时运行 `./gradlew runIde`，手工打开多个文件验证标签移动。

## 下一步执行清单

1. 搭建 Gradle/Kotlin/IntelliJ Platform 插件工程。
2. 下载或解析目标 IntelliJ SDK，确认可用的标签顺序和移动 API。
3. 实现 settings service 和 settings UI。
4. 实现 listener、project service、调度和移动逻辑。
5. 添加核心算法单元测试和插件加载/配置测试。
6. 运行测试与插件结构验证。
7. 构建插件包并做 `runIde` smoke test。

## 当前实现验证记录

已完成：

- Gradle + Kotlin DSL 插件工程。
- 应用级 settings service 与 `Settings | Tools | Auto Arrange Tabs` 配置页。
- project-level `FileEditorManagerListener`。
- project service 内的取消/延迟调度。
- 基于 `JBTabsEx.sortTabs` 的当前 split tab 重排。
- 纯 Kotlin 单元测试覆盖核心移动决策。

已运行并通过：

- `./gradlew --no-configuration-cache compileKotlin`
- `./gradlew --no-configuration-cache test verifyPluginProjectConfiguration verifyPluginStructure buildPlugin`

构建产物：

- `build/distributions/jb-auto-arrange-tabs-0.1.0.zip`
