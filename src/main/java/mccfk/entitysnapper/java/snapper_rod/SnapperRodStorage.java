package mccfk.entitysnapper.java.snapper_rod;

import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.capture.SnapperRodConfig;
import mccfk.entitysnapper.java.registry.ModItems;

public final class SnapperRodStorage {

    private SnapperRodStorage() {
    }

    public static boolean held(ItemStack stack) {
        return stack.is(ModItems.CREATIVE_SNAPPER_ROD.get());
    }

    public static SnapperRodConfig read(ItemStack stack) {
        return SnapperRodData.get(stack);
    }

    public static void write(ItemStack stack, SnapperRodConfig config) {
        SnapperRodData.set(stack, config);
    }
}
