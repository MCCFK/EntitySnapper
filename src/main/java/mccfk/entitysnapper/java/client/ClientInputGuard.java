package mccfk.entitysnapper.java.client;

import java.util.List;
import java.util.Optional;

import mccfk.entitysnapper.java.bio_container.BioContainerStorage;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.creative_snapper.CreativeSnapperManager;
import mccfk.entitysnapper.java.creative_snapper.CreativeSnapperStorage;
import mccfk.entitysnapper.java.network.SnapperActionPayload;
import mccfk.entitysnapper.java.network.SnapperNetwork;
import mccfk.entitysnapper.java.snapper.SnapperManager;
import mccfk.entitysnapper.java.snapper.SnapperStorage;
import mccfk.entitysnapper.java.snapper_rod.SnapperRodStorage;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;

@EventBusSubscriber(value = Dist.CLIENT)
public final class ClientInputGuard {

    private static final double CREATIVE_CLIENT_RANGE = 512.0;
    private static final double PICK_PADDING = 1.0;

    private ClientInputGuard() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isAttack()) {
            if (!handleAttack()) return;
            event.setSwingHand(false);
            event.setCanceled(true);
            return;
        }
        if (!event.isUseItem()) return;
        if (!handleUse()) return;
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMouseButtonPre(InputEvent.MouseButton.Pre event) {
        if (event.getAction() != 1) return;
        if (event.getButton() == 0) {
            if (!handleSnapperLeftClick()) return;
            event.setCanceled(true);
            return;
        }
        if (event.getButton() != 1) return;
        if (!handleUse()) return;
        event.setCanceled(true);
    }

    private static boolean handleSnapperLeftClick() {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return false;
        if (mc.screen != null) return false;
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (isSnapperRod(main)) {
            openSnapperRodConfig(InteractionHand.MAIN_HAND, main);
            return true;
        }
        if (isSnapperRod(off)) {
            openSnapperRodConfig(InteractionHand.OFF_HAND, off);
            return true;
        }
        return false;
    }

    private static boolean handleAttack() {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return false;
        if (mc.screen != null) return false;
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (isBioContainer(main)) {
            openConfig(InteractionHand.MAIN_HAND, main);
            return true;
        }
        if (isBioContainer(off)) {
            openConfig(InteractionHand.OFF_HAND, off);
            return true;
        }
        return handleSnapperLeftClick();
    }

    private static void openSnapperRodConfig(InteractionHand hand, ItemStack stack) {
        Minecraft.getInstance().setScreen(new SnapperRodConfigScreen(hand, stack));
    }

    private static void openConfig(InteractionHand hand, ItemStack stack) {
        CapturedEntity captured = BioContainerStorage.get(stack);
        if (captured == null) return;
        Minecraft.getInstance().setScreen(new BioContainerConfigScreen(hand, captured));
    }

    private static boolean handleUse() {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return false;
        if (mc.screen != null) return false;

        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        ItemStack stack;
        if (isSnapper(main)) {
            stack = main;
        } else if (isSnapper(off)) {
            stack = off;
        } else if (isSnapperRod(main) || isSnapperRod(off)) {
            Entity rodTarget = pickEntity(player, CREATIVE_CLIENT_RANGE);
            SnapperNetwork.sendToServer(SnapperActionPayload.Action.CAPTURE,
                    rodTarget == null ? -1 : rodTarget.getId());
            return true;
        } else {
            return false;
        }

        boolean creative = CreativeSnapperManager.held(stack);
        boolean carrying = creative
                ? CreativeSnapperStorage.get(stack) != null
                : SnapperStorage.get(stack) != null;
        if (carrying) {
            if (pickEntity(player, player.entityInteractionRange()) != null
                    || pickBlock(player) != null) {
                return false;
            }
            SnapperNetwork.sendToServer(SnapperActionPayload.Action.RELEASE, -1);
            return true;
        }

        double range = creative ? CREATIVE_CLIENT_RANGE : player.entityInteractionRange();
        Entity target = pickEntity(player, range);

        SnapperNetwork.sendToServer(SnapperActionPayload.Action.CAPTURE,
                target == null ? -1 : target.getId());
        return true;
    }

    private static Entity pickEntity(Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 far = eye.add(player.getLookAngle().scale(range));
        AABB area = new AABB(eye, far).inflate(PICK_PADDING);

        List<Entity> candidates = player.level().getEntities(player, area,
                e -> e != player && !e.isRemoved() && e.isPickable());

        Entity closest = null;
        double closestDistSqr = range * range;
        for (Entity e : candidates) {
            AABB box = e.getBoundingBox().inflate(Math.max(e.getPickRadius(), 0.5));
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

    private static net.minecraft.world.phys.BlockHitResult pickBlock(Player player) {
        double range = player.blockInteractionRange();
        return Minecraft.getInstance().level.clip(new net.minecraft.world.level.ClipContext(
                player.getEyePosition(),
                player.getEyePosition().add(player.getLookAngle().scale(range)),
                net.minecraft.world.level.ClipContext.Block.OUTLINE,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                player));
    }

    private static boolean isSnapperRod(ItemStack stack) {
        return SnapperRodStorage.held(stack);
    }

    private static boolean isSnapper(ItemStack stack) {
        return SnapperManager.held(stack) || CreativeSnapperManager.held(stack);
    }

    private static boolean isBioContainer(ItemStack stack) {
        return BioContainerStorage.getValid(stack);
    }
}