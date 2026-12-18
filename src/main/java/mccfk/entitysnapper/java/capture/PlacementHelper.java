package mccfk.entitysnapper.java.capture;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class PlacementHelper {

    public static final double REACH = 5.0D;

    private PlacementHelper() {
    }

    public static Vec3 computePlacement(Level level, Entity actor, Vec3 eye, Vec3 direction, EntityType<?> type) {
        Vec3 end = eye.add(direction.scale(REACH));
        BlockHitResult blockHit = level.clip(new ClipContext(eye, end,
                ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, actor));

        EntityHitResult entityHit = raycastEntity(actor, eye, end);

        if (entityHit != null) {
            Entity target = entityHit.getEntity();
            return new Vec3(target.getX(), target.getY(), target.getZ());
        }
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            return blockHit.getLocation();
        }
        return end;
    }

    private static EntityHitResult raycastEntity(Entity actor, Vec3 eye, Vec3 end) {
        AABB search = actor.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0D);
        return ProjectileUtil.getEntityHitResult(
                actor, eye, end, search,
                e -> !e.isSpectator() && e.isPickable() && e != actor,
                eye.distanceToSqr(end));
    }
}