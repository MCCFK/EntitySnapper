package mccfk.entitysnapper.java.capture;

import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

public record CapturedEntity(String entityType, CompoundTag data, boolean player) {

    public static final Codec<CapturedEntity> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.fieldOf("entity_type").forGetter(CapturedEntity::entityType),
            CompoundTag.CODEC.fieldOf("data").forGetter(CapturedEntity::data),
            Codec.BOOL.fieldOf("player").forGetter(CapturedEntity::player)
    ).apply(inst, CapturedEntity::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CapturedEntity> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            CapturedEntity::entityType,
            ByteBufCodecs.COMPOUND_TAG,
            CapturedEntity::data,
            ByteBufCodecs.BOOL,
            CapturedEntity::player,
            CapturedEntity::new
    );

    public static CapturedEntity forAnimal(EntityType<?> type, CompoundTag data) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return new CapturedEntity(id == null ? "minecraft:pig" : id.toString(), data, false);
    }

    public static CapturedEntity forPlayer(UUID uuid) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("PlayerUUID", uuid);
        return new CapturedEntity("minecraft:player", tag, true);
    }

    public EntityType<?> resolveType() {
        ResourceLocation id = ResourceLocation.tryParse(entityType);
        if (id == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            return null;
        }
        return BuiltInRegistries.ENTITY_TYPE.get(id);
    }
}