# Cobblemon NPC Arc Quest Compat

这是一个 NeoForge 1.21.1 兼容模组，将 Cobblemon 的标准 NPC 对话接入 Arc Quest 对话框。

## 工作方式

模组拦截 `DialogueManager.startDialogue(ActiveDialogue)`，但不替换 Cobblemon 的活动对话状态机。服务端仍由 Cobblemon 负责：

- MoLang 文本、说话人、条件选项和动态页面
- 选项 action、命令以及附属模组注册的标准 Cobblemon action
- 无输入、自动继续、文本输入、超时和 Escape 行为
- 数据包或附属模组在运行时重新加载的对话

兼容层为当前 Cobblemon 页面动态建立 Arc Quest 对话树，Arc Quest 只负责显示和发送选择。这样不需要把 JSON 静态转换一次，后续数据包和附属模组通过 Cobblemon 标准 API 创建的对话也会自动生效。可见性和可选择性都由 Cobblemon 谓词实时决定；Cobblemon 的富文本组件也会保留。

Cobblemon 原始屏幕被抑制，页面里的 Cobblemon `clientActions` 会在客户端用 Cobblemon 的 MoLang runtime 执行。文本输入使用 Arc Quest 界面中的输入框，并继续发送 Cobblemon 的原始输入 token。

覆盖范围是使用 Cobblemon 标准 `DialogueManager`/`ActiveDialogue` API 的 NPC、命令、数据包和附属模组。完全绕过该 API、直接实现自定义客户端屏幕的附属模组不属于可拦截的 Cobblemon 对话。

## 开发依赖

- Minecraft `1.21.1`
- NeoForge `21.1.234`
- Cobblemon `1.7.3+1.21.1`
- Arc Quest `1.0`
- KotlinForForge `5.11.0`
- Ponder `1.0.64`
- Flywheel `1.0.6`

依赖会从 `../CobblemonEbonyPhantomCore/libs` 和 `libs-maven` 读取，版本与参考项目一致。

## 常用命令

```text
./gradlew runClient
./gradlew runServer
./gradlew build
```

构建产物位于 `build/libs/cobblemonnpcarcquestcompat-1.0.0.jar`。

Arc Quest 1.0 的扭蛋、交易和原生对话 UI payload 类直接引用客户端 `Screen`，无法在 dedicated server 注册。兼容层在专用服务器上注册能够安全加载的 Arc Quest payload，并为 Cobblemon/Arc Quest 对话使用独立的 server-safe payload；这不会影响 Cobblemon 对话桥接，但属于 Arc Quest 1.0 本身的版本限制。
