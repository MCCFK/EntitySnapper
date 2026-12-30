package mccfk.entitysnapper.java.bio_container;

import net.minecraft.ChatFormatting;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.registry.ModItems;

public final class BioContainerManager {

    private BioContainerManager() {
    }

    public static void registerBehavior(Item item) {
        DispenserBlock.registerBehavior(item, new DispenseBehavior());
    }

    public static boolean held(ItemStack stack) {
        return stack.is(ModItems.BIO_CONTAINER.get());
    }

    public static InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CapturedEntity captured = BioContainerStorage.get(stack);
        if (captured == null) {
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        Entity entity = BioContainerRelease.spawnByPlayer((ServerLevel) level, captured, player, player.isShiftKeyDown());
        if (entity == null) {
            player.displayClientMessage(Component.translatable("item.entitysnapper.release_failed")
                    .withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    private static final class DispenseBehavior implements DispenseItemBehavior {
        @Override
        public ItemStack dispense(BlockSource source, ItemStack stack) {
            return BioContainerRelease.releaseFromDispenser(source, stack);
        }
    }
}
