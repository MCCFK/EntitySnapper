package mccfk.entitysnapper.java.capture;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import mccfk.entitysnapper.java.config.LaunchMode;

@EventBusSubscriber(modid = mccfk.entitysnapper.java.EntitySnapper.MODID)
public final class LaunchMotion {

    private static final int TICKS_PER_SECOND = 20;

    private record Tracked(Entity entity, boolean disableAi, boolean launched, LaunchMode mode, double directionX,
            double directionY, double directionZ, double startSpeed, double acceleration, double elapsedTicks,
            double fixedSpeed, double maxSpeed, double vx, double vy, double vz, long despawnTick,
            double anchorX, double anchorY, double anchorZ) {

        Tracked withStep(double elapsedTicks, double vx, double vy, double vz, double anchorX, double anchorY,
                double anchorZ) {
            return new Tracked(entity, disableAi, launched, mode, directionX, directionY, directionZ, startSpeed,
                    acceleration, elapsedTicks, fixedSpeed, maxSpeed, vx, vy, vz, despawnTick, anchorX, anchorY,
                    anchorZ);
        }
    }

    private static final Map<Integer, Tracked> TRACKED = new HashMap<>();

    private static final Map<UUID, Tracked> TRACKED_BY_UUID = new HashMap<>();

    private static void store(Tracked tracked) {
        TRACKED.put(tracked.entity().getId(), tracked);
        TRACKED_BY_UUID.put(tracked.entity().getUUID(), tracked);
    }

    private static void forget(Tracked tracked) {
        Integer key = TRACKED.get(tracked.entity().getId()) == tracked ? tracked.entity().getId() : null;
        if (key != null) {
            TRACKED.remove(key);
        }
        TRACKED_BY_UUID.remove(tracked.entity().getUUID());
    }

    private static Tracked resolve(Entity entity) {
        Tracked byId = TRACKED.get(entity.getId());
        if (byId != null && byId.entity().getUUID().equals(entity.getUUID())) {
            return byId;
        }
        Tracked byUuid = TRACKED_BY_UUID.get(entity.getUUID());
        if (byUuid == null) {
            return null;
        }
        if (byUuid.entity() == entity) {
            return byUuid;
        }
        Tracked rebound = new Tracked(entity, byUuid.disableAi(), byUuid.launched(), byUuid.mode(),
                byUuid.directionX(), byUuid.directionY(), byUuid.directionZ(), byUuid.startSpeed(),
                byUuid.acceleration(), byUuid.elapsedTicks(), byUuid.fixedSpeed(), byUuid.maxSpeed(), byUuid.vx(),
                byUuid.vy(), byUuid.vz(), byUuid.despawnTick(), entity.getX(), entity.getY(), entity.getZ());
        if (byId != null) {
            TRACKED.remove(entity.getId());
        }
        store(rebound);
        return rebound;
    }

    private LaunchMotion() {
    }

    public static void track(ServerLevel level, Entity entity, CapturedEntity.CaptureSettings settings, Vec3 direction,
            boolean launched) {
        double dirX = direction.x;
        double dirY = direction.y;
        double dirZ = direction.z;
        double length = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
        if (length < 1.0e-6) {
            dirX = 0.0;
            dirY = 1.0;
            dirZ = 0.0;
        } else {
            dirX /= length;
            dirY /= length;
            dirZ /= length;
        }
        long despawnTick = settings.despawnSeconds() > 0
                ? level.getGameTime() + (long) settings.despawnSeconds() * TICKS_PER_SECOND
                : -1L;
        LaunchMode mode = settings.launchMode();
        boolean disableAi = !settings.aiEnabled();
        if (disableAi) {
            TechnicalEntities.disableAi(entity);
        }
        double vx = 0.0;
        double vy = 0.0;
        double vz = 0.0;
        if (launched) {
            double initialSpeed = LaunchProfile.of(mode).initialSpeed(settings);
            vx = dirX * initialSpeed / TICKS_PER_SECOND;
            vy = dirY * initialSpeed / TICKS_PER_SECOND;
            vz = dirZ * initialSpeed / TICKS_PER_SECOND;
            if (suppressVanillaMotion(entity)) {
                TechnicalEntities.holdVanillaMotion(entity);
            }
        } else if (entity instanceof net.minecraft.world.entity.projectile.ShulkerBullet bullet) {
            TechnicalEntities.stopShulkerBullet(bullet);
        }
        store(new Tracked(entity, disableAi, launched, mode, dirX, dirY, dirZ,
                settings.startSpeed(), settings.acceleration(), 0.0, settings.fixedSpeed(), settings.maxSpeed(),
                vx, vy, vz, despawnTick, entity.getX(), entity.getY(), entity.getZ()));
        if (launched) {
            entity.hasImpulse = true;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onEntityTickPre(EntityTickEvent.Pre event) {
        if (TRACKED.isEmpty()) {
            return;
        }
        Entity entity = event.getEntity();
        Tracked tracked = resolve(entity);
        if (tracked == null) {
            return;
        }
        if (entity.isRemoved()) {
            forget(tracked);
            return;
        }
        long now = entity.level().getGameTime();
        if (tracked.despawnTick() >= 0 && now >= tracked.despawnTick()) {
            if (!entity.level().isClientSide) {
                CaptureService.removeFromWorld(entity);
            }
            forget(tracked);
            return;
        }
        if (tracked.launched() && suppressVanillaMotion(entity)) {
            TechnicalEntities.holdVanillaMotion(entity);
            entity.setDeltaMovement(Vec3.ZERO);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onEntityTickPost(EntityTickEvent.Post event) {
        if (TRACKED.isEmpty()) {
            return;
        }
        Entity entity = event.getEntity();
        Tracked tracked = resolve(entity);
        if (tracked == null) {
            return;
        }
        if (entity.isRemoved()) {
            forget(tracked);
            return;
        }
        if (entity.level().isClientSide) {
            return;
        }
        if (tracked.disableAi()) {
            TechnicalEntities.maintainAiDisabled(entity);
        }
        if (!tracked.launched()) {
            if (entity instanceof net.minecraft.world.entity.projectile.ShulkerBullet bullet) {
                TechnicalEntities.stopShulkerBullet(bullet);
                entity.setDeltaMovement(Vec3.ZERO);
                entity.hurtMarked = true;
            }
            return;
        }
        stepPosition(entity, tracked);
    }

    private static void stepPosition(Entity entity, Tracked tracked) {
        LaunchProfile profile = LaunchProfile.of(tracked.mode());
        LaunchTrack track = new LaunchTrack(tracked.directionX(), tracked.directionY(), tracked.directionZ(),
                tracked.startSpeed(), tracked.acceleration(), tracked.fixedSpeed(), tracked.maxSpeed(),
                tracked.elapsedTicks(), tracked.vx(), tracked.vy(), tracked.vz());
        LaunchStep step = profile.compute(track);
        Vec3 movement = new Vec3(step.vx(), step.vy(), step.vz());
        Vec3 before = entity.position();
        entity.setDeltaMovement(movement);
        entity.move(net.minecraft.world.entity.MoverType.SELF, movement);
        Vec3 moved = entity.position().subtract(before);
        entity.hurtMarked = true;
        entity.hasImpulse = true;
        if (LaunchProfile.collided(step, moved)) {
            entity.setDeltaMovement(movement);
            entity.hurtMarked = true;
            entity.hasImpulse = true;
            forget(tracked);
            return;
        }
        entity.setDeltaMovement(Vec3.ZERO);
        store(tracked.withStep(step.elapsedTicks(), step.nextVx(), step.nextVy(), step.nextVz(),
                entity.getX(), entity.getY(), entity.getZ()));
    }

    private static boolean suppressVanillaMotion(Entity entity) {
        return entity instanceof net.minecraft.world.entity.projectile.ShulkerBullet
                || entity instanceof net.minecraft.world.entity.projectile.FireworkRocketEntity;
    }

    public static void forget(Entity entity) {
        Tracked tracked = resolve(entity);
        if (tracked != null) {
            forget(tracked);
        }
    }
}