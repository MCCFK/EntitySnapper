package mccfk.entitysnapper.java.snapper_rod;

import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.capture.SnapperRodConfig;
import mccfk.entitysnapper.java.registry.ModDataComponents;

public final class SnapperRodData {

    private SnapperRodData() {
    }

    public static SnapperRodConfig get(ItemStack stack) {
        SnapperRodConfig config = stack.get(ModDataComponents.SNAPPER_ROD_CONFIG.get());
        return config == null ? SnapperRodConfig.DEFAULT : config;
    }

    public static void set(ItemStack stack, SnapperRodConfig config) {
        stack.set(ModDataComponents.SNAPPER_ROD_CONFIG.get(), config.normalized());
    }
}
