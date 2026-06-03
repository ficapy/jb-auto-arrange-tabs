# Auto Arrange Tabs for JetBrains IDEs

这是一个 JetBrains IDE 插件，把 VS Code 扩展 `auto-arrange-tabs` 的行为迁移到 IntelliJ Platform。

仓库提供源码、测试和本地 ZIP 构建流程；当前未配置 JetBrains Marketplace 发布流程。

## 如何使用

构建插件包：

```bash
./gradlew buildPlugin
```

构建产物在：

```text
build/distributions/jb-auto-arrange-tabs-0.1.0.zip
```

在 JetBrains IDE 中安装：

1. 打开 `Settings | Plugins`。
2. 点击齿轮菜单。
3. 选择 `Install Plugin from Disk...`。
4. 选择 `build/distributions/jb-auto-arrange-tabs-0.1.0.zip`。
5. 重启 IDE。

安装后打开多个编辑器标签。切换到某个标签后，插件会等待配置的延迟时间，然后把当前活动标签移动到当前 editor split 左侧第一个非 pinned 位置。活动标签如果已经在左侧固定范围内，或自身是 pinned tab，则不会移动。

配置入口：

```text
Settings | Tools | Auto Arrange Tabs
```

配置项：

- `Delay (ms)`：切换标签后等待多久再整理。默认 `3000`，范围 `0..100000`。
- `Fixed tabs`：活动标签位于左侧前多少个位置时不移动。默认 `3`，范围 `1..9`。

## 如何开发

工程使用 Gradle + Kotlin DSL + IntelliJ Platform Gradle Plugin，不使用旧 DevKit/XML-only 工作流。

技术栈：

- IntelliJ Platform Gradle Plugin `2.16.0`
- Kotlin JVM `2.1.20`
- Target Platform `IntelliJ IDEA 2025.2.6.2`
- Java toolchain `21`

可以用 Java 17 或更新版本启动 Gradle；工程已配置 Foojay toolchain resolver，首次构建会自动解析 Java 21 toolchain 和 IntelliJ Platform 依赖。

常用命令：

```bash
./gradlew compileKotlin
./gradlew test
./gradlew verifyPluginProjectConfiguration
./gradlew verifyPluginStructure
./gradlew buildPlugin
```

本地启动测试 IDE：

```bash
./gradlew runIde
```

可选参考仓库可放在 `references/`，该目录已加入 `.gitignore`，不会提交到仓库：

- `JetBrains/intellij-sdk-docs`
- `JetBrains/intellij-platform-plugin-template`
- `JetBrains/intellij-sdk-code-samples`
- `JetBrains/intellij-community`

迁移分析和实现决策见 `docs/migration-plan.md`。
