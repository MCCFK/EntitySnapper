package mccfk.entitysnapper.java.snapper;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.capture.CaptureEvents;
import mccfk.entitysnapper.java.capture.CapturePermission;
import mccfk.entitysnapper.java.capture.CaptureService;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.capture.EntityRaycaster;
import mccfk.entitysnapper.java.staging.StagingArea;

public final class SnapperCapture {

    private SnapperCapture() {
    }

    public static boolean capture(Player player, InteractionHand hand, ItemStack stack, Entity target) {
        if (player.isSpectator() || player.level().isClientSide) {
            return false;
        }
        target = EntityRaycaster.resolve(target);
        if (!CapturePermission.canCapture(player, false, target)) {
            return false;
        }
        ItemStack captured = stack.copy();
        captured.setCount(1);
        if (target instanceof ServerPlayer targetPlayer) {
            CapturedEntity data = SnapperData.forPlayer(targetPlayer);
            SnapperStorage.set(captured, data);
            StagingArea.moveToStaging(targetPlayer);
        } else {
            CapturedEntity data = SnapperData.serialize(target);
            if (!CaptureService.removeFromWorld(target)) {
                return false;
            }
            SnapperStorage.set(captured, data);
        }
        if (stack.getCount() > 1) {
            stack.shrink(1);
            if (!player.getInventory().add(captured)) {
                player.drop(captured, false);
            }
        } else {
            player.setItemInHand(hand, captured);
        }
        CaptureEvents.JUST_CAPTURED.set(true);
        return true;
    }

    public static boolean raycast(Player player, InteractionHand hand) {
        Entity target = EntityRaycaster.raycast(player, player.entityInteractionRange());
        if (target == null) {
            return false;
        }
        boolean ok = capture(player, hand, player.getItemInHand(hand), target);
        if (ok && hand == InteractionHand.MAIN_HAND) {
            player.swing(InteractionHand.MAIN_HAND);
        }
        return ok;
    }
}
