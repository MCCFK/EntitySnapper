package mccfk.entitysnapper.java.bio_container;

import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.registry.ModDataComponents;
import mccfk.entitysnapper.java.registry.ModItems;

public final class BioContainerStorage {

    private BioContainerStorage() {
    }

    public static CapturedEntity get(ItemStack stack) {
        return stack.get(ModDataComponents.CAPTURED_ENTITY.get());
    }

    public static boolean getValid(ItemStack stack) {
        return BioContainerManager.held(stack) && get(stack) != null;
    }

    public static void set(ItemStack stack, CapturedEntity captured) {
        stack.set(ModDataComponents.CAPTURED_ENTITY.get(), captured);
    }

    public static ItemStack of(CapturedEntity captured) {
        ItemStack stack = new ItemStack(ModItems.BIO_CONTAINER.get());
        set(stack, captured);
        return stack;
    }
}
