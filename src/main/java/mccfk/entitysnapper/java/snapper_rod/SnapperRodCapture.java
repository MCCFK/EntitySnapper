package mccfk.entitysnapper.java.snapper_rod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.bio_container.BioContainerCapture;
import mccfk.entitysnapper.java.bio_container.BioContainerData;
import mccfk.entitysnapper.java.capture.CaptureEvents;
import mccfk.entitysnapper.java.capture.CapturePermission;
import mccfk.entitysnapper.java.capture.CaptureService;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.capture.EntityRaycaster;
import mccfk.entitysnapper.java.capture.SnapperRodConfig;
import mccfk.entitysnapper.java.creative_snapper.CreativeSnapperStorage;
import mccfk.entitysnapper.java.snapper.SnapperData;
import mccfk.entitysnapper.java.snapper.SnapperStorage;
import mccfk.entitysnapper.java.staging.StagingArea;

public final class SnapperRodCapture {

    private static final double CREATIVE_RAY_RANGE = 512.0;

    private SnapperRodCapture() {
    }

    public static boolean capture(Player player, InteractionHand hand, ItemStack rod, Entity target) {
        if (player.isSpectator() || player.level().isClientSide || !SnapperRodStorage.held(rod)) {
            return false;
        }
        target = EntityRaycaster.resolve(target);
        if (target instanceof Player && !CapturePermission.canCapture(player, true, target)) {
            return false;
        }
        SnapperRodConfig config = SnapperRodStorage.read(rod);
        CapturedEntity data;
        if (target instanceof ServerPlayer targetPlayer) {
            data = CapturedEntity.forPlayer(targetPlayer.getUUID());
            StagingArea.moveToStaging(targetPlayer);
        } else {
            data = switch (config.captureMode()) {
                case CONTAINER -> BioContainerData.serialize(target);
                case SNAPPER, CREATIVE_SNAPPER -> SnapperData.serialize(target);
            };
            if (!CaptureService.removeFromWorld(target)) {
                return false;
            }
        }
        ItemStack result = switch (config.captureMode()) {
            case CONTAINER -> BioContainerCapture.create(data, config.containerDefaults());
            case SNAPPER -> SnapperStorage.of(data);
            case CREATIVE_SNAPPER -> CreativeSnapperStorage.of(data);
        };
        if (!player.getInventory().add(result)) {
            player.drop(result, false);
        }
        CaptureEvents.JUST_CAPTURED.set(true);
        return true;
    }

    public static boolean raycast(Player player, InteractionHand hand) {
        Entity target = EntityRaycaster.raycast(player, CREATIVE_RAY_RANGE);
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
