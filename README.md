# EntitySnapper
## 实体捕捉器

一个简单的 Minecraft 模组，允许你把大部分实体装进物品里带走。右键实体捕捉实体，右键空气或方块释放实体。

## 物品

| 物品 | 说明                  |
|------|---------------------|
| 实体捕捉器 | 生存模式可用，受黑白名单与其他配置限制 |
| 创造实体捕捉器 | 仅创造模式可用，啥都能抓，不可堆叠   |

## 配置

首次启动后在 `config/entitysnapper-server.toml` 生成配置文件，改完保存立即生效

### 黑名单 / 白名单（互斥）

- 黑名单默认开启，白名单默认关闭
- 同时开启时会自动重置为默认值，其余配置保持不变
- 支持通配符和标签：
  - `minecraft:zombie` — 精确匹配
  - `modid:*` — 匹配整个模组的所有实体
  - `modid:*abc*` — 名称包含 abc
  - `*c*:entityid` — 命名空间通配
  - `#modid:entityid` — 标签匹配
  - `#modid:*` — 整个模组的所有标签

### 捕捉开关

- `allow_normal_snapper` — 是否允许使用实体捕捉器，默认开启
- `allow_player` — 是否允许捕捉玩家，默认关闭
- `allow_technical_entity` — 是否允许捕捉技术性实体，默认开启

## 开发环境

```bash
# Windows
gradlew.bat runClient

# Linux / macOS
./gradlew runClient
```

需要 JDK 21。

## 构建

```bash
gradlew.bat build
```

产物在 `build/libs/`。

## 许可

[MIT](./LICENSE)

---

## English

## EntitySnapper

A simple Minecraft mod that lets you capture most entities into an item. Right-click an entity to capture it, right-click air or a block to release it.

## Items

| Item | Description |
|------|-------------|
| Entity Snapper | Survival-mode usable, subject to blacklist/whitelist and other config limits |
| Creative Entity Snapper | Creative-mode only, captures everything, non-stackable |

## Configuration

On first launch a config file is generated at `config/entitysnapper-server.toml`. Changes take effect immediately after saving.

### Blacklist / Whitelist (mutually exclusive)

- Blacklist is enabled by default, whitelist is disabled
- If both are enabled at the same time, they automatically reset to defaults; other settings are preserved
- Wildcards and tags supported:
  - `minecraft:zombie` — exact match
  - `modid:*` — all entities from a mod
  - `modid:*abc*` — name contains abc
  - `*c*:entityid` — wildcard namespace
  - `#modid:entityid` — tag match
  - `#modid:*` — all tags from a mod

### Capture Toggles

- `allow_normal_snapper` — whether Entity Snapper can be used, on by default
- `allow_player` — whether players can be captured, off by default
- `allow_technical_entity` — whether technical entities can be captured, on by default

## Dev Environment

```bash
# Windows
gradlew.bat runClient

# Linux / macOS
./gradlew runClient
```

Requires JDK 21.

## Build

```bash
gradlew.bat build
```

Output is in `build/libs/`.

## License

[MIT](./LICENSE)