package mccfk.entitysnapper.java.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.registry.ModDataComponents;

public class SnapperItemRenderer extends BlockEntityWithoutLevelRenderer {

    private static final double INNER_TX = 0.5;
    private static final double INNER_TY = 0.15;
    private static final double INNER_TZ = 0.5;
    private static final float INNER_SCALE = 0.35F;

    private Entity cachedEntity;
    private String cachedEntityType;

    public SnapperItemRenderer(BlockEntityRenderDispatcher blockEntityRenderDispatcher, EntityModelSet entityModelSet) {
        super(blockEntityRenderDispatcher, entityModelSet);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext transformType, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();
        ItemRenderer itemRenderer = mc.getItemRenderer();

        BakedModel resolvedModel = itemRenderer.getModel(stack, mc.level, null, 0);
        BakedModel original = CustomBakedModelWrapper.unwrap(resolvedModel);
        renderQuads(itemRenderer, original, stack, poseStack, buffer, packedLight);

        CapturedEntity captured = stack.get(ModDataComponents.CAPTURED_ENTITY.get());
        if (captured == null || captured.player()) return;

        EntityType<?> type = captured.resolveType();
        if (type == null) return;

        Entity entity = getOrCreateEntity(captured, mc);
        if (entity == null) return;

        entity.setNoGravity(true);
        entity.horizontalCollision = false;
        entity.verticalCollision = false;
        entity.setInvulnerable(true);

        poseStack.pushPose();
        poseStack.translate(INNER_TX, INNER_TY, INNER_TZ);
        poseStack.scale(INNER_SCALE, INNER_SCALE, INNER_SCALE);

        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        dispatcher.render(entity, 0.0, 0.0, 0.0, 0.0F, 0.0F, poseStack, buffer, packedLight);

        poseStack.popPose();
    }

    private Entity getOrCreateEntity(CapturedEntity captured, Minecraft mc) {
        String typeKey = captured.entityType() + "#" + captured.data().hashCode();
        if (cachedEntity != null && typeKey.equals(cachedEntityType)) {
            return cachedEntity;
        }
        CompoundTag entityTag = captured.data().copy();
        entityTag.putString("id", captured.entityType());
        Entity entity = EntityType.create(entityTag, mc.level).orElse(null);
        if (entity != null) {
            cachedEntity = entity;
            cachedEntityType = typeKey;
        }
        return entity;
    }

    private static void renderQuads(ItemRenderer itemRenderer, BakedModel model, ItemStack stack, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        boolean fabulous = true;
        for (BakedModel passModel : model.getRenderPasses(stack, fabulous)) {
            for (var renderType : passModel.getRenderTypes(stack, fabulous)) {
                var vertexConsumer = ItemRenderer.getFoilBufferDirect(buffer, renderType, true, stack.hasFoil());
                itemRenderer.renderModelLists(passModel, stack, packedLight, 0, poseStack, vertexConsumer);
            }
        }
    }
}