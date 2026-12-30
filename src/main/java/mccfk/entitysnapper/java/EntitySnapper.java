package mccfk.entitysnapper.java;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import mccfk.entitysnapper.java.capture.CaptureEvents;
import mccfk.entitysnapper.java.capture.CaptureService;
import mccfk.entitysnapper.java.client.ClientSetup;
import mccfk.entitysnapper.java.config.ConfigValidator;
import mccfk.entitysnapper.java.config.SnapperConfig;
import mccfk.entitysnapper.java.network.SnapperNetwork;
import mccfk.entitysnapper.java.registry.ModBlockEntities;
import mccfk.entitysnapper.java.registry.ModBlocks;
import mccfk.entitysnapper.java.registry.ModDataComponents;
import mccfk.entitysnapper.java.registry.ModItems;
import mccfk.entitysnapper.java.registry.ModMenuTypes;
import mccfk.entitysnapper.java.staging.StagingArea;

@Mod(EntitySnapper.MODID)
public final class EntitySnapper {

    public static final String MODID = "entitysnapper";

    public EntitySnapper(IEventBus modBus, ModContainer container) {
        ModItems.register(modBus);
        ModBlocks.register(modBus);
        ModBlockEntities.register(modBus);
        ModMenuTypes.register(modBus);
        ModDataComponents.register(modBus);
        StagingArea.register(modBus);
        CaptureEvents.register(modBus);
        SnapperNetwork.register(modBus);
        ConfigValidator.register(modBus);
        modBus.addListener((RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
                        ModBlockEntities.PHYSICAL_DISPLAY_STAND.get(),
                        (stand, side) -> stand.getItemHandler()));
        container.registerConfig(ModConfig.Type.SERVER, SnapperConfig.SPEC, "entitysnapper-server.toml");
        if (FMLEnvironment.dist == Dist.CLIENT) {
            modBus.addListener(ClientSetup::init);
            modBus.addListener(ClientSetup::onModifyBakingResult);
            modBus.addListener(ClientSetup::onRegisterClientExtensions);
            modBus.addListener(ClientSetup::onRegisterRenderers);
            modBus.addListener(ClientSetup::onRegisterMenuScreens);
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}