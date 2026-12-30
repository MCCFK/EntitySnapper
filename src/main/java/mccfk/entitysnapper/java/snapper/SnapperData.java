package mccfk.entitysnapper.java.snapper;

import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.staging.StagingArea;

public final class SnapperData {

    private SnapperData() {
    }

    public static CapturedEntity serialize(Entity entity) {
        CompoundTag tag = new CompoundTag();
        entity.saveWithoutId(tag);
        tag.putUUID("UUID", entity.getUUID());
        return CapturedEntity.forAnimal(entity.getType(), tag);
    }

    public static CapturedEntity forPlayer(ServerPlayer player) {
        return CapturedEntity.forPlayer(player.getUUID());
    }

    public static Entity restore(ServerLevel level, CapturedEntity captured, Vec3 pos, float yRot, float xRot) {
        if (captured.player()) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(captured.data().getUUID("PlayerUUID"));
            if (player == null) {
                return null;
            }
            StagingArea.releaseFromStaging(player, pos, yRot, xRot);
            return player;
        }
        EntityType<?> type = captured.resolveType();
        if (type == null) {
            return null;
        }
        CompoundTag tag = captured.data().copy();
        tag.putString("id", captured.entityType());
        UUID uuid = tag.hasUUID("UUID") ? tag.getUUID("UUID") : UUID.randomUUID();
        tag.putUUID("UUID", uuid);
        Entity entity = EntityType.create(tag, level).orElse(null);
        if (entity == null) {
            return null;
        }
        entity.setUUID(uuid);
        entity.moveTo(pos.x, pos.y, pos.z, yRot, xRot);
        if (!level.addFreshEntity(entity)) {
            return null;
        }
        return entity;
    }
}
