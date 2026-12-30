# EntitySnapper
## 实体捕捉器

一个简单的 Minecraft 模组，允许你把大部分实体装进物品里带走。右键实体捕捉实体，右键空气或方块释放实体。

## 物品

| 物品 | 说明                  |
|------|---------------------|
| 实体捕捉器 | 生存模式可用，受黑白名单与其他配置限制 |
| 创造实体捕捉器 | 仅创造模式可用，啥都能抓，不可堆叠   |
| 创造捕捉棍 | 仅创造模式可用，沿视线捕捉实体（最远 512 格），按配置生成生物容器、实体捕捉器或创造实体捕捉器，不可堆叠 |
| 一次性实体容器 | 存放一个被捕捉的实体，不可合成，即下文生物容器 |
| 实体展示台 | 16x2x16 扁平底座方块，将槽内物品中的实体模型展示在方块上方 |

## 生物容器

生物容器存放一个被捕捉的实体，不可合成，不能用常规方法获取，相当于是一个能生成有数据的实体的刷怪蛋。

- 堆叠上限 64，但只有数据完全相同的容器才会堆叠
- 站立右键使用：在视线落点静止放置实体
- 潜行右键使用：向面前发射实体
- 左键打开配置界面，可配置：
  - 实体AI：启用 / 移除
  - 发射速度模式：一次性加速、持续加速-累加、持续加速-固定
  - 一次性加速：速度（m/s）
  - 持续加速-累加：初始速度（m/s）、加速度（m/s²）
  - 持续加速-固定：速度（m/s），匀速运动
  - 最大速度（m/s，上限 200）
  - 自动消失的时间（s，默认 -1，表示不自动消失）
- 生存模式每用一次消耗一个，创造模式可无限放出实体
- 可被发射器使用，释放方式由 `non_player_spawn_mode` 决定

## 创造捕捉棍

- 仅创造获取，可捕捉全部实体，不受黑白名单限制
- 左键打开配置界面，右键捕捉视线内的实体（最远 512 格）
- 可配置捕捉后生成：实体容器（生物容器）、实体捕捉器、创造实体捕捉器
- 可编辑生成的实体容器默认配置（与生物容器配置项一致）
- 可一键获取全部原版实体（独立获取或嵌套进一个容器）
- 堆叠上限 1，不可合成

### 生物容器图标

物品本身仅在无实体数据时使用 `assets/entitysnapper/textures/item/bio_container.png`，
存有实体时改用下方路径的贴图，不再使用无实体状态的贴图。一次性实体容器同样适用该规则。

图标按实体注册 ID 查找 `assets/entitysnapper/textures/technical_entity_texture/<modid>/<entityid>.png`，
找不到时回退到 `assets/entitysnapper/textures/technical_entity_texture/default_texture.png`。

## 实体展示台

- 碰撞箱 16x2x16，右键方块（空手或手持物品）打开界面
- 界面包含 1 个展示槽，仅可放入含实体的实体捕捉器、创造实体捕捉器、生物容器
- 将槽内实体模型展示在方块上方，破坏方块时掉落槽内物品
- 右上角齿轮按钮打开设置界面覆盖，可配置：
  - XYZ 偏移、XYZ 缩放、XYZ 旋转、光照强度（-1 跟随环境）
  - 滑动条范围：偏移 -1 ~ 1、缩放 0 ~ 2、旋转 -360 ~ 360、光照 -1 ~ 15
  - 输入框范围：偏移与缩放 ±512、旋转 ±360，超出范围自动截断
  - 保存、恢复默认、取消；未保存直接退出时弹窗确认
- 左侧提供实时模型预览（拖拽旋转视角、滚轮缩放），点击分组或轴向时显示三轴 Gizmo（移动箭头、缩放手柄、旋转圆环），可直接拖拽编辑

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
| Creative Capture Stick | Creative mode only, captures entities along your line of sight (up to 512 blocks), produces a Bio Container, Entity Snapper, or Creative Entity Snapper based on its configuration, not stackable |
| Single-use Entity Container | Holds one captured entity, not craftable, see Bio Container below |
| Physical Display Stand | 16x2x16 flat base block that displays the entity model from the item in its slot above the block |

## Bio Container

A Bio Container holds one captured entity. It is not craftable and cannot be obtained through normal means—essentially a spawn egg that can spawn an entity with data.

- Stack limit 64, but only containers with completely identical data will stack
- Right-click while standing: places the entity stationary at the point of sight
- Sneak + right-click: launches the entity forward
- Left-click to open the config screen, where you can configure:
  - Entity AI: enabled / removed
  - Launch velocity mode: Instant Boost, Continuous Acceleration (Cumulative), Continuous Acceleration (Fixed)
  - Instant Boost: speed (m/s)
  - Continuous Acceleration (Cumulative): initial speed (m/s), acceleration (m/s²)
  - Continuous Acceleration (Fixed): speed (m/s), constant velocity motion
  - Maximum speed (m/s, up to 200)
  - Time until automatic despawn (s, default -1, meaning never despawn)
- Consumed on each use in survival mode; can spawn entities indefinitely in creative mode
- Can be used by dispensers; release method is determined by `non_player_spawn_mode`

## Creative Capture Stick

- Creative mode only, can capture all entities, unaffected by blacklist/whitelist restrictions
- Left-click to open the configuration screen, right-click to capture an entity along your line of sight (up to 512 blocks)
- Configurable capture result: Bio Container (Entity Container), Entity Snapper, or Creative Entity Snapper
- Editable default configuration for generated Entity Containers (same options as Bio Container)
- One-click grant of all vanilla entities (individually or nested inside a single container)
- Stack limit 1, not craftable

### Bio Container Icons

The item only uses `assets/entitysnapper/textures/item/bio_container.png` when it has no entity data.
When it holds an entity, it uses the texture at the path below instead and no longer uses the empty-state texture.
The same rule applies to the Single-use Entity Container.

The icon is looked up by entity registry ID at `assets/entitysnapper/textures/technical_entity_texture/<modid>/<entityid>.png`,
falling back to `assets/entitysnapper/textures/technical_entity_texture/default_texture.png` when not found.

## Physical Display Stand

- 16x2x16 collision box; right-click the block (empty-handed or holding an item) to open its screen
- The screen has 1 display slot that only accepts an Entity Snapper, Creative Entity Snapper, or Bio Container holding an entity
- Displays the entity model from the slot above the block; breaking the block drops the stored item
- Top-right gear button opens an overlay settings screen with:
  - XYZ offset, XYZ scale, XYZ rotation, and light level (-1 follows ambient light)
  - Slider ranges: offset -1 ~ 1, scale 0 ~ 2, rotation -360 ~ 360, light -1 ~ 15
  - Input box ranges: offset and scale ±512, rotation ±360; out-of-range values are clamped
  - Save, Reset to Default, Cancel; a confirmation popup appears when exiting with unsaved changes
- Left side provides a live model preview (drag to rotate the view, scroll to zoom); clicking a group or an axis shows a three-axis Gizmo (move arrows, scale handles, rotation rings) that can be dragged to edit values directly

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