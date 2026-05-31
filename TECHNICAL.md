# DisableInteraction — 开发者技术文档

本文档面向希望参与开发、二次集成或调试本模组的开发者。

---

## 项目概述

| 属性 | 值 |
|------|-----|
| Mod ID | `disableinteraction` |
| 包名 | `com.dahuzhou` |
| 入口类 | `com.dahuzhou.DisableInteraction` |
| 运行环境 | **仅服务端**（`DedicatedServerModInitializer`） |
| Minecraft | 1.20.1 |
| Fabric Loader | ≥ 0.19.2 |
| Fabric API | 0.92.9+1.20.1（开发版本，见 `gradle.properties`） |
| Java | 17 |
| 构建工具 | Gradle + Fabric Loom |
| 许可证 | CC0-1.0 |

---

## 架构概览

```
DisableInteraction (入口)
├── ModConfig.init()          — 配置加载/保存
├── BlockInteractionHandler   — UseBlockCallback 事件拦截
└── ModCommands.register()    — Brigadier 命令注册
```

### 初始化流程

`DisableInteraction.onInitializeServer()` 按以下顺序执行：

1. `ModConfig.init()` — 创建 `config/` 目录，加载或生成 `disableinteraction.json`
2. `BlockInteractionHandler.init()` — 注册 `UseBlockCallback.EVENT`
3. `CommandRegistrationCallback.EVENT.register(ModCommands::register)` — 注册 `/disableinteraction` 与别名 `/di`

---

## 核心模块

### 1. 事件拦截 — `BlockInteractionHandler`

**文件**：`src/main/java/com/dahuzhou/event/BlockInteractionHandler.java`

实现 Fabric API 的 `UseBlockCallback` 接口，在玩家右键方块时触发。

**处理逻辑**：

```
interact(player, world, hand, hitResult)
  ├─ world.isClient → PASS（仅服务端处理）
  ├─ config.getDisabledBlocks().isDisabled(block, whitelistMode)
  │    └─ return FAIL（阻止交互，取消 interactBlock）
  └─ return PASS（允许默认行为）
```

主手与副手各自触发一次 `UseBlockCallback`；禁用方块对任意 `Hand` 均返回 `FAIL`，避免副手绕过。

**返回值语义**：

- `ActionResult.PASS` — 不干预，交由其他处理器或原版逻辑
- `ActionResult.FAIL` — 阻止本次交互，但不标记为已消耗（玩家仍可尝试其他操作）

调试日志在 `DEBUG` 级别输出被拦截的方块名与坐标。

### 2. 配置系统 — `ModConfig` / `DisabledBlocks`

**文件**：

- `src/main/java/com/dahuzhou/config/ModConfig.java`
- `src/main/java/com/dahuzhou/config/DisabledBlocks.java`

#### 配置文件

- **路径**：`<server_root>/config/disableinteraction.json`
- **格式**：JSON（Gson 序列化，pretty print）
- **字段**：

```json
{
  "whitelistMode": false,
  "disabledBlocks": ["minecraft:enchanting_table"],
  "_comment": "..."
}
```

#### `ModConfig` 职责

| 方法 | 说明 |
|------|------|
| `init()` | 单例初始化，创建目录，首次运行生成默认配置 |
| `load()` | 从文件解析 JSON，校验方块 ID 是否在 `Registries.BLOCK` 中 |
| `save()` | 序列化并写入文件 |
| `reload()` | 清空内存状态后重新 `load()` |
| `setWhitelistMode(boolean)` | 修改模式并自动 `save()` |

#### `DisabledBlocks` 职责

- 内部使用 `ConcurrentHashMap.newKeySet()` 存储 `Identifier` 集合，支持并发读写
- 核心判定：`isDisabled(block, whitelistMode)` 使用 XOR 逻辑

```java
boolean inList = disabledBlocks.contains(id);
return whitelistMode != inList; // 黑名单: inList→true; 白名单: !inList→true
```

| 模式 | 在列表中 | 不在列表中 |
|------|----------|------------|
| 黑名单 (`whitelistMode=false`) | 禁用 | 允许 |
| 白名单 (`whitelistMode=true`) | 允许 | 禁用 |

命令修改列表后通过 `ModConfig.save()` 持久化；`add`/`remove`/`toggle` 均会触发保存。

### 3. 命令系统 — `ModCommands`

**文件**：`src/main/java/com/dahuzhou/command/ModCommands.java`

基于 Minecraft Brigadier 命令框架。

| 属性 | 值 |
|------|-----|
| 主命令 | `disableinteraction` |
| 别名 | `di`（redirect 到主命令） |
| 权限要求 | `hasPermissionLevel(2)` |

**命令树**：

```
/disableinteraction
├── add <block>       — 添加到列表（需存在于 Registries.BLOCK）
├── remove <block>    — 从列表移除
├── toggle <block>    — 切换状态
├── list              — 输出模式与全部 ID
├── reload            — 调用 ModConfig.reload()
├── whitelist <bool>  — 设置 whitelistMode
└── help              — 内联帮助文本
```

**Tab 补全**：

- `add` / `toggle`：`suggestBlocks` — 遍历 `Registries.BLOCK.getIds()`
- `remove`：`suggestDisabledBlocks` — 仅补全当前列表中的 ID

方块参数使用 `StringArgumentType.greedyString()`，支持带命名空间的完整 ID。

---

## 依赖关系

### `fabric.mod.json`

```json
{
  "environment": "server",
  "entrypoints": {
    "server": ["com.dahuzhou.DisableInteraction"]
  },
  "depends": {
    "fabricloader": ">=0.19.2",
    "minecraft": "~1.20.1",
    "java": ">=17",
    "fabric-api": "*"
  }
}
```

### Gradle 依赖

```groovy
modImplementation "net.fabricmc:fabric-loader:${loader_version}"
modImplementation "net.fabricmc.fabric-api:fabric-api:${fabric_api_version}"
```

实际使用的 Fabric API 模块：

- `fabric-api`（命令注册 `CommandRegistrationCallback`）
- `fabric-events-interaction-v0`（`UseBlockCallback`，通过 fabric-api 传递依赖）

---

## 开发环境搭建

### 前置条件

- JDK **17+**
- Git（可选）

### 克隆与构建

```bash
# 进入项目目录
cd disableinteraction

# Windows
gradlew.bat build

# Linux / macOS
./gradlew build
```

构建产物位于 `build/libs/`：

- `disableinteraction-<version>.jar` — 可部署的服务端 mod
- `disableinteraction-<version>-sources.jar` — 源码 JAR

### 本地调试

```bash
gradlew.bat runServer   # 启动内置测试服务端
```

首次运行会在 `run/config/disableinteraction.json` 生成默认配置。调试日志位于 `run/logs/`。

### 版本配置

编辑 `gradle.properties`：

```properties
minecraft_version=1.20.1
yarn_mappings=1.20.1+build.10
loader_version=0.19.2
fabric_api_version=0.92.9+1.20.1
mod_version=1.0.0
maven_group=com.dahuzhou
loom_version=1.16-SNAPSHOT
```

升级 Minecraft 版本时需同步更新 mappings、loader 与 fabric-api 版本，并检查 API 变更（尤其 `UseBlockCallback` 签名）。

---

## 源码结构

```
src/main/
├── java/com/dahuzhou/
│   ├── DisableInteraction.java          # 入口
│   ├── command/
│   │   └── ModCommands.java             # Brigadier 命令
│   ├── config/
│   │   ├── ModConfig.java               # JSON 配置管理
│   │   └── DisabledBlocks.java          # 方块列表与判定
│   └── event/
│       └── BlockInteractionHandler.java # 交互拦截
└── resources/
    ├── fabric.mod.json
    └── assets/disableinteraction/
        └── icon.png
```

---

## 扩展与集成建议

### 添加新的配置项

1. 在 `ModConfig` 中添加字段及 getter/setter
2. 更新 `parseConfig()` / `serializeConfig()`
3. 如需运行时修改，在 `ModCommands` 中增加对应子命令

### 扩展拦截逻辑

当前仅拦截 `UseBlockCallback`（方块右键）。若需禁用其他交互类型，可考虑：

| 交互类型 | Fabric 事件 |
|----------|-------------|
| 对方块使用物品 | `UseBlockCallback`（已实现） |
| 对实体右键 | `UseEntityCallback` |
| 对方块攻击 | `AttackBlockCallback` |

新 Handler 应遵循相同模式：服务端判断 → 查配置 → 返回 `ActionResult`。

### 与其他 Mod 集成

- 方块 ID 使用标准 `Identifier`，与数据包 / 注册表一致
- 配置加载时通过 `Registries.BLOCK.containsId()` 校验，未注册 ID 会被跳过
- 本 mod 无公开 API 接口；如需被其他 mod 调用，可提取 `ModConfig.getInstance()` 为稳定入口，或新增 Fabric API 风格的回调事件

### 线程安全

`DisabledBlocks` 使用 `ConcurrentHashMap.newKeySet()`，`reload()` 与命令修改可在主线程安全执行。`save()` 使用同步 IO，当前仅在服务端主线程调用，无竞态问题。

---

## 已知行为与限制

1. **仅服务端**：客户端不加载，无客户端 mixin 或渲染逻辑；客户端可能短暂预测打开 GUI，以服务端拦截为准。
2. **无潜行例外**：潜行、空手、持物等情况下均拦截，确保无法打开功能方块 GUI。
3. **FAIL vs SUCCESS**：使用 `ActionResult.FAIL` 取消 `ServerPlayerInteractionManager.interactBlock`。
4. **无 Mixin**：纯 Fabric API 事件实现，兼容性较好，但无法拦截更低层的交互逻辑。
5. **配置注释字段**：`_comment` 仅作说明，读取时被忽略；Gson 不会保留 JSON 中的注释语法。

---

## 调试

启用 DEBUG 日志（在 `log4j2.xml` 或启动参数中设置）：

```
-Dlog4j2.logger.com.dahuzhou=DEBUG
```

被拦截的交互会输出：

```
Blocked interaction with <block_name> at <BlockPos>
```

---

## 发布检查清单

- [ ] 更新 `gradle.properties` 中的 `mod_version`
- [ ] 确认 `fabric.mod.json` 中 `depends` 版本范围正确
- [ ] 运行 `gradlew build` 无错误
- [ ] 在干净 Fabric 1.20.1 服务端测试安装与命令
- [ ] 验证配置文件生成、reload、whitelist 切换
- [ ] 确认 LICENSE（CC0-1.0）随 JAR 打包（`build.gradle` 已配置）

---

## 许可证

CC0 1.0 Universal — 详见 [LICENSE](LICENSE)。
