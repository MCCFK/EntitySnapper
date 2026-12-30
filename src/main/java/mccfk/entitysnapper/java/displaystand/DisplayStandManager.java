package mccfk.entitysnapper.java.displaystand;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import mccfk.entitysnapper.java.blockentity.PhysicalDisplayStandBlockEntity;
import mccfk.entitysnapper.java.display.DisplayConfig;

public final class DisplayStandManager {

    private static final double MAX_CONFIG_DISTANCE_SQR = 64.0;

    private DisplayStandManager() {
    }

    public static DisplayStandData read(Level level, BlockPos pos) {
        if (level == null || !(level.getBlockEntity(pos) instanceof PhysicalDisplayStandBlockEntity stand)) {
            return null;
        }
        return new DisplayStandData(pos, stand.getDisplayItem(), stand.getConfig());
    }

    public static DisplayConfig readConfig(Level level, BlockPos pos) {
        DisplayStandData data = read(level, pos);
        return data == null ? DisplayConfig.DEFAULT : data.config();
    }

    public static boolean applyConfig(ServerPlayer player, BlockPos pos, DisplayConfig config) {
        if (player.blockPosition().distSqr(pos) > MAX_CONFIG_DISTANCE_SQR) {
            return false;
        }
        if (!(player.level().getBlockEntity(pos) instanceof PhysicalDisplayStandBlockEntity stand)) {
            return false;
        }
        stand.setConfig(config);
        return true;
    }

    public static void setLocalConfig(Level level, BlockPos pos, DisplayConfig config) {
        if (level != null && level.getBlockEntity(pos) instanceof PhysicalDisplayStandBlockEntity stand) {
            stand.setConfig(config);
        }
    }
}
