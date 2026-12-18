package mccfk.entitysnapper.java.capture;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.dimension.end.EndDragonFight;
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

    public static boolean removeFromWorld(Entity entity) {
        if (entity instanceof EnderDragon dragon && dragon.level() instanceof ServerLevel level) {
            if (level.getDragons().contains(dragon)) {
                EndDragonFight fight = dragon.getDragonFight();
                if (fight != null) {
                    fight.setDragonKilled(dragon);
                    markDragonKilled(fight);
                }
            }
        }
        strip(entity);
        return entity.isRemoved();
    }

    private static void markDragonKilled(EndDragonFight fight) {
        for (String name : new String[] { "dragonKilled", "t" }) {
            try {
                Field field = EndDragonFight.class.getDeclaredField(name);
                if (field.getType() != boolean.class) {
                    continue;
                }
                field.setAccessible(true);
                field.setBoolean(fight, true);
                return;
            } catch (ReflectiveOperationException ignored) {
                continue;
            }
        }
    }

    private static void strip(Entity entity) {
        entity.stopRiding();
        List<Entity> passengers = new ArrayList<>(entity.getPassengers());
        entity.ejectPassengers();
        for (Entity passenger : passengers) {
            passenger.discard();
        }
        entity.discard();
        if (!entity.isRemoved()) {
            entity.setRemoved(RemovalReason.DISCARDED);
        }
        if (!entity.isRemoved()) {
            entity.setRemoved(RemovalReason.KILLED);
        }
        if (!entity.isRemoved()) {
            entity.setRemoved(RemovalReason.UNLOADED_WITH_PLAYER);
        }
    }

    public static Entity release(ServerLevel level, CapturedEntity captured, Vec3 pos, float yRot, float xRot) {
        return release(level, captured, pos, yRot, xRot, null, null);
    }

    public static Entity release(ServerLevel level, CapturedEntity captured, Vec3 pos, float yRot, float xRot,
            Vec3 launchDirection, Vec3 initialVelocity) {
        CapturedEntity.CaptureSettings settings = captured.settings();
        boolean launched = launchDirection != null && initialVelocity != null;
        if (!launched) {
            Vec3 look = new Vec3(-net.minecraft.util.Mth.sin(yRot * (float) (Math.PI / 180.0)), 0.0,
                    net.minecraft.util.Mth.cos(yRot * (float) (Math.PI / 180.0)));
            launchDirection = look;
            initialVelocity = Vec3.ZERO;
        }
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
        tag.remove("UUID");
        tag.remove("NoAI");
        Entity entity = EntityType.create(tag, level).orElse(null);
        if (entity == null) {
            return null;
        }
        entity.setUUID(UUID.randomUUID());
        entity.moveTo(pos.x, pos.y, pos.z, yRot, xRot);
        if (!level.addFreshEntity(entity)) {
            return null;
        }
        if (!settings.aiEnabled()) {
            TechnicalEntities.disableAi(entity);
        }
        LaunchMotion.track(level, entity, settings, launchDirection, launched);
        return entity;
    }
}