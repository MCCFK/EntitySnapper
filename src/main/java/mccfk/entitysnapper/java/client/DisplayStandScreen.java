package mccfk.entitysnapper.java.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.display.DisplayConfig;
import mccfk.entitysnapper.java.displaystand.DisplayStandManager;
import mccfk.entitysnapper.java.menu.DisplayStandMenu;
import mccfk.entitysnapper.java.registry.ModDataComponents;

public class DisplayStandScreen extends AbstractContainerScreen<DisplayStandMenu> {

    private static final int HEADER_H = 40;
    private static final int GEAR_SIZE = 22;

    private final DisplayStandSettingsOverlay settingsOverlay;
    private final DisplayStandPreviewRenderer previewRenderer = new DisplayStandPreviewRenderer();
    private DisplayStandLayout layout = DisplayStandLayout.compute(1, 1);
    private boolean draggingPreview;

    public DisplayStandScreen(DisplayStandMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = DisplayStandLayout.PANEL_W;
        this.imageHeight = DisplayStandLayout.PANEL_H;
        this.settingsOverlay = new DisplayStandSettingsOverlay(this, menu);
    }

    @Override
    protected void init() {
        super.init();
        this.layout = DisplayStandLayout.compute(this.width, this.height);
        this.imageWidth = layout.panelW();
        this.imageHeight = layout.panelH();
        this.leftPos = layout.panelX();
        this.topPos = layout.panelY();
        settingsOverlay.refresh();
    }

    public Font getUiFont() {
        return this.font;
    }

    private double gearX() {
        return leftPos + (DisplayStandLayout.PANEL_W - 32) * layout.uiScale();
    }

    private double gearY() {
        return topPos + 10 * layout.uiScale();
    }

    private double gearSize() {
        return GEAR_SIZE * layout.uiScale();
    }

    private double toVirtualX(double mouseX) {
        return leftPos + (mouseX - leftPos) / layout.uiScale();
    }

    private double toVirtualY(double mouseY) {
        return topPos + (mouseY - topPos) / layout.uiScale();
    }

    @Override
    protected void renderSlot(GuiGraphics graphics, Slot slot) {
        graphics.pose().pushPose();
        graphics.pose().scale(layout.uiScale(), layout.uiScale(), 1.0f);
        super.renderSlot(graphics, slot);
        graphics.pose().popPose();
    }

    @Override
    protected void renderSlotHighlight(GuiGraphics graphics, Slot slot, int mouseX, int mouseY, float partialTick) {
        graphics.pose().pushPose();
        graphics.pose().scale(layout.uiScale(), layout.uiScale(), 1.0f);
        super.renderSlotHighlight(graphics, slot, mouseX, mouseY, partialTick);
        graphics.pose().popPose();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBg(graphics, partialTick, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos, topPos, 0);
        graphics.pose().scale(layout.uiScale(), layout.uiScale(), 1.0f);
        drawSlotCell(graphics, DisplayStandMenu.DISPLAY_SLOT_X, DisplayStandMenu.DISPLAY_SLOT_Y);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < DisplayStandMenu.SLOTS_PER_ROW; col++) {
                drawSlotCell(graphics,
                        DisplayStandMenu.PLAYER_SLOTS_X + col * DisplayStandMenu.SLOT_SIZE,
                        DisplayStandMenu.PLAYER_INVENTORY_Y + row * DisplayStandMenu.SLOT_SIZE);
            }
        }
        for (int col = 0; col < DisplayStandMenu.SLOTS_PER_ROW; col++) {
            drawSlotCell(graphics,
                    DisplayStandMenu.PLAYER_SLOTS_X + col * DisplayStandMenu.SLOT_SIZE,
                    DisplayStandMenu.HOTBAR_Y);
        }
        graphics.pose().popPose();
    }

    private void drawSlotCell(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 1, ModUiStyle.SLOT_BORDER);
        graphics.fill(x, y + 17, x + 18, y + 18, ModUiStyle.SLOT_BORDER);
        graphics.fill(x, y + 1, x + 1, y + 17, ModUiStyle.SLOT_BORDER);
        graphics.fill(x + 17, y + 1, x + 18, y + 17, ModUiStyle.SLOT_BORDER);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int virtualX = (int) toVirtualX(mouseX);
        int virtualY = (int) toVirtualY(mouseY);
        drawPanel(graphics, mouseX, mouseY);
        super.render(graphics, virtualX, virtualY, partialTick);
        renderTooltip(graphics, virtualX, virtualY);
        settingsOverlay.render(graphics, mouseX, mouseY, partialTick);
        previewRenderer.render(graphics, previewCaptured(), previewConfig(),
                settingsOverlay.gizmoMode(), layout, partialTick);
    }

    private CapturedEntity previewCaptured() {
        return menu.getSlot(0).getItem().get(ModDataComponents.CAPTURED_ENTITY.get());
    }

    private DisplayConfig previewConfig() {
        if (settingsOverlay.active()) {
            return settingsOverlay.getDraft();
        }
        return DisplayStandManager.readConfig(Minecraft.getInstance().level, menu.getBlockPos());
    }

    private void drawPanel(GuiGraphics graphics, double mouseX, double mouseY) {
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos, topPos, 0);
        graphics.pose().scale(layout.uiScale(), layout.uiScale(), 1.0f);
        double mx = (mouseX - leftPos) / layout.uiScale();
        double my = (mouseY - topPos) / layout.uiScale();

        graphics.fill(0, 0, DisplayStandLayout.PANEL_W, DisplayStandLayout.PANEL_H, ModUiStyle.PANEL_BG);
        graphics.fill(0, 0, DisplayStandLayout.PANEL_W, HEADER_H, ModUiStyle.HEADER_BG);
        graphics.fill(0, HEADER_H, DisplayStandLayout.PANEL_W, HEADER_H + 1, ModUiStyle.DIVIDER);
        ModUiStyle.drawBorder(graphics, DisplayStandLayout.PANEL_W, DisplayStandLayout.PANEL_H);

        Component title = Component.translatable("block.entitysnapper.physical_display_stand");
        graphics.drawString(this.font, title, 14, 12, ModUiStyle.TITLE_COLOR, false);
        graphics.drawString(this.font, Component.translatable("entitysnapper.display_stand.slot_hint"),
                14, 25, ModUiStyle.SUBTITLE_COLOR, false);

        boolean gearHover = !settingsOverlay.active()
                && mx >= DisplayStandLayout.PANEL_W - 32
                && mx < DisplayStandLayout.PANEL_W - 32 + GEAR_SIZE
                && my >= 10 && my < 10 + GEAR_SIZE;
        ModUiStyle.drawButton(graphics, DisplayStandLayout.PANEL_W - 32, 10, GEAR_SIZE, GEAR_SIZE,
                ModUiStyle.BTN_BG, gearHover ? ModUiStyle.BTN_BORDER_SELECTED : ModUiStyle.BTN_BORDER, mx, my);
        ModUiStyle.drawGearIcon(graphics, DisplayStandLayout.PANEL_W - 21, 21);

        graphics.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && settingsOverlay.active()
                && previewRenderer.inside(mouseX, mouseY, layout)
                && previewRenderer.beginGizmoDrag(mouseX, mouseY,
                        settingsOverlay.gizmoMode(), settingsOverlay.getDraft())) {
            return true;
        }
        if (button == 0 && previewRenderer.inside(mouseX, mouseY, layout)) {
            draggingPreview = true;
            return true;
        }
        if (settingsOverlay.active()) {
            return settingsOverlay.mouseClicked(mouseX, mouseY, button);
        }
        if (button == 0 && mouseX >= gearX() && mouseX < gearX() + gearSize()
                && mouseY >= gearY() && mouseY < gearY() + gearSize()) {
            settingsOverlay.open();
            return true;
        }
        return super.mouseClicked(toVirtualX(mouseX), toVirtualY(mouseY), button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (previewRenderer.gizmoDragging()) {
            return previewRenderer.dragGizmo(mouseX, mouseY,
                    settingsOverlay.getDraft(), settingsOverlay::setDraft);
        }
        if (draggingPreview) {
            previewRenderer.rotate(dragX, dragY);
            return true;
        }
        if (settingsOverlay.active()) {
            return settingsOverlay.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }
        return super.mouseDragged(toVirtualX(mouseX), toVirtualY(mouseY), button,
                dragX / layout.uiScale(), dragY / layout.uiScale());
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (previewRenderer.gizmoDragging()) {
            previewRenderer.endGizmoDrag();
            return true;
        }
        if (draggingPreview) {
            draggingPreview = false;
            return true;
        }
        if (settingsOverlay.active()) {
            return settingsOverlay.mouseReleased(mouseX, mouseY, button);
        }
        return super.mouseReleased(toVirtualX(mouseX), toVirtualY(mouseY), button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (previewRenderer.inside(mouseX, mouseY, layout)) {
            previewRenderer.zoom(scrollY);
            return true;
        }
        return super.mouseScrolled(toVirtualX(mouseX), toVirtualY(mouseY), scrollX, scrollY);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (settingsOverlay.active()) {
            return settingsOverlay.charTyped(codePoint, modifiers);
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (settingsOverlay.active()) {
            return settingsOverlay.keyPressed(keyCode, scanCode, modifiers);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (settingsOverlay.active()) {
            settingsOverlay.attemptClose();
            return;
        }
        super.onClose();
    }
}
