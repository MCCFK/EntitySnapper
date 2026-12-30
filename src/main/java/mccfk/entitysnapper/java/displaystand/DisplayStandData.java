package mccfk.entitysnapper.java.displaystand;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.display.DisplayConfig;
import mccfk.entitysnapper.java.registry.ModDataComponents;

public record DisplayStandData(BlockPos pos, ItemStack displayItem, DisplayConfig config) {

    public CapturedEntity capturedEntity() {
        return displayItem == null ? null : displayItem.get(ModDataComponents.CAPTURED_ENTITY.get());
    }
}
