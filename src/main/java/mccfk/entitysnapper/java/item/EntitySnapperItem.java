package mccfk.entitysnapper.java.item;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import mccfk.entitysnapper.java.capture.CaptureEvents;
import mccfk.entitysnapper.java.capture.CaptureService;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.capture.PlacementHelper;
import mccfk.entitysnapper.java.registry.ModDataComponents;

public class EntitySnapperItem extends Item {

    private final boolean creative;

    public EntitySnapperItem(Properties properties, boolean creative) {
        super(properties);
        this.creative = creative;
    }

    public boolean isCreative() {
        return creative;
    }

    public static CapturedEntity getCaptured(ItemStack stack) {
        return stack.get(ModDataComponents.CAPTURED_ENTITY.get());
    }

    public static void setCaptured(ItemStack stack, CapturedEntity captured) {
        stack.set(ModDataComponents.CAPTURED_ENTITY.get(), captured);
    }

    public static void clearCaptured(ItemStack stack) {
        stack.remove(ModDataComponents.CAPTURED_ENTITY.get());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CapturedEntity captured = getCaptured(stack);
        if (CaptureEvents.JUST_CAPTURED.get()) {
            CaptureEvents.JUST_CAPTURED.set(false);
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        if (captured == null) {
            if (level.isClientSide) {
                return InteractionResultHolder.pass(stack);
            }
            if (CaptureEvents.tryRaycastCapture(player, hand)) {
                return InteractionResultHolder.success(player.getItemInHand(hand));
            }
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        if (!releaseHeld(level, player, stack)) {
            return InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    public static boolean releaseHeld(Level level, Player player, ItemStack stack) {
        CapturedEntity captured = getCaptured(stack);
        if (captured == null) {
            return false;
        }
        EntityType<?> type = captured.resolveType();
        Vec3 eye = player.getEyePosition();
        Vec3 dir = player.getLookAngle();
        Vec3 pos = PlacementHelper.computePlacement(level, player, eye, dir, type);
        Entity released = CaptureService.release((ServerLevel) level, captured, pos, player.getYRot(), player.getXRot());
        if (released == null) {
            player.displayClientMessage(Component.translatable("item.entitysnapper.release_failed")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }
        clearCaptured(stack);
        return true;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getCaptured(stack) != null || super.isFoil(stack);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        if (creative) {
            return 1;
        }
        return getCaptured(stack) == null ? 64 : 1;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        CapturedEntity captured = getCaptured(stack);
        if (captured != null) {
            EntityType<?> type = captured.resolveType();
            Component name = type == null
                    ? Component.translatable("item.entitysnapper.unknown")
                    : type.getDescription();
            tooltip.add(Component.translatable("item.entitysnapper.contains", name).withStyle(ChatFormatting.GOLD));
        } else {
            tooltip.add(Component.translatable("item.entitysnapper.empty").withStyle(ChatFormatting.GRAY));
        }
        if (creative) {
            tooltip.add(Component.translatable("item.entitysnapper.creative").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}