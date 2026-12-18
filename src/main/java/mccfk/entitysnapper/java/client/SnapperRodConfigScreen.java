package mccfk.entitysnapper.java.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.capture.CaptureFreeze;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.capture.SnapperRodConfig;
import mccfk.entitysnapper.java.network.SnapperNetwork;
import mccfk.entitysnapper.java.network.SnapperRodConfigPayload;
import mccfk.entitysnapper.java.registry.ModDataComponents;

public class SnapperRodConfigScreen extends Screen {

    private static final int PANEL_W = 420;
    private static final int PANEL_H = 300;
    private static final int HEADER_H = 40;
    private static final int ROW_H = 22;
    private static final int CHIP_H = 18;

    private static final int PANEL_BG = 0xFF232323;
    private static final int HEADER_BG = 0xFF2E2E2E;
    private static final int DIVIDER = 0xFF4A4A4A;
    private static final int PANEL_BORDER = 0xFF101010;
    private static final int TITLE_COLOR = 0xFFE8E8E8;
    private static final int SUBTITLE_COLOR = 0xFF9E9E9E;
    private static final int LABEL_COLOR = 0xFFD0D0D0;
    private static final int VALUE_COLOR = 0xFFE8E8E8;
    private static final int BTN_BG = 0xFF3A3A3A;
    private static final int BTN_BG_SELECTED = 0xFF2E5A3E;
    private static final int BTN_BG_HOVER = 0xFF4A4A4A;
    private static final int BTN_BORDER = 0xFF606060;
    private static final int BTN_BORDER_SELECTED = 0xFF7FBF9A;
    private static final int ON_ACCENT = 0xFF9AD9B0;
    private static final int DONE_BG = 0xFF2E4A36;
    private static final int DONE_BORDER = 0xFF6FAF88;
    private static final int CANCEL_BG = 0xFF4A2E2E;
    private static final int CANCEL_BORDER = 0xFFAF7A7A;

    private final InteractionHand hand;
    private final String rodName;

    private final CapturedEntity.CaptureSettings containerDefaultsOriginal;
    private final SnapperRodConfig.CaptureMode captureModeOriginal;
    private final boolean grantSupportingOriginal;
    private CapturedEntity.CaptureSettings containerDefaults;
    private SnapperRodConfig.CaptureMode captureMode;
    private boolean grantSupporting;

    private float uiScale = 1.0f;
    private int panelLeft;
    private int panelTop;

    private final List<HitBox> hitBoxes = new ArrayList<>();
    private final List<LabelRow> labels = new ArrayList<>();

    private record HitBox(int x, int y, int w, int h, boolean selected, Runnable action) {
        boolean inside(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private record LabelRow(int x, int y, String text, int color) {
    }

    public SnapperRodConfigScreen(InteractionHand hand, ItemStack stack) {
        super(Component.translatable("entitysnapper.snapper.config.title"));
        this.hand = hand;
        this.rodName = Component.translatable("item.entitysnapper.creative_snapper_rod").getString();
        SnapperRodConfig config = stack.get(ModDataComponents.SNAPPER_ROD_CONFIG.get());
        if (config == null) {
            config = SnapperRodConfig.DEFAULT;
        }
        this.containerDefaultsOriginal = config.containerDefaults().normalized();
        this.captureModeOriginal = config.captureMode();
        this.grantSupportingOriginal = config.grantSupportingEntities();
        this.containerDefaults = containerDefaultsOriginal;
        this.captureMode = captureModeOriginal;
        this.grantSupporting = grantSupportingOriginal;
    }

    private static String t(String key) {
        return Component.translatable(key).getString();
    }

    @Override
    protected void init() {
        int availW = this.width - 24;
        int availH = this.height - 24;
        this.uiScale = Math.min(1.0f, Math.min(availW / (float) PANEL_W, availH / (float) PANEL_H));
        this.panelLeft = (int) Math.max(0, (this.width - PANEL_W * uiScale) / 2);
        this.panelTop = (int) Math.max(0, (this.height - PANEL_H * uiScale) / 2);
        this.hitBoxes.clear();
        this.labels.clear();
        this.clearWidgets();
        buildLayout();
    }

    private void rebuild() {
        this.hitBoxes.clear();
        this.labels.clear();
        buildLayout();
    }

    private SnapperRodConfig currentConfig() {
        return new SnapperRodConfig(captureMode, grantSupporting, containerDefaults).normalized();
    }

    private boolean isDirty() {
        return captureMode != captureModeOriginal
                || grantSupporting != grantSupportingOriginal
                || !containerDefaults.normalized().equals(containerDefaultsOriginal);
    }

    private ItemStack heldStack() {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return null;
        }
        return player.getItemInHand(hand);
    }

    private void buildLayout() {
        int contentX = 14;
        int contentW = PANEL_W - 28;
        int childX = contentX + 14;
        int childW = (contentW - 14 - 6) / 2;
        int y = HEADER_H + 12;

        labels.add(new LabelRow(childX, y + 2, t("entitysnapper.snapper.config.capture_result"), LABEL_COLOR));
        y += ROW_H;

        addChildChip(childX, y, childW, CHIP_H, t("entitysnapper.snapper.config.mode.container"),
                captureMode == SnapperRodConfig.CaptureMode.CONTAINER,
                () -> selectMode(SnapperRodConfig.CaptureMode.CONTAINER));
        addChildChip(childX + childW + 6, y, childW, CHIP_H,
                t("entitysnapper.snapper.config.mode.snapper"),
                captureMode == SnapperRodConfig.CaptureMode.SNAPPER,
                () -> selectMode(SnapperRodConfig.CaptureMode.SNAPPER));
        y += CHIP_H + 4;
        addChildChip(childX, y, childW, CHIP_H,
                t("entitysnapper.snapper.config.mode.creative_snapper"),
                captureMode == SnapperRodConfig.CaptureMode.CREATIVE_SNAPPER,
                () -> selectMode(SnapperRodConfig.CaptureMode.CREATIVE_SNAPPER));
        y += CHIP_H + 8;

        int fieldRight = childX + childW * 2 + 6;
        labels.add(new LabelRow(childX, y + 2, t("entitysnapper.snapper.config.container_defaults.edit"),
                LABEL_COLOR));
        int editW = 130;
        hitBoxes.add(new HitBox(fieldRight - editW, y, editW, CHIP_H, false, this::openContainerDefaults));
        labels.add(new LabelRow(fieldRight - editW + 8, y + 5,
                t("entitysnapper.snapper.config.container_defaults.edit.action"), ON_ACCENT));
        y += CHIP_H + 10;

        labels.add(new LabelRow(contentX, y + 2, t("entitysnapper.snapper.config.grant.title"), LABEL_COLOR));
        y += ROW_H;

        addChildChip(childX, y, childW, CHIP_H, t("entitysnapper.snapper.config.grant.multiple"),
                false, () -> sendGrant(SnapperRodConfigPayload.ACTION_GRANT_SINGLE_BOXES));
        addChildChip(childX + childW + 6, y, childW, CHIP_H,
                t("entitysnapper.snapper.config.grant.nested"),
                false, () -> sendGrant(SnapperRodConfigPayload.ACTION_GRANT_NESTED_BOX));

        int btnY = PANEL_H - 34;
        int btnW = (contentW - 8) / 2;
        hitBoxes.add(new HitBox(contentX, btnY, btnW, 20, false, this::saveAndClose));
        hitBoxes.add(new HitBox(contentX + btnW + 8, btnY, btnW, 20, false, this::attemptClose));
    }

    private void addChildChip(int x, int y, int w, int h, String text, boolean selected, Runnable action) {
        hitBoxes.add(new HitBox(x, y, w, h, selected, action));
        int tw = this.font.width(text);
        int tx = x + Math.max(8, (w - tw) / 2);
        labels.add(new LabelRow(tx, y + (h - 8) / 2 + 1, text, selected ? ON_ACCENT : VALUE_COLOR));
    }

    private void selectMode(SnapperRodConfig.CaptureMode mode) {
        captureMode = mode;
        rebuild();
    }

    private void openContainerDefaults() {
        CaptureFreeze.freeze(currentConfig().containerDefaults());
        Minecraft.getInstance().setScreen(new BioContainerConfigScreen(hand, null, true, this::onDefaultsChanged));
    }

    private void onDefaultsChanged(CapturedEntity.CaptureSettings settings) {
        containerDefaults = settings;
        CaptureFreeze.clear();
        this.init();
        Minecraft.getInstance().setScreen(this);
    }

    private void saveConfig() {
        ItemStack held = heldStack();
        if (held == null) {
            return;
        }
        SnapperRodConfig config = currentConfig();
        held.set(ModDataComponents.SNAPPER_ROD_CONFIG.get(), config);
        SnapperNetwork.sendRodConfig(hand, SnapperRodConfigPayload.ACTION_SAVE, config);
    }

    private void saveAndClose() {
        saveConfig();
        CaptureFreeze.clear();
        Minecraft.getInstance().setScreen(null);
    }

    private void sendGrant(int action) {
        saveConfig();
        SnapperNetwork.sendRodConfig(hand, action, currentConfig());
    }

    private void attemptClose() {
        Minecraft mc = Minecraft.getInstance();
        if (isDirty()) {
            mc.setScreen(new ExitConfirmScreen(this, this::saveAndClose, this::discardAndClose));
            return;
        }
        discardAndClose();
    }

    private void discardAndClose() {
        CaptureFreeze.clear();
        Minecraft.getInstance().setScreen(null);
    }

    private double toLocalX(double mouseX) {
        return (mouseX - panelLeft) / uiScale;
    }

    private double toLocalY(double mouseY) {
        return (mouseY - panelTop) / uiScale;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            double lx = toLocalX(mouseX);
            double ly = toLocalY(mouseY);
            for (HitBox box : hitBoxes) {
                if (box.inside(lx, ly)) {
                    box.action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            attemptClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        attemptClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        double lx = toLocalX(mouseX);
        double ly = toLocalY(mouseY);
        graphics.pose().pushPose();
        graphics.pose().translate(panelLeft, panelTop, 0);
        graphics.pose().scale(uiScale, uiScale, 1.0f);

        int w = PANEL_W;
        int h = PANEL_H;
        graphics.fill(0, 0, w, h, PANEL_BG);
        graphics.fill(0, 0, w, HEADER_H, HEADER_BG);
        graphics.fill(0, HEADER_H, w, HEADER_H + 1, DIVIDER);
        drawBorder(graphics, w, h);

        Component title = Component.translatable("entitysnapper.snapper.config.title");
        graphics.drawString(this.font, title, 14, 12, TITLE_COLOR, false);
        graphics.drawString(this.font, rodName, 14, 25, SUBTITLE_COLOR, false);

        for (HitBox box : hitBoxes) {
            drawHitBox(graphics, box, lx, ly);
        }
        for (LabelRow label : labels) {
            graphics.drawString(this.font, label.text(), label.x(), label.y(), label.color(), false);
        }
        drawFooter(graphics, lx, ly);
        graphics.pose().popPose();
    }

    private static void drawBorder(GuiGraphics graphics, int w, int h) {
        graphics.fill(0, 0, w, 1, PANEL_BORDER);
        graphics.fill(0, h - 1, w, h, PANEL_BORDER);
        graphics.fill(0, 0, 1, h, PANEL_BORDER);
        graphics.fill(w - 1, 0, w, h, PANEL_BORDER);
    }

    private void drawHitBox(GuiGraphics graphics, HitBox box, double mx, double my) {
        boolean hover = box.inside(mx, my);
        int border = box.selected() ? BTN_BORDER_SELECTED : BTN_BORDER;
        int bg = box.selected() ? BTN_BG_SELECTED : (hover ? BTN_BG_HOVER : BTN_BG);
        graphics.fill(box.x() - 1, box.y() - 1, box.x() + box.w() + 1, box.y() + box.h() + 1, border);
        graphics.fill(box.x(), box.y(), box.x() + box.w(), box.y() + box.h(), bg);
    }

    private void drawFooter(GuiGraphics graphics, double mx, double my) {
        int contentX = 14;
        int contentW = PANEL_W - 28;
        int btnY = PANEL_H - 34;
        int btnW = (contentW - 8) / 2;
        drawFooterButton(graphics, contentX, btnY, btnW, 20, false, mx, my);
        drawFooterButton(graphics, contentX + btnW + 8, btnY, btnW, 20, true, mx, my);
    }

    private void drawFooterButton(GuiGraphics graphics, int x, int y, int w, int h, boolean cancel,
            double mx, double my) {
        int bg = cancel ? CANCEL_BG : DONE_BG;
        int border = cancel ? CANCEL_BORDER : DONE_BORDER;
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, border);
        graphics.fill(x, y, x + w, y + h, hover ? BTN_BG_HOVER : bg);
        Component text = cancel
                ? Component.translatable("gui.cancel")
                : Component.translatable("gui.done");
        int tw = this.font.width(text);
        graphics.drawString(this.font, text, x + (w - tw) / 2, y + (h - 8) / 2 + 1,
                hover ? TITLE_COLOR : VALUE_COLOR, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}