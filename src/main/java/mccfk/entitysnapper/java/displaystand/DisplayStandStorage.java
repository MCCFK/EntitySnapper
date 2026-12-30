package mccfk.entitysnapper.java.displaystand;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.display.DisplayConfig;

public final class DisplayStandStorage {

    private static final String ITEM_KEY = "display_item";
    private static final String CONFIG_KEY = "display_config";

    private DisplayStandStorage() {
    }

    public static void writeItem(CompoundTag tag, HolderLookup.Provider registries, ItemStack stack) {
        tag.put(ITEM_KEY, stack.saveOptional(registries));
    }

    public static ItemStack readItem(CompoundTag tag, HolderLookup.Provider registries) {
        return ItemStack.parseOptional(registries, tag.getCompound(ITEM_KEY));
    }

    public static void writeConfig(CompoundTag tag, DisplayConfig config) {
        CompoundTag cfg = new CompoundTag();
        cfg.putDouble("offset_x", config.offsetX());
        cfg.putDouble("offset_y", config.offsetY());
        cfg.putDouble("offset_z", config.offsetZ());
        cfg.putDouble("scale_x", config.scaleX());
        cfg.putDouble("scale_y", config.scaleY());
        cfg.putDouble("scale_z", config.scaleZ());
        cfg.putDouble("rot_x", config.rotX());
        cfg.putDouble("rot_y", config.rotY());
        cfg.putDouble("rot_z", config.rotZ());
        cfg.putInt("light_level", config.lightLevel());
        tag.put(CONFIG_KEY, cfg);
    }

    public static DisplayConfig readConfig(CompoundTag tag) {
        CompoundTag cfg = tag.getCompound(CONFIG_KEY);
        return new DisplayConfig(
                cfg.getDouble("offset_x"), cfg.getDouble("offset_y"), cfg.getDouble("offset_z"),
                cfg.getDouble("scale_x"), cfg.getDouble("scale_y"), cfg.getDouble("scale_z"),
                cfg.getDouble("rot_x"), cfg.getDouble("rot_y"), cfg.getDouble("rot_z"),
                cfg.getInt("light_level"));
    }
}
