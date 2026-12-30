package mccfk.entitysnapper.java.bio_container;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.network.BioContainerSettingsPayload;
import mccfk.entitysnapper.java.network.BioContainerSettingsSyncPayload;

public final class BioContainerSettingsSync {

    private BioContainerSettingsSync() {
    }

    public static void apply(ServerPlayer player, BioContainerSettingsPayload payload) {
        InteractionHand hand = payload.hand();
        ItemStack stack = player.getItemInHand(hand);
        if (!BioContainerStorage.getValid(stack)) {
            InteractionHand other = hand == InteractionHand.MAIN_HAND
                    ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack otherStack = player.getItemInHand(other);
            if (BioContainerStorage.getValid(otherStack)) {
                hand = other;
                stack = otherStack;
            }
        }
        CapturedEntity captured = BioContainerStorage.get(stack);
        if (captured == null) {
            return;
        }
        CapturedEntity.CaptureSettings settings = payload.settings().normalized();
        BioContainerStorage.set(stack, BioContainerData.withSettings(captured, settings));
        player.containerMenu.broadcastChanges();
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        PacketDistributor.sendToPlayer(player, new BioContainerSettingsSyncPayload(hand, settings));
    }

    public static void applyClient(net.minecraft.world.entity.player.Player player,
            InteractionHand hand, CapturedEntity.CaptureSettings settings) {
        ItemStack stack = player.getItemInHand(hand);
        if (!BioContainerManager.held(stack)) {
            return;
        }
        CapturedEntity captured = BioContainerStorage.get(stack);
        if (captured == null) {
            return;
        }
        BioContainerStorage.set(stack, BioContainerData.withSettings(captured, settings));
    }
}
