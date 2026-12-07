package mccfk.entitysnapper.java.staging;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import mccfk.entitysnapper.java.EntitySnapper;

public final class StagingArea {

    public static final ResourceKey<Level> DIMENSION =
            ResourceKey.create(Registries.DIMENSION,
                    ResourceLocation.fromNamespaceAndPath(EntitySnapper.MODID, "capture_staging_area"));

    private static final int SLOT_SPACING = 1000;
    private static final double STAGING_Y = 16.0D;

    private static final Map<UUID, Vec3> RETURN_POSITIONS = new HashMap<>();
    private static final Map<UUID, ResourceKey<Level>> RETURN_DIMENSIONS = new HashMap<>();
    private static final Map<UUID, Vec3> STAGING_POSITIONS = new HashMap<>();
    private static int nextSlot = 0;

    private StagingArea() {
    }

    public static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(StagingArea::onPlayerClone);
        NeoForge.EVENT_BUS.addListener(StagingArea::onServerTick);
    }

    public static void moveToStaging(ServerPlayer player) {
        ServerLevel staging = player.getServer().getLevel(DIMENSION);
        if (staging == null) {
            return;
        }
        RETURN_POSITIONS.put(player.getUUID(), player.position());
        RETURN_DIMENSIONS.put(player.getUUID(), player.level().dimension());
        Vec3 spot = allocateSpot(player.getUUID());
        STAGING_POSITIONS.put(player.getUUID(), spot);
        player.teleportTo(staging, spot.x, spot.y, spot.z, RelativeMovement.ROTATION, player.getYRot(), player.getXRot());
        player.setNoGravity(true);
        player.setDeltaMovement(Vec3.ZERO);
    }

    public static void releaseFromStaging(ServerPlayer player, Vec3 pos, float yRot, float xRot) {
        ResourceKey<Level> backDim = RETURN_DIMENSIONS.get(player.getUUID());
        ServerLevel target = backDim == null ? null : player.getServer().getLevel(backDim);
        if (target == null) {
            target = player.getServer().overworld();
        }
        player.setNoGravity(false);
        player.teleportTo(target, pos.x, pos.y, pos.z, RelativeMovement.ROTATION, yRot, xRot);
        RETURN_POSITIONS.remove(player.getUUID());
        RETURN_DIMENSIONS.remove(player.getUUID());
        STAGING_POSITIONS.remove(player.getUUID());
    }

    private static Vec3 allocateSpot(UUID uuid) {
        for (Map.Entry<UUID, Vec3> entry : STAGING_POSITIONS.entrySet()) {
            if (entry.getKey().equals(uuid)) {
                return entry.getValue();
            }
        }
        int slot = nextSlot++;
        return new Vec3(slot * SLOT_SPACING, STAGING_Y, slot * SLOT_SPACING);
    }

    private static void onPlayerClone(PlayerEvent.Clone event) {
        UUID uuid = event.getOriginal().getUUID();
        if (RETURN_DIMENSIONS.containsKey(uuid) && event.getEntity() instanceof ServerPlayer fresh) {
            ServerLevel staging = fresh.getServer().getLevel(DIMENSION);
            Vec3 spot = STAGING_POSITIONS.getOrDefault(uuid, new Vec3(0.0D, STAGING_Y, 0.0D));
            if (staging != null) {
                fresh.setNoGravity(true);
                fresh.teleportTo(staging, spot.x, spot.y, spot.z, RelativeMovement.ROTATION, 0.0F, 0.0F);
            }
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        for (UUID uuid : new ArrayList<>(STAGING_POSITIONS.keySet())) {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(uuid);
            if (player == null) {
                removePlayer(uuid);
                continue;
            }
            if (!player.level().dimension().equals(DIMENSION)) {
                removePlayer(uuid);
                continue;
            }
            Vec3 spot = STAGING_POSITIONS.get(uuid);
            if (player.position().distanceToSqr(spot) > 1.0E-4) {
                player.setPos(spot.x, spot.y, spot.z);
            }
            player.setDeltaMovement(Vec3.ZERO);
        }
    }

    private static void removePlayer(UUID uuid) {
        RETURN_POSITIONS.remove(uuid);
        RETURN_DIMENSIONS.remove(uuid);
        STAGING_POSITIONS.remove(uuid);
    }
}