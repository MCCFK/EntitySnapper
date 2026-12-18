package mccfk.entitysnapper.java.config;

import java.util.List;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public final class SnapperConfig {

    public static final boolean DEFAULT_BLACKLIST_ENABLED = true;
    public static final boolean DEFAULT_WHITELIST_ENABLED = false;
    public static final boolean DEFAULT_ALLOW_NORMAL_SNAPPER = true;
    public static final boolean DEFAULT_ALLOW_PLAYER = false;
    public static final boolean DEFAULT_ALLOW_TECHNICAL_ENTITY = true;

    public static final ModConfigSpec SPEC;
    private static final SnapperConfig INSTANCE;

    static {
        Pair<SnapperConfig, ModConfigSpec> pair = new ModConfigSpec.Builder().configure(SnapperConfig::new);
        INSTANCE = pair.getLeft();
        SPEC = pair.getRight();
    }

    private final ModConfigSpec.BooleanValue blacklistEnabled;
    private final ModConfigSpec.BooleanValue whitelistEnabled;
    private final ModConfigSpec.ConfigValue<List<? extends String>> blacklist;
    private final ModConfigSpec.ConfigValue<List<? extends String>> whitelist;
    private final ModConfigSpec.BooleanValue allowNormalSnapper;
    private final ModConfigSpec.BooleanValue allowPlayer;
    private final ModConfigSpec.BooleanValue allowTechnicalEntity;
    private final ModConfigSpec.EnumValue<NonPlayerSpawnMode> nonPlayerSpawnMode;

    private SnapperConfig(ModConfigSpec.Builder builder) {
        builder.push("blacklist");
        blacklistEnabled = builder
                .comment("Enable the blacklist. On by default.",
                        "启用黑名单。默认开启。",
                        "Mutually exclusive with the whitelist. On config load or reload, if both are enabled, only these two toggles reset to defaults; all other settings are left unchanged.",
                        "与白名单互斥。加载或重载时若两者同时开启，只会把这两个开关重置为默认值，其余配置保持不变。")
                .define("enabled", DEFAULT_BLACKLIST_ENABLED);
        blacklist = builder
                .comment("Entity IDs to block. Supports wildcards and tags.",
                        "黑名单实体 id。支持通配符与标签。",
                        "Examples: minecraft:zombie | modid:* | modid:*abc* | *c*:entityid | #modid:entityid | #modid:*",
                        "示例：minecraft:zombie | modid:* | modid:*abc* | *c*:entityid | #modid:entityid | #modid:*")
                .defineListAllowEmpty(List.of("entries"), List.of(), o -> o instanceof String);
        builder.pop();

        builder.push("whitelist");
        whitelistEnabled = builder
                .comment("Enable the whitelist. Off by default.",
                        "启用白名单。默认关闭。",
                        "Mutually exclusive with the blacklist. On config load or reload, if both are enabled, only these two toggles reset to defaults; all other settings are left unchanged.",
                        "与黑名单互斥。加载或重载时若两者同时开启，只会把这两个开关重置为默认值，其余配置保持不变。")
                .define("enabled", DEFAULT_WHITELIST_ENABLED);
        whitelist = builder
                .comment("Entity IDs to allow. Supports wildcards and tags.",
                        "白名单实体 id。支持通配符与标签。",
                        "Examples: minecraft:zombie | modid:* | modid:*abc* | *c*:entityid | #modid:entityid | #modid:*",
                        "示例：minecraft:zombie | modid:* | modid:*abc* | *c*:entityid | #modid:entityid | #modid:*")
                .defineListAllowEmpty(List.of("entries"), List.of(), o -> o instanceof String);
        builder.pop();

        builder.push("normal_snapper");
        allowNormalSnapper = builder
                .comment("Master switch controlling whether the Entity Snapper can capture entities. On by default.",
                        "实体捕捉器是否允许捕捉实体。默认开启。",
                        "When disabled, the Entity Snapper cannot capture any entities. The child toggles below (player, technical entities) have no effect.",
                        "关闭时实体捕捉器无法捕捉实体，下面的玩家开关与技术性实体开关都不生效。")
                .define("allow_normal_snapper", DEFAULT_ALLOW_NORMAL_SNAPPER);
        allowPlayer = builder
                .comment("Child toggle: allow the Entity Snapper to capture players. Off by default.",
                        "实体捕捉器是否允许捕捉玩家。默认关闭。",
                        "Only takes effect when allow_normal_snapper is enabled.",
                        "仅在 allow_normal_snapper 为 true 时生效。")
                .define("allow_player", DEFAULT_ALLOW_PLAYER);
        allowTechnicalEntity = builder
                .comment("Child toggle: allow the Entity Snapper to capture technical entities. Off by default.",
                        "实体捕捉器是否允许捕捉技术性实体。默认关闭。",
                        "Only takes effect when allow_normal_snapper is enabled.",
                        "仅在 allow_normal_snapper 为 true 时生效。")
                .define("allow_technical_entity", DEFAULT_ALLOW_TECHNICAL_ENTITY);
        builder.pop();

        builder.push("bio_container");
        nonPlayerSpawnMode = builder
                .comment("How a Bio Container releases an entity when used by a non-player source such as a dispenser.",
                        "生物容器被发射器等非玩家来源使用时释放实体的方式。",
                        "STATIC: spawn at the block position without motion. LAUNCH: throw the entity along the source direction.",
                        "STATIC：在方块位置静止生成。LAUNCH：沿来源方向射出实体。")
                .defineEnum("non_player_spawn_mode", NonPlayerSpawnMode.STATIC);
        builder.pop();
    }

    public static SnapperConfig get() {
        return INSTANCE;
    }

    public boolean blacklistEnabled() {
        return blacklistEnabled.get();
    }

    public boolean whitelistEnabled() {
        return whitelistEnabled.get();
    }

    public List<? extends String> blacklistEntries() {
        return blacklist.get();
    }

    public List<? extends String> whitelistEntries() {
        return whitelist.get();
    }

    public boolean allowNormalSnapper() {
        return allowNormalSnapper.get();
    }

    public boolean allowPlayer() {
        return allowNormalSnapper.get() && allowPlayer.get();
    }

    public boolean allowTechnicalEntity() {
        return allowNormalSnapper.get() && allowTechnicalEntity.get();
    }

    public NonPlayerSpawnMode nonPlayerSpawnMode() {
        return nonPlayerSpawnMode.get();
    }

    public ModConfigSpec.BooleanValue rawBlacklistEnabled() {
        return blacklistEnabled;
    }

    public ModConfigSpec.BooleanValue rawWhitelistEnabled() {
        return whitelistEnabled;
    }

    public ModConfigSpec.BooleanValue rawAllowNormalSnapper() {
        return allowNormalSnapper;
    }

    public ModConfigSpec.BooleanValue rawAllowPlayer() {
        return allowPlayer;
    }

    public ModConfigSpec.BooleanValue rawAllowTechnicalEntity() {
        return allowTechnicalEntity;
    }

    public ModConfigSpec.ConfigValue<List<? extends String>> rawBlacklistEntries() {
        return blacklist;
    }

    public ModConfigSpec.ConfigValue<List<? extends String>> rawWhitelistEntries() {
        return whitelist;
    }
}