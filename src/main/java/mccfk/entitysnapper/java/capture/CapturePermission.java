package mccfk.entitysnapper.java.capture;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import mccfk.entitysnapper.java.config.SnapperConfig;

public final class CapturePermission {

    private CapturePermission() {
    }

    public static boolean canCapture(Player player, boolean creative, Entity target) {
        if (creative) {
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

    public static void deny(Player player, String key) {
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.RED), true);
    }
}
