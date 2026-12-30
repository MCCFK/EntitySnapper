package mccfk.entitysnapper.java.creative_snapper;

import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.registry.ModDataComponents;
import mccfk.entitysnapper.java.registry.ModItems;

public final class CreativeSnapperStorage {

    private CreativeSnapperStorage() {
    }

    public static CapturedEntity get(ItemStack stack) {
        return stack.get(ModDataComponents.CAPTURED_ENTITY.get());
    }

    public static void set(ItemStack stack, CapturedEntity captured) {
        stack.set(ModDataComponents.CAPTURED_ENTITY.get(), captured);
    }

    public static void clear(ItemStack stack) {
        stack.remove(ModDataComponents.CAPTURED_ENTITY.get());
    }

    public static ItemStack of(CapturedEntity captured) {
        ItemStack stack = new ItemStack(ModItems.CREATIVE_ENTITY_SNAPPER.get());
        set(stack, captured);
        return stack;
    }
}
