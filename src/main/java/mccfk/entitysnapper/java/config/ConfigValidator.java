package mccfk.entitysnapper.java.config;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.fml.event.config.ModConfigEvent;

public final class ConfigValidator {

    private ConfigValidator() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(ConfigValidator::onLoad);
        modBus.addListener(ConfigValidator::onReload);
        NeoForge.EVENT_BUS.addListener(ConfigValidator::onServerStarting);
    }

    private static void onLoad(ModConfigEvent.Loading event) {
        validate();
    }

    private static void onReload(ModConfigEvent.Reloading event) {
        validate();
    }

    private static void onServerStarting(ServerStartingEvent event) {
        validate();
    }

    private static void validate() {
        SnapperConfig config = SnapperConfig.get();
        if (config.blacklistEnabled() && config.whitelistEnabled()) {
            resetExclusiveSwitches();
        }
    }

    private static void resetExclusiveSwitches() {
        SnapperConfig config = SnapperConfig.get();
        config.rawBlacklistEnabled().set(SnapperConfig.DEFAULT_BLACKLIST_ENABLED);
        config.rawWhitelistEnabled().set(SnapperConfig.DEFAULT_WHITELIST_ENABLED);
    }
}