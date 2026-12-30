package mccfk.entitysnapper.java.bio_container;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.capture.CapturedEntity;

public final class BioContainerCapture {

    private BioContainerCapture() {
    }

    public static ItemStack create(CapturedEntity data, CapturedEntity.CaptureSettings defaults) {
        return BioContainerStorage.of(BioContainerData.withSettings(data, defaults));
    }

    public static void give(Player player, ItemStack result) {
        if (!player.getInventory().add(result)) {
            player.drop(result, false);
        }
    }
}
