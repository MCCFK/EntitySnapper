package mccfk.entitysnapper.java.capture;

import java.util.List;
import java.util.Optional;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import mccfk.entitysnapper.java.config.SnapperConfig;
import mccfk.entitysnapper.java.item.BioContainerItem;
import mccfk.entitysnapper.java.item.EntitySnapperItem;
import mccfk.entitysnapper.java.registry.ModDataComponents;
import mccfk.entitysnapper.java.registry.ModItems;
import mccfk.entitysnapper.java.staging.StagingArea;

public final class CaptureEvents {

    private static final double RAY_AABB_PADDING = 1.0;
    private static final double CREATIVE_RAY_RANGE = 512.0;

    public static final ThreadLocal<Boolean> JUST_CAPTURED = ThreadLocal.withInitial(() -> false);

    private CaptureEvents() {
    }

    public static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, CaptureEvents::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, CaptureEvents::onEntityInteractAt);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, CaptureEvents::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, CaptureEvents::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, CaptureEvents::onAttackEntity);
    }

    private static boolean heldSnapper(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return stack.getItem() instanceof EntitySnapperItem || isSnapperRod(stack);
    }

    private static void handleEntity(Player player, InteractionHand hand, Entity target) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator()) return;
        if (isSnapperRod(stack)) {
            if (player.level().isClientSide) return;
            tryCaptureWithRod(player, hand, stack, target);
            return;
        }
        if (EntitySnapperItem.getCaptured(stack) != null) {
            if (!player.level().isClientSide && EntitySnapperItem.releaseHeld(player.level(), player, stack)) {
                player.swing(hand, true);
            }
            return;
        }
        if (player.level().isClientSide) return;
        tryCapture(player, hand, stack, (EntitySnapperItem) stack.getItem(), target);
    }

    private static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        InteractionHand hand = event.getHand();
        if (!heldSnapper(player, hand)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        handleEntity(player, hand, event.getTarget());
    }

    private static void onEntityInteractAt(PlayerInteractEvent.EntityInteractSpecific event) {
        Player player = event.getEntity();
        InteractionHand hand = event.getHand();
        if (!heldSnapper(player, hand)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        handleEntity(player, hand, event.getTarget());
    }

    private static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        InteractionHand hand = InteractionHand.MAIN_HAND;
        if (!heldSnapper(player, hand)) {
            hand = InteractionHand.OFF_HAND;
            if (!heldSnapper(player, hand)) return;
        }
        if (EntitySnapperItem.getCaptured(player.getItemInHand(hand)) != null) return;
        event.setCanceled(true);
        if (player.isSpectator()) return;
        if (player.level().isClientSide) return;
        ItemStack stack = player.getItemInHand(hand);
        if (isSnapperRod(stack)) {
            tryCaptureWithRod(player, hand, stack, event.getTarget());
            return;
        }
        tryCapture(player, hand, stack, (EntitySnapperItem) stack.getItem(), event.getTarget());
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        InteractionHand hand = event.getHand();
        if (!heldSnapper(player, hand)) return;
        if (player.isSpectator()) return;
        ItemStack stack = player.getItemInHand(hand);
        if (isSnapperRod(stack)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (!player.level().isClientSide) {
                tryRaycastCapture(player, hand);
            }
            return;
        }
        if (EntitySnapperItem.getCaptured(stack) != null) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (!player.level().isClientSide && EntitySnapperItem.releaseHeld(player.level(), player, stack)) {
                player.swing(hand, true);
            }
        }
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        InteractionHand hand = event.getHand();
        if (!heldSnapper(player, hand)) return;
        if (player.isSpectator()) return;

        event.setUseBlock(TriState.FALSE);
        event.setUseItem(TriState.FALSE);
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);

        if (player.level().isClientSide) return;

        if (EntitySnapperItem.getCaptured(player.getItemInHand(hand)) != null) {
            if (EntitySnapperItem.releaseHeld(player.level(), player, player.getItemInHand(hand))) {
                player.swing(hand, true);
            }
            return;
        }
        if (tryRaycastCapture(player, hand)) {
            return;
        }
    }

    public static boolean tryRaycastCapture(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.level().isClientSide) return false;
        if (stack.getItem() instanceof EntitySnapperItem snapper) {
            if (EntitySnapperItem.getCaptured(stack) != null) return false;
            double range = snapper.isCreative() ? CREATIVE_RAY_RANGE : player.entityInteractionRange();
            Entity target = raycastEntity(player, range);
            if (target == null) return false;
            boolean ok = tryCapture(player, hand, stack, snapper, target);
            if (ok && hand == InteractionHand.MAIN_HAND) {
                player.swing(InteractionHand.MAIN_HAND);
            }
            return ok;
        }
        if (!isSnapperRod(stack)) return false;
        Entity target = raycastEntity(player, CREATIVE_RAY_RANGE);
        if (target == null) return false;
        boolean ok = tryCaptureWithRod(player, hand, stack, target);
        if (ok && hand == InteractionHand.MAIN_HAND) {
            player.swing(InteractionHand.MAIN_HAND);
        }
        return ok;
    }

    public static boolean captureTargetWithRod(Player player, ItemStack stack, Entity target) {
        InteractionHand hand = player.getMainHandItem() == stack ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        if (player.isSpectator()) return false;
        if (player.level().isClientSide) return false;
        if (!isSnapperRod(stack)) return false;
        return tryCaptureWithRod(player, hand, stack, target);
    }

    public static boolean tryCaptureWithRod(Player player, InteractionHand hand, ItemStack rod, Entity target) {
        target = resolveCaptureTarget(target);
        if (target instanceof Player) {
            SnapperConfig config = SnapperConfig.get();
            if (!config.allowPlayer()) {
                deny(player, "item.entitysnapper.deny.player");
                return false;
            }
        }

        SnapperRodConfig config = rod.get(ModDataComponents.SNAPPER_ROD_CONFIG.get());
        if (config == null) {
            config = SnapperRodConfig.DEFAULT;
        }

        CapturedEntity data;
        if (target instanceof ServerPlayer targetPlayer) {
            data = CapturedEntity.forPlayer(targetPlayer.getUUID());
            StagingArea.moveToStaging(targetPlayer);
        } else {
            data = CaptureService.serialize(target).normalized();
            if (!CaptureService.removeFromWorld(target)) {
                return false;
            }
        }
        data = data.withSettings(config.containerDefaults());
        ItemStack result = switch (config.captureMode()) {
            case CONTAINER -> BioContainerItem.of(data);
            case SNAPPER -> {
                ItemStack snapperStack = new ItemStack(ModItems.ENTITY_SNAPPER.get());
                EntitySnapperItem.setCaptured(snapperStack, data);
                yield snapperStack;
            }
            case CREATIVE_SNAPPER -> {
                ItemStack creativeStack = new ItemStack(ModItems.CREATIVE_ENTITY_SNAPPER.get());
                EntitySnapperItem.setCaptured(creativeStack, data);
                yield creativeStack;
            }
        };
        if (!player.getInventory().add(result)) {
            player.drop(result, false);
        }
        JUST_CAPTURED.set(true);
        return true;
    }

    public static boolean isSnapperRod(ItemStack stack) {
        return stack.is(ModItems.CREATIVE_SNAPPER_ROD.get());
    }

    public static boolean captureTarget(Player player, InteractionHand hand, ItemStack stack, EntitySnapperItem snapper, Entity target) {
        if (player.isSpectator()) return false;
        if (player.level().isClientSide) return false;
        return tryCapture(player, hand, stack, snapper, target);
    }

    public static boolean tryCapture(Player player, InteractionHand hand, ItemStack stack, EntitySnapperItem snapper, Entity target) {
        target = resolveCaptureTarget(target);
        if (!checkAllowed(player, snapper, target)) return false;

        ItemStack captured = stack.copy();
        captured.setCount(1);

        if (target instanceof ServerPlayer targetPlayer) {
            EntitySnapperItem.setCaptured(captured, CapturedEntity.forPlayer(targetPlayer.getUUID()));
            StagingArea.moveToStaging(targetPlayer);
        } else {
            CapturedEntity data = CaptureService.serialize(target).normalized();
            if (!CaptureService.removeFromWorld(target)) {
                return false;
            }
            EntitySnapperItem.setCaptured(captured, data);
        }

        if (snapper.isCreative()) {
            player.setItemInHand(hand, captured);
        } else {
            stack.shrink(1);
            if (stack.isEmpty()) {
                player.setItemInHand(hand, captured);
            } else {
                giveCaptureResult(player, stack, captured);
            }
        }
        JUST_CAPTURED.set(true);
        return true;
    }

    private static void giveCaptureResult(Player player, ItemStack source, ItemStack captured) {
        SnapperRodConfig config = source.get(ModDataComponents.SNAPPER_ROD_CONFIG.get());
        if (config == null) {
            config = SnapperRodConfig.DEFAULT;
        }
        CapturedEntity data = EntitySnapperItem.getCaptured(captured);
        if (data == null) {
            return;
        }
        CapturedEntity withDefaults = data.withSettings(config.containerDefaults());
        ItemStack result = switch (config.captureMode()) {
            case CONTAINER -> BioContainerItem.of(withDefaults);
            case SNAPPER -> {
                ItemStack snapperStack = new ItemStack(ModItems.ENTITY_SNAPPER.get());
                EntitySnapperItem.setCaptured(snapperStack, data);
                yield snapperStack;
            }
            case CREATIVE_SNAPPER -> {
                ItemStack creativeStack = new ItemStack(ModItems.CREATIVE_ENTITY_SNAPPER.get());
                EntitySnapperItem.setCaptured(creativeStack, data);
                yield creativeStack;
            }
        };
        if (!player.getInventory().add(result)) {
            player.drop(result, false);
        }
    }

    public static Entity raycastEntity(Player player) {
        return raycastEntity(player, player.entityInteractionRange());
    }

    public static Entity raycastEntity(Player player, double range) {
        Level level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 far = eye.add(look.scale(range));

        AABB aabb = new AABB(eye, far).inflate(RAY_AABB_PADDING);

        List<Entity> candidates = level.getEntities(player, aabb, e -> e != player && !e.isRemoved());

        Entity closest = null;
        double closestDistSqr = range * range;

        for (Entity e : candidates) {
            AABB box = e.getBoundingBox();
            double expand = Math.max(e.getPickRadius(), 0.5);
            if ((box.maxX - box.minX) < 0.1 && (box.maxY - box.minY) < 0.1 && (box.maxZ - box.minZ) < 0.1) {
                box = box.inflate(expand);
            } else {
                box = box.inflate(expand * 0.5);
            }
            Optional<Vec3> clip = box.clip(eye, far);
            if (clip.isPresent()) {
                double distSqr = eye.distanceToSqr(clip.get());
                if (distSqr < closestDistSqr) {
                    closestDistSqr = distSqr;
                    closest = e;
                }
            }
        }
        return closest;
    }

    private static Entity resolveCaptureTarget(Entity target) {
        if (target instanceof EnderDragonPart part) {
            return part.parentMob;
        }
        return target;
    }

    private static boolean checkAllowed(Player player, EntitySnapperItem snapper, Entity target) {
        if (snapper.isCreative()) {
            return true;
        }
        SnapperConfig config = SnapperConfig.get();
        if (target instanceof Player) {
            if (!config.allowPlayer()) {
                deny(player, "item.entitysnapper.deny.player");
                return false;
            }
        } else if (TechnicalEntities.isTechnical(target)) {
            if (!config.allowTechnicalEntity()) {
                deny(player, "item.entitysnapper.deny.technical");
                return false;
            }
        } else if (!config.allowNormalSnapper()) {
            deny(player, "item.entitysnapper.deny.parent");
            return false;
        }

        if (config.whitelistEnabled()) {
            if (!EntityListMatcher.matchesAny(target.getType(), config.whitelistEntries(), player.level().getServer())) {
                deny(player, "item.entitysnapper.deny.not_whitelisted");
                return false;
            }
        } else if (config.blacklistEnabled()) {
            if (EntityListMatcher.matchesAny(target.getType(), config.blacklistEntries(), player.level().getServer())) {
                deny(player, "item.entitysnapper.deny.blacklisted");
                return false;
            }
        }
        return true;
    }

    private static void deny(Player player, String key) {
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.RED), true);
    }
}