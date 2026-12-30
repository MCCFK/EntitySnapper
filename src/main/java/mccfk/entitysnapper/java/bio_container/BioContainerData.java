package mccfk.entitysnapper.java.bio_container;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import mccfk.entitysnapper.java.capture.CaptureService;
import mccfk.entitysnapper.java.capture.CapturedEntity;

public final class BioContainerData {

    private BioContainerData() {
    }

    public static CapturedEntity serialize(Entity entity) {
        return CaptureService.serialize(entity).normalized();
    }

    public static CapturedEntity forPlayer(ServerPlayer player) {
        return CapturedEntity.forPlayer(player.getUUID());
    }

    public static CapturedEntity withSettings(CapturedEntity captured, CapturedEntity.CaptureSettings settings) {
        return captured.withSettings(settings);
    }
}
