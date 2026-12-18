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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import mccfk.entitysnapper.java.config.SnapperConfig;
import mccfk.entitysnapper.java.item.EntitySnapperItem;
import mccfk.entitysnapper.java.staging.StagingArea;

public final class CaptureEvents {

    private static final double RAY_RANGE = 10.0;
    private static final double RAY_AABB_PADDING = 1.0;

    public static final ThreadLocal<Boolean> JUST_CAPTURED = ThreadLocal.withInitial(() -> false);

    private CaptureEvents() {
    }

    public static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(CaptureEvents::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(CaptureEvents::onRightClickBlock);
    }

    private static void onEntityInteract(PlayerInteractEvent.EntityInteractSpecific event) {
        Player player = event.getEntity();
        InteractionHand hand = event.getHand();
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof EntitySnapperItem snapper)) return;
        if (EntitySnapperItem.getCaptured(stack) != null) return;
        if (player.level().isClientSide) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        Entity target = event.getTarget();
        if (tryCapture(player, hand, stack, snapper, target)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (tryRaycastCapture(event.getEntity(), event.getHand())) {
            event.setCanceled(true);
        }
    }

    public static boolean tryRaycastCapture(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof EntitySnapperItem snapper)) return false;
        if (EntitySnapperItem.getCaptured(stack) != null) return false;
        if (player.level().isClientSide) return false;
        Entity target = raycastEntity(player);
        if (target == null) return false;
        boolean ok = tryCapture(player, hand, stack, snapper, target);
        if (ok && hand == InteractionHand.MAIN_HAND) {
            player.swing(InteractionHand.MAIN_HAND);
        }
        return ok;
    }

    public static boolean tryCapture(Player player, InteractionHand hand, ItemStack stack, EntitySnapperItem snapper, Entity target) {
        if (!checkAllowed(player, snapper, target)) return false;

        ItemStack captured = stack.copy();
        captured.setCount(1);

        if (target instanceof ServerPlayer targetPlayer) {
            EntitySnapperItem.setCaptured(captured, CapturedEntity.forPlayer(targetPlayer.getUUID()));
            StagingArea.moveToStaging(targetPlayer);
        } else {
            EntitySnapperItem.setCaptured(captured, CaptureService.serialize(target));
            target.discard();
        }

        if (snapper.isCreative()) {
            player.setItemInHand(hand, captured);
        } else {
            stack.shrink(1);
            if (stack.isEmpty()) {
                player.setItemInHand(hand, captured);
            } else {
                if (!player.getInventory().add(captured)) {
                    player.drop(captured, false);
                }
            }
        }
        JUST_CAPTURED.set(true);
        return true;
    }

    public static Entity raycastEntity(Player player) {
        Level level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 far = eye.add(look.scale(RAY_RANGE));

        AABB aabb = new AABB(eye, far).inflate(RAY_AABB_PADDING);

        List<Entity> candidates = level.getEntities(player, aabb, e -> e != player && !e.isRemoved());

        Entity closest = null;
        double closestDistSqr = RAY_RANGE * RAY_RANGE;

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