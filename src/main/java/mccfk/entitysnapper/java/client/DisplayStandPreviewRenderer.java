package mccfk.entitysnapper.java.client;

import java.util.function.Consumer;

import org.joml.Matrix4f;
import org.joml.Quaternionf;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.client.DisplayStandSettingsOverlay.GizmoMode;
import mccfk.entitysnapper.java.display.DisplayConfig;
import mccfk.entitysnapper.java.registry.ModBlocks;

public class DisplayStandPreviewRenderer {

    private static final double BASE_TOP_Y = 2.0 / 16.0;
    private static final float BASE_SCALE = 68.0f;
    private static final float DEFAULT_YAW = 35.0f;
    private static final float DEFAULT_PITCH = 22.0f;
    private static final float PITCH_LIMIT = 80.0f;
    private static final float ZOOM_MIN = 0.6f;
    private static final float ZOOM_MAX = 2.0f;

    private final DisplayStandGizmo gizmo = new DisplayStandGizmo();
    private float yaw = DEFAULT_YAW;
    private float pitch = DEFAULT_PITCH;
    private float zoom = 1.0f;

    private Entity cachedEntity;
    private String cachedKey;

    public boolean inside(double mouseX, double mouseY, DisplayStandLayout layout) {
        return mouseX >= layout.previewX() && mouseX < layout.previewX() + layout.previewW()
                && mouseY >= layout.previewY() && mouseY < layout.previewY() + layout.previewH();
    }

    public void rotate(double deltaX, double deltaY) {
        yaw = (yaw + (float) deltaX * 0.5f) % 360.0f;
        pitch = Math.max(-PITCH_LIMIT, Math.min(PITCH_LIMIT, pitch + (float) deltaY * 0.5f));
    }

    public void zoom(double wheelDelta) {
        zoom = Math.max(ZOOM_MIN, Math.min(ZOOM_MAX, zoom + (float) wheelDelta * 0.1f));
    }

    public boolean beginGizmoDrag(double mouseX, double mouseY, GizmoMode mode, DisplayConfig config) {
        return gizmo.beginDrag(mouseX, mouseY, mode, config);
    }

    public boolean dragGizmo(double mouseX, double mouseY, DisplayConfig config, Consumer<DisplayConfig> updater) {
        return gizmo.drag(mouseX, mouseY, config, updater);
    }

    public void endGizmoDrag() {
        gizmo.endDrag();
    }

    public boolean gizmoDragging() {
        return gizmo.dragging();
    }

    public void render(GuiGraphics graphics, CapturedEntity captured, DisplayConfig config,
            GizmoMode gizmoMode, DisplayStandLayout layout, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        float uiScale = layout.uiScale();
        graphics.pose().pushPose();
        graphics.pose().translate(layout.previewX(), layout.previewY(), 0);
        graphics.pose().scale(uiScale, uiScale, 1.0f);
        graphics.fill(0, 0, DisplayStandLayout.PREVIEW_W, DisplayStandLayout.PREVIEW_H, 0xFF1A1A1A);
        ModUiStyle.drawBorder(graphics, DisplayStandLayout.PREVIEW_W, DisplayStandLayout.PREVIEW_H);
        graphics.pose().popPose();
        graphics.bufferSource().endBatch();

        DisplayConfig effective = config.normalized();
        Entity entity = captured == null || captured.player() ? null : getOrCreateEntity(captured, mc);
        int light = effective.lightLevel() >= 0
                ? LightTexture.pack(effective.lightLevel(), effective.lightLevel())
                : LightTexture.pack(15, 15);

        float scale = BASE_SCALE * zoom * uiScale;
        int centerX = layout.previewX() + layout.previewW() / 2;
        int centerY = layout.previewY() + layout.previewH() / 2;
        float offsetX = centerX + 10 * uiScale;
        float offsetY = centerY + 30 * uiScale;
        Matrix4f camera = new Matrix4f();
        camera.translate(offsetX, offsetY, 600);
        camera.scale(scale, -scale, scale);
        camera.rotateX((float) Math.toRadians(pitch));
        camera.rotateY((float) Math.toRadians(yaw));
        camera.translate(-0.5f, -0.6f, -0.5f);
        gizmo.setCamera(camera);

        RenderSystem.disableCull();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(offsetX, offsetY, 600);
        pose.scale(scale, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(-0.5, -0.6, -0.5);

        mc.getBlockRenderer().renderSingleBlock(
                ModBlocks.PHYSICAL_DISPLAY_STAND.get().defaultBlockState(),
                pose, graphics.bufferSource(), LightTexture.pack(15, 15), OverlayTexture.NO_OVERLAY);
        graphics.bufferSource().endBatch();

        if (entity != null) {
            entity.setNoGravity(true);
            entity.horizontalCollision = false;
            entity.verticalCollision = false;
            entity.setInvulnerable(true);
            entity.setSilent(true);

            pose.pushPose();
            pose.translate(0.5 + effective.offsetX(), BASE_TOP_Y + effective.offsetY(), 0.5 + effective.offsetZ());
            pose.mulPose(new Quaternionf().rotateXYZ(
                    (float) Math.toRadians(effective.rotX()),
                    (float) Math.toRadians(effective.rotY()),
                    (float) Math.toRadians(effective.rotZ())));
            pose.scale((float) effective.scaleX(), (float) effective.scaleY(), (float) effective.scaleZ());
            mc.getEntityRenderDispatcher().render(entity, 0.0, 0.0, 0.0, 0.0F, partialTick,
                    pose, graphics.bufferSource(), light);
            pose.popPose();
        }
        graphics.bufferSource().endBatch();

        pose.popPose();
        gizmo.render(graphics, gizmoMode, effective);
        RenderSystem.enableCull();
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
