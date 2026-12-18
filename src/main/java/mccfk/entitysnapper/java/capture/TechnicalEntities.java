package mccfk.entitysnapper.java.capture;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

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
}