package mccfk.entitysnapper.java.creative_snapper;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.snapper.SnapperData;

public final class CreativeSnapperData {

    private CreativeSnapperData() {
    }

    public static CapturedEntity serialize(Entity entity) {
        return SnapperData.serialize(entity);
    }

    public static CapturedEntity forPlayer(ServerPlayer player) {
        return SnapperData.forPlayer(player);
    }

    public static Entity restore(ServerLevel level, CapturedEntity captured, Vec3 pos, float yRot, float xRot) {
        return SnapperData.restore(level, captured, pos, yRot, xRot);
    }
}
