package mccfk.entitysnapper.java.capture;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import mccfk.entitysnapper.java.staging.StagingArea;

public final class CaptureService {

    private CaptureService() {
    }

    public static CapturedEntity serialize(Entity entity) {
        CompoundTag tag = new CompoundTag();
        entity.saveWithoutId(tag);
        return CapturedEntity.forAnimal(entity.getType(), tag);
    }

    public static Entity release(ServerLevel level, CapturedEntity captured, Vec3 pos, float yRot, float xRot) {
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
        Entity entity = EntityType.create(tag, level).orElse(null);
        if (entity == null) {
            return null;
        }
        entity.moveTo(pos.x, pos.y, pos.z, yRot, xRot);
        level.addFreshEntity(entity);
        return entity;
    }
}