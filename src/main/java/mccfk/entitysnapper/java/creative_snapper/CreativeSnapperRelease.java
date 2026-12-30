package mccfk.entitysnapper.java.creative_snapper;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.capture.PlacementHelper;

public final class CreativeSnapperRelease {

    private CreativeSnapperRelease() {
    }

    public static boolean release(Level level, Player player, ItemStack stack) {
        CapturedEntity captured = CreativeSnapperStorage.get(stack);
        if (captured == null) {
            return false;
        }
        EntityType<?> type = captured.resolveType();
        Vec3 pos = PlacementHelper.computePlacement(level, player,
                player.getEyePosition(), player.getLookAngle(), type);
        Entity released = CreativeSnapperData.restore((ServerLevel) level, captured, pos,
                player.getYRot(), player.getXRot());
        if (released == null) {
            player.displayClientMessage(Component.translatable("item.entitysnapper.release_failed")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }
        CreativeSnapperStorage.clear(stack);
        return true;
    }
}
