# DisableInteraction

> 服务端模组 · Minecraft 1.20.1 · Fabric

**DisableInteraction** 允许服务器管理员禁用指定方块的**右键交互**（例如打开附魔台、使用工作台等），同时保留破坏方块、潜行放置等正常操作。适用于保护地图装饰、限制功能区使用等场景。

---

## 简介

在多人服务器中，玩家常常会对特定方块进行右键操作（打开 GUI、触发机关等）。本模组让服主可以：

- 按方块类型**禁止右键交互**
- 通过配置文件或游戏内命令**随时调整**
- 切换**黑名单 / 白名单**两种工作模式

> **注意**：本模组仅安装在**服务端**，普通玩家**无需**在客户端安装。

---

## 基本原理

1. 模组在服务端监听玩家对方块的**右键点击**事件。
2. 若被点击的方块在规则列表中，则**无条件拦截**该次交互（含潜行、空手、主手/副手、手持物品等）。
3. 左键破坏方块不受影响。

**黑名单模式**（默认）：列表中的方块**禁止**右键交互。  
**白名单模式**：仅列表中的方块**允许**右键交互，其余全部禁止。

---

## 使用方法

### 服务器管理员

1. 将模组 JAR 放入服务端的 `mods` 文件夹（需已安装 Fabric 与 Fabric API，见下文）。
2. 启动服务器，首次运行会在 `config/` 下生成 `disableinteraction.json`。
3. 编辑配置文件，或使用游戏内命令管理（需 OP 权限等级 2）。

### 游戏内命令

主命令：`/disableinteraction`，简写：`/di`

| 命令 | 说明 |
|------|------|
| `/di add <方块ID>` | 将方块加入列表 |
| `/di remove <方块ID>` | 从列表移除方块 |
| `/di toggle <方块ID>` | 切换方块的禁用状态 |
| `/di list` | 查看当前列表与模式 |
| `/di reload` | 从配置文件重新加载 |
| `/di whitelist <true\|false>` | 开启/关闭白名单模式 |
| `/di help` | 显示帮助 |

**方块 ID 示例**：`minecraft:enchanting_table`（附魔台）、`minecraft:crafting_table`（工作台）

### 普通玩家

- 无需安装任何模组，使用原版客户端连接服务器即可。
- 若某方块被禁用，无论是否潜行、是否空手，右键均无法打开 GUI 或使用其功能。

---

## 配置介绍

配置文件路径：`config/disableinteraction.json`

```json
{
  "whitelistMode": false,
  "disabledBlocks": [
    "minecraft:enchanting_table"
  ]
}
```

| 字段 | 类型 | 说明 |
|------|------|------|
| `whitelistMode` | 布尔值 | `false` = 黑名单（默认）；`true` = 白名单 |
| `disabledBlocks` | 字符串数组 | 方块 ID 列表，格式为 `命名空间:方块名` |

- 修改配置文件后，可在游戏内执行 `/di reload` 热加载，或重启服务器。
- 通过命令修改的内容会自动写回此文件。
- 配置中无效的方块 ID 会被跳过并在服务端日志中警告。

---

## 常见问题

**Q：玩家需要安装这个模组吗？**  
A：不需要。这是纯服务端模组，客户端保持原版即可。

**Q：禁用后还能破坏方块吗？**  
A：可以。模组只拦截右键交互，不影响左键破坏。

**Q：潜行或副手右键还能用吗？**  
A：不能。禁用后方块的右键交互会被完全拦截，与是否潜行、使用哪只手无关。

**Q：命令提示权限不足？**  
A：命令需要 OP 权限等级 **2**。在 `ops.json` 中设置 `"level": 2` 或使用足够权限的账号。

**Q：如何禁用 mod 方块的交互？**  
A：使用完整 ID，例如 `mymod:custom_block`，需该 mod 已加载且方块已注册。

**Q：白名单模式下列表为空会怎样？**  
A：所有方块的右键交互都会被禁止。

**Q：配置文件在哪里？**  
A：服务端根目录下的 `config/disableinteraction.json`，首次启动后自动生成。

---

## 环境依赖与安装

### 运行环境（服务器）

| 依赖 | 版本要求 |
|------|----------|
| Minecraft | **1.20.1** |
| Fabric Loader | **≥ 0.19.2** |
| Fabric API | 任意兼容 1.20.1 的版本 |
| Java | **≥ 17** |

### 服务器安装步骤

1. 安装 [Fabric 服务端](https://fabricmc.net/use/server/)（选择 Minecraft 1.20.1）。
2. 下载 [Fabric API](https://modrinth.com/mod/fabric-api)（1.20.1 版本），放入 `mods` 文件夹。
3. 将 **DisableInteraction** 的 JAR 文件放入 `mods` 文件夹。
4. 启动服务器，确认控制台出现 `DisableInteraction mod initialized successfully`。
5. 按需编辑 `config/disableinteraction.json` 或使用 `/di` 命令。

### 目录结构示例

```
server/
├── mods/
│   ├── fabric-api-xxx.jar
│   └── disableinteraction-1.0.0.jar
├── config/
│   └── disableinteraction.json
└── ...
```

---

## 许可证

本项目采用 [CC0 1.0](LICENSE) 协议，可自由使用与修改。

**作者**：DaHuZhou
