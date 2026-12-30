package mccfk.entitysnapper.java.displaystand;

import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.registry.ModDataComponents;
import mccfk.entitysnapper.java.registry.ModItems;

public final class DisplayStandLogic {

    private DisplayStandLogic() {
    }

    public static boolean isSupported(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return stack.is(ModItems.ENTITY_SNAPPER.get())
                || stack.is(ModItems.CREATIVE_ENTITY_SNAPPER.get())
                || stack.is(ModItems.BIO_CONTAINER.get());
    }

    public static boolean isAllowed(ItemStack stack) {
        return isSupported(stack) && stack.has(ModDataComponents.CAPTURED_ENTITY.get());
    }
}
