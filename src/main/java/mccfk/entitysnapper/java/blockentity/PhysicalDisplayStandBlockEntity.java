package mccfk.entitysnapper.java.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import mccfk.entitysnapper.java.display.DisplayConfig;
import mccfk.entitysnapper.java.displaystand.DisplayStandLogic;
import mccfk.entitysnapper.java.displaystand.DisplayStandStorage;
import mccfk.entitysnapper.java.registry.ModBlockEntities;

public class PhysicalDisplayStandBlockEntity extends BlockEntity {

    private final ItemStackHandler items = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return DisplayStandLogic.isAllowed(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            markForUpdate();
        }
    };

    private DisplayConfig config = DisplayConfig.DEFAULT;

    public PhysicalDisplayStandBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PHYSICAL_DISPLAY_STAND.get(), pos, state);
    }

    public ItemStack getDisplayItem() {
        return items.getStackInSlot(0);
    }

    public void setDisplayItem(ItemStack stack) {
        items.setStackInSlot(0, stack);
    }

    public ItemStackHandler getItemHandler() {
        return items;
    }

    public DisplayConfig getConfig() {
        return config;
    }

    public void setConfig(DisplayConfig newConfig) {
        this.config = newConfig.normalized();
        markForUpdate();
    }

    public void markForUpdate() {
        if (level == null) {
            return;
        }
        setChanged();
        if (!level.isClientSide) {
            BlockState state = level.getBlockState(worldPosition);
            level.sendBlockUpdated(worldPosition, state, state, 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        DisplayStandStorage.writeItem(tag, registries, getDisplayItem());
        DisplayStandStorage.writeConfig(tag, config);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.setStackInSlot(0, DisplayStandStorage.readItem(tag, registries));
        config = DisplayStandStorage.readConfig(tag).normalized();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        DisplayStandStorage.writeItem(tag, registries, getDisplayItem());
        DisplayStandStorage.writeConfig(tag, config);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        items.setStackInSlot(0, DisplayStandStorage.readItem(tag, registries));
        config = DisplayStandStorage.readConfig(tag).normalized();
    }
}
