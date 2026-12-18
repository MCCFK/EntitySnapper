package mccfk.entitysnapper.java.client;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.EntitySnapper;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.registry.ModDataComponents;

public class BioContainerRenderer extends BlockEntityWithoutLevelRenderer {

    private static final String TECHNICAL_PATH = "technical_entity_texture";

    private static final float ICON_UNITS = 1.0F;

    public BioContainerRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
        super(dispatcher, modelSet);
    }

    public static ResourceLocation emptyTexture() {
        return EntitySnapper.id("item/bio_container");
    }

    public static ResourceLocation defaultTexture() {
        return EntitySnapper.id(TECHNICAL_PATH + "/default_texture");
    }

    public static ResourceLocation iconFor(ItemStack stack, CapturedEntity captured) {
        if (captured == null) {
            return emptyTexture();
        }
        ResourceLocation id = ResourceLocation.tryParse(captured.entityType());
        if (id == null) {
            return defaultTexture();
        }
        ResourceLocation texture = EntitySnapper.id(TECHNICAL_PATH + "/" + id.getNamespace() + "/" + id.getPath());
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
        if (!MissingTextureAtlasSprite.getLocation().equals(sprite.contents().name())) {
            return texture;
        }
        return defaultTexture();
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext transformType, PoseStack poseStack,
            MultiBufferSource buffer, int packedLight, int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();
        CapturedEntity captured = stack.get(ModDataComponents.CAPTURED_ENTITY.get());
        ResourceLocation texture = iconFor(stack, captured);
        TextureAtlasSprite sprite = mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
        RenderType renderType = RenderType.itemEntityTranslucentCull(InventoryMenu.BLOCK_ATLAS);
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(buffer, renderType, true, stack.hasFoil());
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        float half = ICON_UNITS * 0.5F;
        float u0 = sprite.getU0();
        float u1 = sprite.getU1();
        float v0 = sprite.getV0();
        float v1 = sprite.getV1();
        Matrix4f pose = poseStack.last().pose();
        int fullLight = LightTexture.FULL_BRIGHT;
        planarQuad(consumer, pose, -half, -half, ICON_UNITS, u0, v0, u1, v1, fullLight, packedOverlay, 0.0F, 1.0F, false);
        planarQuad(consumer, pose, -half, -half, ICON_UNITS, u0, v0, u1, v1, fullLight, packedOverlay, 0.01F, -1.0F, true);
        poseStack.popPose();
    }

    private static void planarQuad(VertexConsumer consumer, Matrix4f pose, float x, float y, float size,
            float u0, float v0, float u1, float v1, int packedLight, int packedOverlay, float offsetZ, float normalZ,
            boolean flip) {
        float z = offsetZ;
        float top = y + size;
        float right = x + size;
        if (flip) {
            addVertex(consumer, pose, x, y, z, u0, v1, packedLight, packedOverlay, normalZ);
            addVertex(consumer, pose, right, y, z, u1, v1, packedLight, packedOverlay, normalZ);
            addVertex(consumer, pose, right, top, z, u1, v0, packedLight, packedOverlay, normalZ);
            addVertex(consumer, pose, x, top, z, u0, v0, packedLight, packedOverlay, normalZ);
        } else {
            addVertex(consumer, pose, x, y, z, u0, v1, packedLight, packedOverlay, normalZ);
            addVertex(consumer, pose, x, top, z, u0, v0, packedLight, packedOverlay, normalZ);
            addVertex(consumer, pose, right, top, z, u1, v0, packedLight, packedOverlay, normalZ);
            addVertex(consumer, pose, right, y, z, u1, v1, packedLight, packedOverlay, normalZ);
        }
    }

    private static void addVertex(VertexConsumer consumer, Matrix4f pose, float x, float y, float z, float u, float v,
            int packedLight, int packedOverlay, float normalZ) {
        consumer.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(packedOverlay)
                .setLight(packedLight).setNormal(0.0F, 0.0F, normalZ);
    }
}