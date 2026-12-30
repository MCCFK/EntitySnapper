package mccfk.entitysnapper.java.snapper_rod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.capture.EntityGrantService;
import mccfk.entitysnapper.java.capture.SnapperRodConfig;
import mccfk.entitysnapper.java.network.SnapperRodConfigPayload;

public final class SnapperRodConfigSync {

    private SnapperRodConfigSync() {
    }

    public static void apply(ServerPlayer player, SnapperRodConfigPayload payload) {
        InteractionHand hand = payload.hand();
        ItemStack stack = player.getItemInHand(hand);
        if (!SnapperRodStorage.held(stack)) {
            InteractionHand other = hand == InteractionHand.MAIN_HAND
                    ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack otherStack = player.getItemInHand(other);
            if (SnapperRodStorage.held(otherStack)) {
                hand = other;
                stack = otherStack;
            }
        }
        if (!SnapperRodStorage.held(stack)) {
            return;
        }
        SnapperRodConfig config = payload.config().normalized();
        if (payload.action() == SnapperRodConfigPayload.ACTION_SAVE) {
            SnapperRodStorage.write(stack, config);
            player.containerMenu.broadcastChanges();
            player.getInventory().setChanged();
            return;
        }
        EntityGrantService.GrantStyle style = payload.action() == SnapperRodConfigPayload.ACTION_GRANT_NESTED_BOX
                ? EntityGrantService.GrantStyle.NESTED_ONE_BOX
                : EntityGrantService.GrantStyle.SINGLE_BOXES;
        EntityGrantService.grant(player, config.containerDefaults(), style);
    }
}
