# EntitySnapper
## 实体捕捉器

一个简单的 Minecraft 模组，允许你把大部分实体装进物品里带走。右键实体捕捉实体，右键空气或方块释放实体。

## 物品

| 物品 | 说明                  |
|------|---------------------|
| 实体捕捉器 | 生存模式可用，受黑白名单与其他配置限制 |
| 创造实体捕捉器 | 仅创造模式可用，啥都能抓，不可堆叠   |
| 创造捕捉棍 | 仅创造模式可用，沿视线捕捉任意距离的实体，产出生物容器，不可堆叠 |
| 一次性实体容器 | 存放一个被捕捉的实体，不可合成|

## 生物容器

生物容器存放一个被捕捉的实体，不可合成，不能用常规方法获取，相当于是一个能生成有数据的实体的刷怪蛋。

- 堆叠上限 64，但只有数据完全相同的容器才会堆叠
- 站立右键使用：在视线落点静止放置实体
- 潜行右键使用：向面前发射实体
- 左键打开配置界面设置AI、发射方法、定时消失等选项
- 生存模式每用一次消耗一个，创造模式不消耗
- 可被发射器使用，释放方式由 `non_player_spawn_mode` 决定

## 创造捕捉棍

- 沿玩家视线捕捉任意距离内的实体
- 捕捉后产出一个生物容器并放进背包
- 堆叠上限 1，不可合成

### 生物容器图标

物品本身仅在无实体数据时使用 `assets/entitysnapper/textures/item/bio_container.png`，
存有实体时改用下方路径的贴图，不再使用无实体状态的贴图。

图标按实体注册 ID 查找 `assets/entitysnapper/textures/technical_entity_texture/<modid>/<entityid>.png`，
找不到时回退到 `assets/entitysnapper/textures/technical_entity_texture/default_texture.png`。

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

### 发射器使用的模式
- `non_player_spawn_mode` — 生物容器被发射器等非玩家来源使用时的释放方式，`STATIC`（静止，默认）或 `LAUNCH`（发射）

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

## Entity Snapper

A simple Minecraft mod that lets you put most entities into items and carry them around. Right-click an entity to capture it, right-click air or a block to release it.

## Items

| Item | Description |
|------|-------------|
| Entity Snapper | Usable in survival mode, subject to blacklist/whitelist and other config restrictions |
| Creative Entity Snapper | Creative mode only, can capture anything, not stackable |
| Creative Capture Stick | Creative mode only, captures entities along your line of sight at any distance, produces a Bio Container, not stackable |
| Single-use Entity Container | Holds one captured entity, not craftable |

## Bio Container

A Bio Container holds one captured entity. It is not craftable and cannot be obtained through normal means—essentially a spawn egg that can spawn an entity with data.

- Stack limit 64, but only containers with completely identical data will stack
- Right-click while standing: places the entity stationary at the point of sight
- Sneak + right-click: launches the entity forward
- Left-click to open the config screen to set options such as AI, launch method, timed despawn, etc.
- Consumed on each use in survival mode; not consumed in creative mode
- Can be used by dispensers; release method is determined by `non_player_spawn_mode`

## Creative Capture Stick

- Captures entities along the player's line of sight at any distance
- Produces a Bio Container after capture and puts it into the inventory
- Stack limit 1, not craftable

### Bio Container Icons

The item only uses `assets/entitysnapper/textures/item/bio_container.png` when it has no entity data.
When it holds an entity, it uses the texture at the path below instead and no longer uses the empty-state texture.

The icon is looked up by entity registry ID at `assets/entitysnapper/textures/technical_entity_texture/<modid>/<entityid>.png`,
falling back to `assets/entitysnapper/textures/technical_entity_texture/default_texture.png` when not found.

## Configuration

On first launch, a config file is generated at `config/entitysnapper-server.toml`. Changes take effect immediately upon saving.

### Blacklist / Whitelist (mutually exclusive)

- Blacklist is enabled by default, whitelist is disabled by default
- If both are enabled at the same time, they are automatically reset to default values while all other configs remain unchanged
- Supports wildcards and tags:
    - `minecraft:zombie` — exact match
    - `modid:*` — matches all entities of an entire mod
    - `modid:*abc*` — name contains abc
    - `*c*:entityid` — namespace wildcard
    - `#modid:entityid` — tag match
    - `#modid:*` — all tags of an entire mod

### Capture Toggles

- `allow_normal_snapper` — whether the Entity Snapper can be used, default on
- `allow_player` — whether players can be captured, default off
- `allow_technical_entity` — whether technical entities can be captured, default on

### Dispenser Use Mode
- `non_player_spawn_mode` — release method when a Bio Container is used by non-player sources such as dispensers: `STATIC` (stationary, default) or `LAUNCH` (launch)

## Development Environment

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