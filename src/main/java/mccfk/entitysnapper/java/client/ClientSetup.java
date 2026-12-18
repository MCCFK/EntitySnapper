package mccfk.entitysnapper.java.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import mccfk.entitysnapper.java.EntitySnapper;
import mccfk.entitysnapper.java.registry.ModDataComponents;
import mccfk.entitysnapper.java.registry.ModItems;

public final class ClientSetup {

    private static volatile SnapperItemRenderer snapperRenderer;

    private ClientSetup() {
    }

    public static void init(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.registerGeneric(
                    EntitySnapper.id("has_entity"),
                    (stack, level, entity, seed) ->
                            stack.has(ModDataComponents.CAPTURED_ENTITY.get()) ? 1.0F : 0.0F);

            Minecraft mc = Minecraft.getInstance();
            snapperRenderer = new SnapperItemRenderer(
                    mc.getBlockEntityRenderDispatcher(),
                    mc.getEntityModels());
        });
    }

    public static SnapperItemRenderer getRenderer() {
        SnapperItemRenderer r = snapperRenderer;
        if (r == null) {
            Minecraft mc = Minecraft.getInstance();
            snapperRenderer = r = new SnapperItemRenderer(
                    mc.getBlockEntityRenderDispatcher(),
                    mc.getEntityModels());
        }
        return r;
    }

    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        for (var entry : event.getModels().entrySet()) {
            ResourceLocation id = entry.getKey().id();
            if (id.getNamespace().equals(EntitySnapper.MODID)) {
                entry.setValue(new CustomBakedModelWrapper(entry.getValue()));
            }
        }
    }

    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public SnapperItemRenderer getCustomRenderer() {
                return ClientSetup.getRenderer();
            }
        }, ModItems.ENTITY_SNAPPER.get(), ModItems.CREATIVE_ENTITY_SNAPPER.get());
    }
}