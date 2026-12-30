package mccfk.entitysnapper.java.capture;

import java.util.List;
import java.util.Optional;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class EntityRaycaster {

    private static final double RAY_AABB_PADDING = 1.0;

    private EntityRaycaster() {
    }

    public static Entity raycast(Player player) {
        return raycast(player, player.entityInteractionRange());
    }

    public static Entity raycast(Player player, double range) {
        Level level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 far = eye.add(look.scale(range));
        AABB aabb = new AABB(eye, far).inflate(RAY_AABB_PADDING);

        List<Entity> candidates = level.getEntities(player, aabb, e -> e != player && !e.isRemoved());
        Entity closest = null;
        double closestDistSqr = range * range;

        for (Entity candidate : candidates) {
            AABB box = candidate.getBoundingBox();
            double expand = Math.max(candidate.getPickRadius(), 0.5);
            if ((box.maxX - box.minX) < 0.1 && (box.maxY - box.minY) < 0.1 && (box.maxZ - box.minZ) < 0.1) {
                box = box.inflate(expand);
            } else {
                box = box.inflate(expand * 0.5);
            }
            Optional<Vec3> clip = box.clip(eye, far);
            if (clip.isPresent()) {
                double distSqr = eye.distanceToSqr(clip.get());
                if (distSqr < closestDistSqr) {
                    closestDistSqr = distSqr;
                    closest = candidate;
                }
            }
        }
        return closest;
    }

    public static Entity resolve(Entity target) {
        if (target instanceof EnderDragonPart part) {
            return part.parentMob;
        }
        return target;
    }
}
