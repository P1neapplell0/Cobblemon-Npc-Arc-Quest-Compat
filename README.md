# Cobblemon NPC Arc Quest Compat

这是一个 NeoForge 1.21.1 兼容模组，将 Cobblemon 的标准 NPC 对话接入 Arc Quest 对话框。

## 工作方式

模组拦截 `DialogueManager.startDialogue(ActiveDialogue)`，但不替换 Cobblemon 的活动对话状态机。服务端仍由 Cobblemon 负责：

- MoLang 文本、说话人、条件选项和动态页面
- 选项 action、命令以及附属模组注册的标准 Cobblemon action
- 无输入、自动继续、文本输入、超时和 Escape 行为
- 数据包或附属模组在运行时重新加载的对话

兼容层根据 Cobblemon 对话动态建立 Arc Quest 对话树，并在客户端和专用服务器上统一使用 Arc Quest 的原生对话协议。这样不需要把 JSON 静态转换一次，后续数据包和附属模组通过 Cobblemon 标准 API 创建的对话也会自动生效。可见性和可选择性都由 Cobblemon 谓词实时决定；Cobblemon 的富文本组件也会保留。

Cobblemon 原始屏幕被抑制，页面里的 Cobblemon `clientActions` 会在客户端用 Cobblemon 的 MoLang runtime 执行。文本输入使用 Arc Quest 界面中的输入框，并继续发送 Cobblemon 的原始输入 token。

覆盖范围是使用 Cobblemon 标准 `DialogueManager`/`ActiveDialogue` API 的 NPC、命令、数据包和附属模组。完全绕过该 API、直接实现自定义客户端屏幕的附属模组不属于可拦截的 Cobblemon 对话。

## 运行与构建

- Minecraft `1.21.1`、Java `21`、NeoForge `21.1.238` 或更新的 `21.1.x`（开发环境使用 `21.1.251`）
- Cobblemon `1.8.4+1.21.1`、Arc Quest `1.0.14`、KotlinForForge `5.12.0`
- Ponder 和 Flywheel 已内置于此版本 Arc Quest

开发时将 Cobblemon 和 Arc Quest 的运行 JAR 放入 `libs/`。KotlinForForge 可使用 `libs/kotlinforforge-5.12.0-all.jar`，否则从 Maven 解析（也识别同级 `CobblemonEbonyPhantomCore/libs` 中已有的 JAR）。

```sh
./gradlew build
./gradlew runClient
./gradlew runServer
```

产物为 `build/libs/cobblemonnpcarcquestcompat-1.1.0.jar`。联机时在客户端和服务端安装同一版本。

可使用 `/opendialogue cobblemon:example @s` 在游戏内检查内置示例的翻页、选项和退出行为。
