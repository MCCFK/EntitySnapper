package mccfk.entitysnapper.java.capture;

import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import mccfk.entitysnapper.java.config.LaunchMode;

public record CapturedEntity(String entityType, CompoundTag data, boolean player, CaptureSettings settings) {

    public static final Codec<CapturedEntity> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.fieldOf("entity_type").forGetter(CapturedEntity::entityType),
            CompoundTag.CODEC.fieldOf("data").forGetter(CapturedEntity::data),
            Codec.BOOL.fieldOf("player").forGetter(CapturedEntity::player),
            CaptureSettings.CODEC.optionalFieldOf("settings", CaptureSettings.DEFAULT).forGetter(CapturedEntity::settings)
    ).apply(inst, CapturedEntity::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CapturedEntity> STREAM_CODEC = StreamCodec.of(
            (buf, captured) -> {
                buf.writeUtf(captured.entityType(), 32767);
                buf.writeNbt(captured.data());
                buf.writeBoolean(captured.player());
                CaptureSettings.STREAM_CODEC.encode(buf, captured.settings());
            },
            buf -> new CapturedEntity(
                    buf.readUtf(32767),
                    buf.readNbt(),
                    buf.readBoolean(),
                    CaptureSettings.STREAM_CODEC.decode(buf)));

    public static CapturedEntity forAnimal(EntityType<?> type, CompoundTag data) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return new CapturedEntity(id == null ? "minecraft:pig" : id.toString(), data, false, CaptureSettings.DEFAULT);
    }

    public static CapturedEntity forPlayer(UUID uuid) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("PlayerUUID", uuid);
        return new CapturedEntity("minecraft:player", tag, true, CaptureSettings.DEFAULT);
    }

    public EntityType<?> resolveType() {
        ResourceLocation id = ResourceLocation.tryParse(entityType);
        if (id == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            return null;
        }
        return BuiltInRegistries.ENTITY_TYPE.get(id);
    }

    public CapturedEntity withSettings(CaptureSettings newSettings) {
        return new CapturedEntity(entityType, data, player, newSettings);
    }

    public static final String[] INSTANCE_KEYS = { "UUID", "Pos", "Motion", "Rotation", "FallDistance", "Fire", "Air", "PortalCooldown", "HurtTime", "HurtByTimestamp", "DeathTime", "TicksFrozen", "Age", "InLove", "Health" };

    public CapturedEntity normalized() {
        CompoundTag tag = data.copy();
        for (String key : INSTANCE_KEYS) {
            tag.remove(key);
        }
        return new CapturedEntity(entityType, tag, player, settings);
    }

    public static final double DEFAULT_LAUNCH_SPEED = 1.5;

    public static final double MAX_LAUNCH_SPEED_LIMIT = 200.0;

    public static final int DEFAULT_DESPAWN_SECONDS = -1;

    public record CaptureSettings(boolean aiEnabled, LaunchMode launchMode, double startSpeed, double acceleration,
            double fixedSpeed, double maxSpeed, int despawnSeconds) {

        public static final CaptureSettings DEFAULT = new CaptureSettings(true, LaunchMode.INSTANT,
                DEFAULT_LAUNCH_SPEED, DEFAULT_LAUNCH_SPEED, DEFAULT_LAUNCH_SPEED, MAX_LAUNCH_SPEED_LIMIT,
                DEFAULT_DESPAWN_SECONDS);

        public static final Codec<CaptureSettings> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.BOOL.optionalFieldOf("ai_enabled", true).forGetter(CaptureSettings::aiEnabled),
                LaunchMode.CODEC.optionalFieldOf("launch_mode", LaunchMode.INSTANT).forGetter(CaptureSettings::launchMode),
                Codec.DOUBLE.optionalFieldOf("start_speed", DEFAULT_LAUNCH_SPEED).forGetter(CaptureSettings::startSpeed),
                Codec.DOUBLE.optionalFieldOf("acceleration", DEFAULT_LAUNCH_SPEED).forGetter(CaptureSettings::acceleration),
                Codec.DOUBLE.optionalFieldOf("fixed_speed", DEFAULT_LAUNCH_SPEED).forGetter(CaptureSettings::fixedSpeed),
                Codec.DOUBLE.optionalFieldOf("max_speed", MAX_LAUNCH_SPEED_LIMIT).forGetter(CaptureSettings::maxSpeed),
                Codec.INT.optionalFieldOf("despawn_seconds", DEFAULT_DESPAWN_SECONDS).forGetter(CaptureSettings::despawnSeconds)
        ).apply(inst, CaptureSettings::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, CaptureSettings> STREAM_CODEC =
                StreamCodec.of(
                        (buf, settings) -> {
                            buf.writeBoolean(settings.aiEnabled());
                            buf.writeVarInt(settings.launchMode().ordinal());
                            buf.writeDouble(settings.startSpeed());
                            buf.writeDouble(settings.acceleration());
                            buf.writeDouble(settings.fixedSpeed());
                            buf.writeDouble(settings.maxSpeed());
                            buf.writeVarInt(settings.despawnSeconds());
                        },
                        buf -> new CaptureSettings(
                                buf.readBoolean(),
                                LaunchMode.byOrdinal(buf.readVarInt()),
                                buf.readDouble(),
                                buf.readDouble(),
                                buf.readDouble(),
                                buf.readDouble(),
                                buf.readVarInt()));

        public CaptureSettings normalized() {
            return new CaptureSettings(
                    aiEnabled,
                    launchMode,
                    clamp(startSpeed, 0.0, MAX_LAUNCH_SPEED_LIMIT),
                    clamp(acceleration, 0.0, MAX_LAUNCH_SPEED_LIMIT),
                    clamp(fixedSpeed, 0.0, MAX_LAUNCH_SPEED_LIMIT),
                    clamp(maxSpeed, 0.0, MAX_LAUNCH_SPEED_LIMIT),
                    despawnSeconds < -1 ? DEFAULT_DESPAWN_SECONDS : despawnSeconds
            );
        }

        private static double clamp(double value, double min, double max) {
            if (Double.isNaN(value)) {
                return min;
            }
            return Math.max(min, Math.min(max, value));
        }
    }
}