package mccfk.entitysnapper.java.creative_snapper;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import mccfk.entitysnapper.java.capture.CaptureEvents;
import mccfk.entitysnapper.java.registry.ModItems;

public final class CreativeSnapperManager {

    private CreativeSnapperManager() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, CreativeSnapperManager::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, CreativeSnapperManager::onEntityInteractSpecific);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, CreativeSnapperManager::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, CreativeSnapperManager::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, CreativeSnapperManager::onAttackEntity);
    }

    public static boolean held(ItemStack stack) {
        return stack.is(ModItems.CREATIVE_ENTITY_SNAPPER.get());
    }

    public static InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (CaptureEvents.JUST_CAPTURED.get()) {
            CaptureEvents.JUST_CAPTURED.set(false);
            return InteractionResultHolder.success(stack);
        }
        if (CreativeSnapperStorage.get(stack) == null) {
            if (level.isClientSide) {
                return InteractionResultHolder.pass(stack);
            }
            return CreativeSnapperCapture.raycast(player, hand)
                    ? InteractionResultHolder.success(player.getItemInHand(hand))
                    : InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        return CreativeSnapperRelease.release(level, player, stack)
                ? InteractionResultHolder.success(player.getItemInHand(hand))
                : InteractionResultHolder.fail(stack);
    }

    private static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (!held(player.getItemInHand(event.getHand()))) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        interact(player, event.getHand(), event.getTarget());
    }

    private static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        Player player = event.getEntity();
        if (!held(player.getItemInHand(event.getHand()))) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        interact(player, event.getHand(), event.getTarget());
    }

    private static void interact(Player player, InteractionHand hand, Entity target) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator()) {
            return;
        }
        if (CreativeSnapperStorage.get(stack) != null) {
            if (!player.level().isClientSide && CreativeSnapperRelease.release(player.level(), player, stack)) {
                player.swing(hand, true);
            }
            return;
        }
        CreativeSnapperCapture.capture(player, hand, stack, target);
    }

    private static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        InteractionHand hand = held(player.getMainHandItem()) ? InteractionHand.MAIN_HAND
                : held(player.getOffhandItem()) ? InteractionHand.OFF_HAND : null;
        if (hand == null || CreativeSnapperStorage.get(player.getItemInHand(hand)) != null) {
            return;
        }
        event.setCanceled(true);
        CreativeSnapperCapture.capture(player, hand, player.getItemInHand(hand), event.getTarget());
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        InteractionHand hand = event.getHand();
        if (!held(player.getItemInHand(hand)) || player.isSpectator()) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (CreativeSnapperStorage.get(stack) == null) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!player.level().isClientSide && CreativeSnapperRelease.release(player.level(), player, stack)) {
            player.swing(hand, true);
        }
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        InteractionHand hand = event.getHand();
        if (!held(player.getItemInHand(hand)) || player.isSpectator()) {
            return;
        }
        event.setUseBlock(TriState.FALSE);
        event.setUseItem(TriState.FALSE);
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (player.level().isClientSide) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (CreativeSnapperStorage.get(stack) != null) {
            if (CreativeSnapperRelease.release(player.level(), player, stack)) {
                player.swing(hand, true);
            }
            return;
        }
        CreativeSnapperCapture.raycast(player, hand);
    }
}
