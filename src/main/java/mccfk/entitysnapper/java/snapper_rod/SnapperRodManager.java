package mccfk.entitysnapper.java.snapper_rod;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import mccfk.entitysnapper.java.capture.EntityRaycaster;

public final class SnapperRodManager {

    private static final double RANGE = 512.0;

    private SnapperRodManager() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, SnapperRodManager::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, SnapperRodManager::onEntityInteractSpecific);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, SnapperRodManager::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, SnapperRodManager::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, SnapperRodManager::onAttackEntity);
    }

    public static InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        Entity target = EntityRaycaster.raycast(player, RANGE);
        if (target == null) {
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }
        if (!SnapperRodCapture.capture(player, hand, player.getItemInHand(hand), target)) {
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        player.swing(hand, true);
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    public static InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || context.getLevel().isClientSide) {
            return InteractionResult.PASS;
        }
        Entity target = EntityRaycaster.raycast(player, RANGE);
        if (target != null && SnapperRodCapture.capture(player, context.getHand(),
                player.getItemInHand(context.getHand()), target)) {
            player.swing(context.getHand(), true);
        }
        return InteractionResult.SUCCESS;
    }

    private static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!SnapperRodStorage.held(event.getEntity().getItemInHand(event.getHand()))) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        interact(event.getEntity(), event.getHand(), event.getTarget());
    }

    private static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!SnapperRodStorage.held(event.getEntity().getItemInHand(event.getHand()))) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        interact(event.getEntity(), event.getHand(), event.getTarget());
    }

    private static void interact(Player player, InteractionHand hand, Entity target) {
        if (player.isSpectator() || player.level().isClientSide) {
            return;
        }
        SnapperRodCapture.capture(player, hand, player.getItemInHand(hand), target);
    }

    private static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        InteractionHand hand = SnapperRodStorage.held(player.getMainHandItem()) ? InteractionHand.MAIN_HAND
                : SnapperRodStorage.held(player.getOffhandItem()) ? InteractionHand.OFF_HAND : null;
        if (hand == null || player.isSpectator() || player.level().isClientSide) {
            return;
        }
        event.setCanceled(true);
        SnapperRodCapture.capture(player, hand, player.getItemInHand(hand), event.getTarget());
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (!SnapperRodStorage.held(player.getItemInHand(event.getHand())) || player.isSpectator()) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!player.level().isClientSide) {
            SnapperRodCapture.raycast(player, event.getHand());
        }
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        InteractionHand hand = event.getHand();
        if (!SnapperRodStorage.held(player.getItemInHand(hand)) || player.isSpectator()) {
            return;
        }
        event.setUseBlock(TriState.FALSE);
        event.setUseItem(TriState.FALSE);
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!player.level().isClientSide) {
            SnapperRodCapture.raycast(player, hand);
        }
    }
}
