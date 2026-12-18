package mccfk.entitysnapper.java.capture;

import java.lang.reflect.Field;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;

public final class TechnicalEntities {

    private TechnicalEntities() {
    }

    public static boolean isTechnical(Entity entity) {
        return isTechnical(entity.getType());
    }

    public static boolean isTechnical(EntityType<?> type) {
        return !type.canSerialize();
    }

    public static boolean isMob(EntityType<?> type) {
        return type.canSerialize();
    }

    public static void disableAi(Entity entity) {
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setTarget(null);
            mob.getNavigation().stop();
            mob.setAggressive(false);
        } else if (entity instanceof ShulkerBullet bullet) {
            stopShulkerBullet(bullet);
        } else if (entity instanceof AbstractHurtingProjectile) {
            entity.setDeltaMovement(entity.getDeltaMovement());
        }
    }

    public static void maintainAiDisabled(Entity entity) {
        if (entity instanceof Mob mob) {
            if (!mob.isNoAi()) {
                mob.setNoAi(true);
            }
            mob.setTarget(null);
            if (!mob.getNavigation().isDone()) {
                mob.getNavigation().stop();
            }
        }
    }

    public static void stopShulkerBullet(ShulkerBullet bullet) {
        steerShulkerBullet(bullet, 0.0, 0.0, 0.0);
    }

    public static void holdVanillaMotion(Entity entity) {
        if (entity instanceof ShulkerBullet bullet) {
            steerShulkerBullet(bullet, 0.0, 0.0, 0.0);
        } else if (entity instanceof net.minecraft.world.entity.projectile.FireworkRocketEntity rocket) {
            setFieldIfPresent(rocket, "lifetime", Integer.MAX_VALUE);
        }
    }

    private static void steerShulkerBullet(ShulkerBullet bullet, double dx, double dy, double dz) {
        setFieldIfPresent(bullet, "finalTarget", bullet);
        setFieldIfPresent(bullet, "targetId", bullet.getUUID());
        setFieldIfPresent(bullet, "flightSteps", Integer.MAX_VALUE);
        setFieldIfPresent(bullet, "targetDeltaX", dx);
        setFieldIfPresent(bullet, "targetDeltaY", dy);
        setFieldIfPresent(bullet, "targetDeltaZ", dz);
    }

    private static void setFieldIfPresent(Object target, String fieldName, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException ignored) {
        }
    }
}