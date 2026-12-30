package mccfk.entitysnapper.java.display;

import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.displaystand.DisplayStandLogic;

public final class DisplayStandItems {

    private DisplayStandItems() {
    }

    public static boolean isSupportedItem(ItemStack stack) {
        return DisplayStandLogic.isSupported(stack);
    }

    public static boolean isAllowed(ItemStack stack) {
        return DisplayStandLogic.isAllowed(stack);
    }
}
