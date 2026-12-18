package mccfk.entitysnapper.java.capture;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

public final class EntityCatalog {

    public static final int STACK_PER_ENTITY = 64;
    public static final int SLOTS_PER_SHULKER_BOX = 27;
    public static final int PER_BOX = STACK_PER_ENTITY * SLOTS_PER_SHULKER_BOX;

    public enum Category {
        FRIENDLY,
        NEUTRAL,
        HOSTILE,
        TECHNICAL
    }

    public record Entry(EntityType<?> type, ResourceLocation id, Category category) {
    }

    private static final Set<String> FRIENDLY = names(
            "allay", "bat", "chicken", "cod", "copper_golem", "cow", "happy_ghast", "donkey",
            "frog", "glow_squid", "horse", "mooshroom", "armadillo", "mule", "parrot", "pig",
            "rabbit", "salmon", "sheep", "skeleton_horse", "zombie_horse", "squid", "strider",
            "tadpole", "tropical_fish", "turtle", "wandering_trader", "sniffer", "camel",
            "camel_husk", "axolotl", "cat", "ocelot", "snow_golem", "villager", "sulfur_slime",
            "pufferfish", "goat");

    private static final Set<String> NEUTRAL = names(
            "enderman", "piglin", "spider", "cave_spider", "zombified_piglin", "creaking", "bee",
            "dolphin", "fox", "iron_golem", "llama", "wolf", "panda", "polar_bear", "nautilus",
            "zombie_nautilus", "trader_llama");

    private static final Set<String> HOSTILE = names(
            "blaze", "breeze", "creeper", "drowned", "elder_guardian", "endermite", "evoker",
            "ghast", "guardian", "hoglin", "husk", "magma_cube", "phantom", "pillager", "ravager",
            "shulker", "silverfish", "skeleton", "bogged", "slime", "stray", "vex", "vindicator",
            "warden", "witch", "wither_skeleton", "piglin_brute", "zombie", "zombie_villager",
            "zoglin", "ender_dragon", "wither", "parched", "illusioner");

    private static final Set<String> TECHNICAL = names(
            "player", "mannequin", "armor_stand", "interaction", "marker", "area_effect_cloud",
            "lightning_bolt", "end_crystal", "tnt", "arrow", "spectral_arrow", "potion",
            "experience_orb", "experience_bottle", "minecart", "chest_minecart",
            "hopper_minecart", "furnace_minecart", "tnt_minecart", "command_block_minecart",
            "spawner_minecart", "boat", "chest_boat", "item", "item_frame", "glow_item_frame",
            "firework_rocket", "fishing_bobber", "leash_knot", "painting",
            "eye_of_ender", "ender_pearl", "ender_eye", "snowball", "egg", "shulker_bullet",
            "llama_spit", "dragon_fireball", "fireball", "small_fireball", "wither_skull",
            "trident", "giant");

    private static volatile Map<Category, List<Entry>> cache;

    private EntityCatalog() {
    }

    private static Set<String> names(String... values) {
        Set<String> set = new LinkedHashSet<>();
        for (String value : values) {
            set.add(value);
        }
        return set;
    }

    public static Category categoryOf(ResourceLocation id) {
        String path = id.getPath();
        if (FRIENDLY.contains(path)) {
            return Category.FRIENDLY;
        }
        if (NEUTRAL.contains(path)) {
            return Category.NEUTRAL;
        }
        if (HOSTILE.contains(path)) {
            return Category.HOSTILE;
        }
        return Category.TECHNICAL;
    }

    public static Map<Category, List<Entry>> catalog() {
        Map<Category, List<Entry>> result = cache;
        if (result != null) {
            return result;
        }
        Map<Category, List<Entry>> built = new LinkedHashMap<>();
        for (Category category : Category.values()) {
            built.put(category, new ArrayList<>());
        }
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (id == null || !id.getNamespace().equals("minecraft")) {
                continue;
            }
            Category category = categoryOf(id);
            built.get(category).add(new Entry(type, id, category));
        }
        for (List<Entry> list : built.values()) {
            list.sort(Comparator.comparing(entry -> entry.id().toString()));
        }
        Map<Category, List<Entry>> immutable = new LinkedHashMap<>();
        for (Map.Entry<Category, List<Entry>> mapEntry : built.entrySet()) {
            immutable.put(mapEntry.getKey(), List.copyOf(mapEntry.getValue()));
        }
        cache = immutable;
        return immutable;
    }

    public static int boxCount(int entityCount) {
        if (entityCount <= 0) {
            return 0;
        }
        return (entityCount + SLOTS_PER_SHULKER_BOX - 1) / SLOTS_PER_SHULKER_BOX;
    }
}