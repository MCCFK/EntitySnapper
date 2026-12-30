package mccfk.entitysnapper.java.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import mccfk.entitysnapper.java.capture.CaptureFreeze;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.capture.SnapperRodConfig;
import mccfk.entitysnapper.java.config.LaunchMode;
import mccfk.entitysnapper.java.bio_container.BioContainerStorage;
import mccfk.entitysnapper.java.network.SnapperNetwork;
import mccfk.entitysnapper.java.registry.ModDataComponents;

public class BioContainerConfigScreen extends Screen {

    private static final int PANEL_W = 560;
    private static final int PANEL_H = 380;
    private static final int HEADER_H = 40;
    private static final int FIELD_H = 16;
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
    private static final int FIELD_BG = 0xFF1A1A1A;
    private static final int FIELD_BORDER = 0xFF3F3F3F;
    private static final int FIELD_BORDER_ACTIVE = 0xFF7FBF9A;
    private static final int BTN_BG = 0xFF3A3A3A;
    private static final int BTN_BG_SELECTED = 0xFF2E5A3E;
    private static final int BTN_BG_HOVER = 0xFF4A4A4A;
    private static final int BTN_BORDER = 0xFF606060;
    private static final int BTN_BORDER_SELECTED = 0xFF7FBF9A;
    private static final int ON_ACCENT = 0xFF9AD9B0;
    private static final int OFF_ACCENT = 0xFFC08A8A;
    private static final int DONE_BG = 0xFF2E4A36;
    private static final int DONE_BORDER = 0xFF6FAF88;
    private static final int CANCEL_BG = 0xFF4A2E2E;
    private static final int CANCEL_BORDER = 0xFFAF7A7A;

    private final InteractionHand hand;
    private final CapturedEntity captured;
    private final String entityName;
    private final String entityId;
    private final boolean defaultsMode;
    private final CaptureSettingsConsumer defaultsConsumer;
    private CapturedEntity.CaptureSettings defaultsOriginal;

    private boolean aiEnabled;
    private LaunchMode launchMode;
    private double startSpeed;
    private double acceleration;
    private double fixedSpeed;
    private double maxSpeed;
    private int despawnSeconds;

    private float uiScale = 1.0f;
    private int panelLeft;
    private int panelTop;

    private final List<HitBox> hitBoxes = new ArrayList<>();
    private final List<EditBox> editBoxes = new ArrayList<>();
    private final List<LabelRow> labels = new ArrayList<>();
    private EditBox focusedField;

    private record HitBox(int x, int y, int w, int h, boolean selected, Runnable action) {
        boolean inside(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private record LabelRow(int x, int y, String text, int color) {
    }

    public interface CaptureSettingsConsumer {
        void accept(CapturedEntity.CaptureSettings settings);
    }

    public BioContainerConfigScreen(InteractionHand hand, CapturedEntity captured) {
        this(hand, captured, false, null);
    }

    public BioContainerConfigScreen(InteractionHand hand, CapturedEntity captured, boolean defaultsMode,
            CaptureSettingsConsumer defaultsConsumer) {
        super(Component.translatable(defaultsMode
                ? "entitysnapper.snapper.config.container_defaults.title"
                : "entitysnapper.bio_container.config.title"));
        this.hand = hand;
        this.captured = captured;
        this.defaultsMode = defaultsMode;
        this.defaultsConsumer = defaultsConsumer;
        EntityType<?> type = captured == null ? null : captured.resolveType();
        this.entityId = type == null ? "?" : type.toShortString();
        this.entityName = type == null
                ? Component.translatable("item.entitysnapper.unknown").getString()
                : type.getDescription().getString();
        CapturedEntity.CaptureSettings settings = defaultsMode
                ? (CaptureFreeze.peek() == null ? SnapperRodConfig.DEFAULT_CONTAINER_SETTINGS : CaptureFreeze.peek())
                : captured.settings();
        this.defaultsOriginal = settings;
        this.aiEnabled = settings.aiEnabled();
        this.launchMode = settings.launchMode();
        this.startSpeed = settings.startSpeed();
        this.acceleration = settings.acceleration();
        this.fixedSpeed = settings.fixedSpeed();
        this.maxSpeed = settings.maxSpeed();
        this.despawnSeconds = settings.despawnSeconds();
    }

    private static String modeName(LaunchMode mode) {
        return switch (mode) {
            case INSTANT -> Component.translatable("entitysnapper.bio_container.config.mode.instant").getString();
            case ACCELERATE -> Component.translatable("entitysnapper.bio_container.config.mode.accelerate").getString();
            case FIXED -> Component.translatable("entitysnapper.bio_container.config.mode.fixed").getString();
        };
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
        this.editBoxes.clear();
        this.labels.clear();
        this.focusedField = null;
        this.clearWidgets();
        buildLayout();
    }

    private void rebuild() {
        this.rebuildWidgets();
        this.hitBoxes.clear();
        this.editBoxes.clear();
        this.labels.clear();
        this.focusedField = null;
        buildLayout();
    }

    private void buildLayout() {
        int contentX = 14;
        int contentW = PANEL_W - 28;
        int contentRight = contentX + contentW;
        int y = HEADER_H + 12;

        labels.add(new LabelRow(contentX, y + 2, t("entitysnapper.bio_container.config.ai"), LABEL_COLOR));
        addTwoState(contentRight - 120, y, 120, aiEnabled,
                t("entitysnapper.bio_container.config.ai.enabled"),
                t("entitysnapper.bio_container.config.ai.removed"),
                () -> {
                    aiEnabled = !aiEnabled;
                    rebuild();
                });
        y += ROW_H + 6;

        labels.add(new LabelRow(contentX, y + 2, t("entitysnapper.bio_container.config.mode"), LABEL_COLOR));
        y += ROW_H;

        int childX = contentX + 14;
        int childW = (contentW - 14 - 6) / 2;

        addChildChip(childX, y, childW, CHIP_H, modeName(LaunchMode.INSTANT), launchMode == LaunchMode.INSTANT,
                () -> selectMode(LaunchMode.INSTANT));
        addChildChip(childX + childW + 6, y, childW, CHIP_H, modeName(LaunchMode.ACCELERATE),
                launchMode == LaunchMode.ACCELERATE, () -> selectMode(LaunchMode.ACCELERATE));
        y += CHIP_H + 4;
        addChildChip(childX, y, childW, CHIP_H, modeName(LaunchMode.FIXED), launchMode == LaunchMode.FIXED,
                () -> selectMode(LaunchMode.FIXED));
        y += CHIP_H + 8;

        int fieldRight = childX + childW * 2 + 6;
        if (launchMode == LaunchMode.ACCELERATE) {
            y = buildAccelerateChildren(childX, fieldRight, y);
        } else {
            y = buildSpeedChild(childX, fieldRight, y);
        }

        int despawnY = Math.min(y, PANEL_H - 76);
        labels.add(new LabelRow(contentX, despawnY + 2,
                t("entitysnapper.bio_container.config.despawn"), LABEL_COLOR));
        addField(contentRight - 150, despawnY, 150, Integer.toString(despawnSeconds),
                value -> despawnSeconds = (int) Math.round(value));

        int btnY = PANEL_H - 34;
        int btnW = (contentW - 8) / 2;
        hitBoxes.add(new HitBox(contentX, btnY, btnW, 20, false, this::saveAndClose));
        hitBoxes.add(new HitBox(contentX + btnW + 8, btnY, btnW, 20, false, this::onClose));
    }

    private int buildSpeedChild(int childX, int fieldRight, int y) {
        labels.add(new LabelRow(childX, y + 2, t("entitysnapper.bio_container.config.speed"), LABEL_COLOR));
        addField(fieldRight - 150, y, 150, formatNumber(fixedSpeed), value -> fixedSpeed = value);
        return y + ROW_H + 4;
    }

    private int buildAccelerateChildren(int childX, int fieldRight, int y) {
        labels.add(new LabelRow(childX, y + 2, t("entitysnapper.bio_container.config.start_speed"), LABEL_COLOR));
        addField(fieldRight - 150, y, 150, formatNumber(startSpeed), value -> startSpeed = value);
        y += ROW_H;
        labels.add(new LabelRow(childX, y + 2, t("entitysnapper.bio_container.config.acceleration"), LABEL_COLOR));
        addField(fieldRight - 150, y, 150, formatNumber(acceleration), value -> acceleration = value);
        y += ROW_H;
        labels.add(new LabelRow(childX, y + 2, t("entitysnapper.bio_container.config.max_speed"), LABEL_COLOR));
        addField(fieldRight - 150, y, 150, formatNumber(maxSpeed), value -> maxSpeed = value);
        return y + ROW_H + 4;
    }

    private void selectMode(LaunchMode mode) {
        launchMode = mode;
        rebuild();
    }

    private void addTwoState(int x, int y, int w, boolean on, String onText, String offText, Runnable action) {
        hitBoxes.add(new HitBox(x, y, w, FIELD_H, on, action));
        labels.add(new LabelRow(x + 6, y + 4, on ? onText : offText, on ? ON_ACCENT : OFF_ACCENT));
    }

    private void addChildChip(int x, int y, int w, int h, String text, boolean selected, Runnable action) {
        hitBoxes.add(new HitBox(x, y, w, h, selected, action));
        int tw = this.font.width(text);
        int tx = x + Math.max(8, (w - tw) / 2);
        labels.add(new LabelRow(tx, y + (h - 8) / 2 + 1, text, selected ? ON_ACCENT : VALUE_COLOR));
    }

    private void addField(int x, int y, int w, String value, DoubleSetter setter) {
        EditBox box = new EditBox(this.font, x + 4, y, w - 8, FIELD_H, Component.empty());
        box.setBordered(false);
        box.setTextColor(VALUE_COLOR);
        box.setValue(value);
        box.setMaxLength(32);
        box.setFilter(input -> input.isEmpty() || input.matches("-?\\d*\\.?\\d*"));
        box.setResponder(input -> {
            Double parsed = parseNumber(input);
            if (parsed != null) {
                setter.accept(parsed);
            }
        });
        editBoxes.add(box);
    }

    private interface DoubleSetter {
        void accept(double value);
    }

    private static Double parseNumber(String input) {
        if (input == null || input.isEmpty() || input.equals("-") || input.equals(".") || input.equals("-.")) {
            return null;
        }
        try {
            return Double.parseDouble(input);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String formatNumber(Number value) {
        if (value instanceof Integer i) {
            return Integer.toString(i);
        }
        double d = value.doubleValue();
        if (d == Math.floor(d) && !Double.isInfinite(d)) {
            return Long.toString((long) d);
        }
        return String.format(Locale.ROOT, "%.2f", d);
    }

    private CapturedEntity.CaptureSettings currentSettings() {
        return new CapturedEntity.CaptureSettings(
                aiEnabled, launchMode, startSpeed, acceleration, fixedSpeed, maxSpeed, despawnSeconds).normalized();
    }

    private CapturedEntity.CaptureSettings storedSettings() {
        if (defaultsMode) {
            CapturedEntity.CaptureSettings frozen = CaptureFreeze.peek();
            return frozen == null ? SnapperRodConfig.DEFAULT_CONTAINER_SETTINGS : frozen.normalized();
        }
        if (captured == null) {
            return SnapperRodConfig.DEFAULT_CONTAINER_SETTINGS;
        }
        return captured.settings().normalized();
    }

    private boolean isDirty() {
        return !currentSettings().equals(storedSettings());
    }

    private void saveAndClose() {
        CapturedEntity.CaptureSettings settings = currentSettings();
        if (defaultsMode) {
            if (defaultsConsumer != null) {
                defaultsConsumer.accept(settings);
            }
            return;
        }
        var player = Minecraft.getInstance().player;
        if (player != null) {
            ItemStack held = player.getItemInHand(hand);
            CapturedEntity current = BioContainerStorage.get(held);
            if (current != null) {
                held.set(ModDataComponents.CAPTURED_ENTITY.get(), current.withSettings(settings));
            }
        }
        SnapperNetwork.sendSettings(hand, settings);
        CaptureFreeze.clear();
        Minecraft.getInstance().setScreen(null);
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
        if (defaultsMode) {
            CaptureFreeze.clear();
            if (defaultsConsumer != null) {
                defaultsConsumer.accept(defaultsOriginal);
                return;
            }
        }
        CaptureFreeze.clear();
        Minecraft.getInstance().setScreen(null);
    }

    @Override
    public void onClose() {
        attemptClose();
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
            EditBox field = null;
            for (EditBox box : editBoxes) {
                if (lx >= box.getX() - 4 && lx < box.getX() + box.getWidth() + 4
                        && ly >= box.getY() - 3 && ly < box.getY() + box.getHeight() + 3) {
                    field = box;
                }
            }
            if (field != null) {
                for (EditBox box : editBoxes) {
                    box.setFocused(box == field);
                }
                this.focusedField = field;
                field.mouseClicked(lx, ly, button);
                return true;
            }
            HitBox hit = null;
            for (HitBox box : hitBoxes) {
                if (box.inside(lx, ly)) {
                    hit = box;
                }
            }
            if (hit != null) {
                hit.action().run();
                return true;
            }
            for (EditBox box : editBoxes) {
                box.setFocused(false);
            }
            this.focusedField = null;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (focusedField != null) {
            focusedField.mouseDragged(toLocalX(mouseX), toLocalY(mouseY), button, dragX, dragY);
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (focusedField != null) {
            focusedField.mouseReleased(toLocalX(mouseX), toLocalY(mouseY), button);
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (focusedField != null) {
            return focusedField.charTyped(codePoint, modifiers);
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (focusedField != null) {
            if (keyCode == 256 || keyCode == 257 || keyCode == 335) {
                for (EditBox box : editBoxes) {
                    box.setFocused(false);
                }
                this.focusedField = null;
                return true;
            }
            if (focusedField.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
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

        Component title = Component.translatable(defaultsMode
                ? "entitysnapper.snapper.config.container_defaults.title"
                : "entitysnapper.bio_container.config.title");
        graphics.drawString(this.font, title, 14, 12, TITLE_COLOR, false);
        if (!defaultsMode) {
            graphics.drawString(this.font, entityName + "   " + entityId, 14, 25, SUBTITLE_COLOR, false);
        }

        for (HitBox box : hitBoxes) {
            drawHitBox(graphics, box, lx, ly);
        }
        for (EditBox box : editBoxes) {
            drawFieldFrame(graphics, box);
        }
        for (EditBox box : editBoxes) {
            box.renderWidget(graphics, (int) lx, (int) ly, partialTick);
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

    private void drawFieldFrame(GuiGraphics graphics, EditBox box) {
        int bx = box.getX();
        int by = box.getY();
        int bw = box.getWidth();
        int bh = box.getHeight();
        graphics.fill(bx - 4, by - 3, bx + bw + 4, by + bh + 3, FIELD_BG);
        int border = box == focusedField ? FIELD_BORDER_ACTIVE : FIELD_BORDER;
        graphics.fill(bx - 4, by - 3, bx + bw + 4, by - 2, border);
        graphics.fill(bx - 4, by + bh + 2, bx + bw + 4, by + bh + 3, border);
        graphics.fill(bx - 4, by - 3, bx - 3, by + bh + 3, border);
        graphics.fill(bx + bw + 3, by - 3, bx + bw + 4, by + bh + 3, border);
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