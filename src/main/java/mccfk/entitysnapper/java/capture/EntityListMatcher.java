package mccfk.entitysnapper.java.capture;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

public final class EntityListMatcher {

    private EntityListMatcher() {
    }

    public static boolean matchesAny(EntityType<?> type, List<? extends String> patterns, MinecraftServer server) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if (id == null) {
            return false;
        }
        for (String raw : patterns) {
            String pattern = raw == null ? "" : raw.trim();
            if (pattern.isEmpty()) {
                continue;
            }
            if (pattern.startsWith("#")) {
                if (matchesTag(type, pattern.substring(1), server)) {
                    return true;
                }
            } else if (matchesWildcard(id.toString(), pattern)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesTag(EntityType<?> type, String tagBody, MinecraftServer server) {
        ResourceLocation tagId = ResourceLocation.tryParse(tagBody);
        if (tagId == null) {
            return false;
        }
        TagKey<EntityType<?>> key = TagKey.create(BuiltInRegistries.ENTITY_TYPE.key(), tagId);
        Holder<EntityType<?>> holder = type.builtInRegistryHolder();
        if (holder.is(key)) {
            return true;
        }
        if (server != null) {
            return server.registryAccess()
                    .lookupOrThrow(net.minecraft.core.registries.Registries.ENTITY_TYPE)
                    .get(key)
                    .map(named -> named.stream().anyMatch(h -> h.value() == type))
                    .orElse(false);
        }
        return false;
    }

    public static boolean matchesWildcard(String id, String pattern) {
        if (pattern.indexOf('*') < 0) {
            return id.equals(pattern);
        }
        return getOrCompile(pattern).matcher(id).matches();
    }

    private static final Map<String, Pattern> PATTERN_CACHE = new HashMap<>();

    private static synchronized Pattern getOrCompile(String pattern) {
        Pattern cached = PATTERN_CACHE.get(pattern);
        if (cached != null) {
            return cached;
        }
        Pattern compiled = Pattern.compile(wildcardToRegex(pattern));
        PATTERN_CACHE.put(pattern, compiled);
        return compiled;
    }

    private static String wildcardToRegex(String pattern) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '*') {
                sb.append(".*");
            } else if ("\\.[]{}()+-^$|?".indexOf(c) >= 0) {
                sb.append('\\').append(c);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}