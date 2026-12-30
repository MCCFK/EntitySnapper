package mccfk.entitysnapper.java.capture;

import net.neoforged.bus.api.IEventBus;
import mccfk.entitysnapper.java.creative_snapper.CreativeSnapperManager;
import mccfk.entitysnapper.java.snapper.SnapperManager;
import mccfk.entitysnapper.java.snapper_rod.SnapperRodManager;

public final class CaptureEvents {

    public static final ThreadLocal<Boolean> JUST_CAPTURED = ThreadLocal.withInitial(() -> false);

    private CaptureEvents() {
    }

    public static void register(IEventBus modBus) {
        SnapperManager.register();
        CreativeSnapperManager.register();
        SnapperRodManager.register();
    }
}
