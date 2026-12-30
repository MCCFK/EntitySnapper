package mccfk.entitysnapper.java.client;

import org.joml.Quaternionf;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.blockentity.PhysicalDisplayStandBlockEntity;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.display.DisplayConfig;
import mccfk.entitysnapper.java.registry.ModDataComponents;

public class DisplayStandRenderer implements BlockEntityRenderer<PhysicalDisplayStandBlockEntity> {

    private static final double BASE_TOP_Y = 2.0 / 16.0;

    private Entity cachedEntity;
    private String cachedKey;

    @Override
    public void render(PhysicalDisplayStandBlockEntity blockEntity, float partialTick, PoseStack poseStack,
            MultiBufferSource buffer, int packedLight, int packedOverlay) {
        ItemStack stack = blockEntity.getDisplayItem();
        CapturedEntity captured = stack.get(ModDataComponents.CAPTURED_ENTITY.get());
        if (captured == null || captured.player()) {
            return;
        }
        EntityType<?> type = captured.resolveType();
        if (type == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Entity entity = getOrCreateEntity(captured, mc);
        if (entity == null) {
            return;
        }
        entity.setNoGravity(true);
        entity.horizontalCollision = false;
        entity.verticalCollision = false;
        entity.setInvulnerable(true);
        entity.setSilent(true);

        DisplayConfig config = blockEntity.getConfig().normalized();
        int renderLight = config.lightLevel() >= 0
                ? LightTexture.pack(config.lightLevel(), config.lightLevel())
                : packedLight;

        poseStack.pushPose();
        poseStack.translate(0.5 + config.offsetX(), BASE_TOP_Y + config.offsetY(), 0.5 + config.offsetZ());
        poseStack.mulPose(new Quaternionf().rotateXYZ(
                (float) Math.toRadians(config.rotX()),
                (float) Math.toRadians(config.rotY()),
                (float) Math.toRadians(config.rotZ())));
        poseStack.scale((float) config.scaleX(), (float) config.scaleY(), (float) config.scaleZ());

        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        dispatcher.render(entity, 0.0, 0.0, 0.0, 0.0F, partialTick, poseStack, buffer, renderLight);
        poseStack.popPose();
    }

    private Entity getOrCreateEntity(CapturedEntity captured, Minecraft mc) {
        String key = captured.entityType() + "#" + captured.data().hashCode();
        if (cachedEntity != null && key.equals(cachedKey) && !cachedEntity.isRemoved()) {
            return cachedEntity;
        }
        CompoundTag entityTag = captured.data().copy();
        entityTag.putString("id", captured.entityType());
        Entity entity = EntityType.create(entityTag, mc.level).orElse(null);
        if (entity != null) {
            cachedEntity = entity;
            cachedKey = key;
        }
        return entity;
    }
}
