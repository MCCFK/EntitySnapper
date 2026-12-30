package mccfk.entitysnapper.java.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import java.util.Set;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import mccfk.entitysnapper.java.EntitySnapper;
import mccfk.entitysnapper.java.registry.ModDataComponents;
import mccfk.entitysnapper.java.registry.ModBlockEntities;
import mccfk.entitysnapper.java.registry.ModItems;
import mccfk.entitysnapper.java.registry.ModMenuTypes;

public final class ClientSetup {

    private static volatile SnapperItemRenderer snapperRenderer;
    private static volatile BioContainerRenderer bioRenderer;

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

    public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.DISPLAY_STAND.get(), DisplayStandScreen::new);
    }

    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.PHYSICAL_DISPLAY_STAND.get(),
                context -> new DisplayStandRenderer());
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
        Set<ResourceLocation> targets = Set.of(
                EntitySnapper.id("bio_container"),
                EntitySnapper.id("bio_container_empty"),
                EntitySnapper.id("bio_container_entity"),
                EntitySnapper.id("entity_snapper"),
                EntitySnapper.id("creative_entity_snapper"));
        for (var entry : event.getModels().entrySet()) {
            ModelResourceLocation key = entry.getKey();
            ResourceLocation id = key.id();
            if (!id.getNamespace().equals(EntitySnapper.MODID)) {
                continue;
            }
            if (targets.contains(id)) {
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
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BioContainerRenderer getCustomRenderer() {
                return ClientSetup.getBioRenderer();
            }
        }, ModItems.BIO_CONTAINER.get());
    }

    public static BioContainerRenderer getBioRenderer() {
        BioContainerRenderer r = bioRenderer;
        if (r == null) {
            Minecraft mc = Minecraft.getInstance();
            bioRenderer = r = new BioContainerRenderer(
                    mc.getBlockEntityRenderDispatcher(),
                    mc.getEntityModels());
        }
        return r;
    }

    static void renderQuads(ItemRenderer itemRenderer, BakedModel model, ItemStack stack, PoseStack poseStack,
            MultiBufferSource buffer, int packedLight) {
        boolean fabulous = true;
        for (BakedModel passModel : model.getRenderPasses(stack, fabulous)) {
            for (var renderType : passModel.getRenderTypes(stack, fabulous)) {
                var vertexConsumer = ItemRenderer.getFoilBufferDirect(buffer, renderType, false, stack.hasFoil());
                itemRenderer.renderModelLists(passModel, stack, packedLight, 0, poseStack, vertexConsumer);
            }
        }
    }
}