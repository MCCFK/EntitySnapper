package mccfk.entitysnapper.java.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import mccfk.entitysnapper.java.blockentity.PhysicalDisplayStandBlockEntity;
import mccfk.entitysnapper.java.display.DisplayStandItems;
import mccfk.entitysnapper.java.registry.ModBlocks;
import mccfk.entitysnapper.java.registry.ModMenuTypes;

public class DisplayStandMenu extends AbstractContainerMenu {

    public static final int SLOT_SIZE = 18;
    public static final int SLOTS_PER_ROW = 9;
    public static final int DISPLAY_SLOT_X = 151;
    public static final int DISPLAY_SLOT_Y = 52;
    public static final int PLAYER_SLOTS_X =
            DISPLAY_SLOT_X + SLOT_SIZE / 2 - (SLOTS_PER_ROW * SLOT_SIZE) / 2;
    public static final int PLAYER_INVENTORY_Y = 108;
    public static final int HOTBAR_Y = 166;

    private final BlockPos blockPos;

    public DisplayStandMenu(int containerId, Inventory playerInventory, BlockPos pos) {
        super(ModMenuTypes.DISPLAY_STAND.get(), containerId);
        this.blockPos = pos;
        BlockEntity blockEntity = playerInventory.player.level().getBlockEntity(pos);
        IItemHandlerModifiable handler = blockEntity instanceof PhysicalDisplayStandBlockEntity stand
                ? stand.getItemHandler()
                : new ItemStackHandler(1);
        addSlot(new DisplaySlot(handler, 0, DISPLAY_SLOT_X, DISPLAY_SLOT_Y));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < SLOTS_PER_ROW; col++) {
                addSlot(new Slot(playerInventory, col + row * SLOTS_PER_ROW + SLOTS_PER_ROW,
                        PLAYER_SLOTS_X + col * SLOT_SIZE, PLAYER_INVENTORY_Y + row * SLOT_SIZE));
            }
        }
        for (int col = 0; col < SLOTS_PER_ROW; col++) {
            addSlot(new Slot(playerInventory, col,
                    PLAYER_SLOTS_X + col * SLOT_SIZE, HOTBAR_Y));
        }
    }

    public DisplayStandMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory, buf.readBlockPos());
    }

    public BlockPos getBlockPos() {
        return blockPos;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return result;
        }
        ItemStack current = slot.getItem();
        result = current.copy();
        if (index == 0) {
            if (!this.moveItemStackTo(current, 1, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!DisplayStandItems.isAllowed(current) || !this.moveItemStackTo(current, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (current.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, current);
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(player.level(), blockPos), player,
                ModBlocks.PHYSICAL_DISPLAY_STAND.get());
    }

    private static final class DisplaySlot extends SlotItemHandler {

        private DisplaySlot(IItemHandlerModifiable handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return DisplayStandItems.isAllowed(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
