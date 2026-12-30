package mccfk.entitysnapper.java.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import mccfk.entitysnapper.java.display.DisplayConfig;
import mccfk.entitysnapper.java.displaystand.DisplayStandManager;
import mccfk.entitysnapper.java.menu.DisplayStandMenu;
import mccfk.entitysnapper.java.network.SnapperNetwork;

public class DisplayStandSettingsOverlay {

    public enum GizmoMode {
        NONE, TRANSLATE, SCALE, ROTATE
    }

    private enum InputMode {
        SLIDER, INPUT
    }

    private static final int PANEL_W = 540;
    private static final int PANEL_H = 410;
    private static final int HEADER_H = 40;
    private static final int PANEL_SHIFT = 200;
    private static final int CONTENT_X = 14;
    private static final int GROUP_START_Y = 48;
    private static final int GROUP_STEP = 92;
    private static final int TITLE_H = 16;
    private static final int ROW_STEP = 22;
    private static final int ROW_OFFSET = 20;
    private static final int AXIS_LABEL_X = 26;
    private static final int SLIDER_X = 46;
    private static final int SLIDER_W = 300;
    private static final int SLIDER_H = 14;
    private static final int VALUE_X = 354;
    private static final int VALUE_W = 54;
    private static final int FIELD_H = 16;
    private static final int TOGGLE_X = 414;
    private static final int TOGGLE_W = 28;
    private static final int TOGGLE_H = 16;
    private static final int LIGHT_Y = 324;
    private static final int LIGHT_SLIDER_X = 116;
    private static final int LIGHT_SLIDER_W = 230;
    private static final int RESET_Y = 352;
    private static final int BTN_Y = 380;

    private static final double OFFSET_MIN = -1.0;
    private static final double OFFSET_MAX = 1.0;
    private static final double SCALE_UI_MIN = 0.0;
    private static final double SCALE_UI_MAX = 2.0;
    private static final double ROTATION_MIN = -360.0;
    private static final double ROTATION_MAX = 360.0;
    private static final double STEP_DECIMAL = 0.01;
    private static final double STEP_DEGREE = 1.0;
    private static final double LIGHT_MIN = -1.0;
    private static final double LIGHT_MAX = 15.0;
    private static final double INPUT_LIMIT = 512.0;

    private final DisplayStandScreen screen;
    private final DisplayStandMenu menu;

    private boolean active;
    private float uiScale = 1.0f;
    private int panelLeft;
    private int panelTop;

    private DisplayConfig original = DisplayConfig.DEFAULT;
    private DisplayConfig draft = DisplayConfig.DEFAULT;
    private GizmoMode gizmoMode = GizmoMode.NONE;
    private boolean suppressSync;

    private final InputMode[][] inputModes = new InputMode[3][3];
    private final EditBox[][] editBoxes = new EditBox[3][3];
    private final SliderControl[][] sliders = new SliderControl[3][3];
    private SliderControl lightSlider;
    private final List<LabelRow> labels = new ArrayList<>();
    private final List<HitBox> hitBoxes = new ArrayList<>();
    private EditBox focusedField;
    private SliderControl draggingSlider;

    private record HitBox(int x, int y, int w, int h, Runnable action) {
        boolean inside(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private record LabelRow(int x, int y, String text, int color) {
    }

    private final class SliderControl {
        final int x;
        final int y;
        final int w;
        final int h;
        final int valueX;
        final double min;
        final double max;
        final double step;
        final boolean integer;
        final DoubleSetter setter;
        double value;

        SliderControl(int x, int y, int w, int h, int valueX,
                double min, double max, double step, boolean integer, double value, DoubleSetter setter) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.valueX = valueX;
            this.min = min;
            this.max = max;
            this.step = step;
            this.integer = integer;
            this.setter = setter;
            this.value = clamp(value, min, max);
        }

        boolean inside(double mx, double my) {
            return mx >= x - 3 && mx < x + w + 3 && my >= y - 3 && my < y + h + 3;
        }

        void updateFromMouse(double mx) {
            double ratio = Math.max(0.0, Math.min(1.0, (mx - x) / (double) w));
            double raw = min + ratio * (max - min);
            double snapped = Math.round((raw - min) / step) * step + min;
            value = clamp(snapped, min, max);
            setter.accept(value);
        }

        void render(GuiGraphics graphics, Font font) {
            graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, ModUiStyle.FIELD_BORDER);
            graphics.fill(x, y, x + w, y + h, ModUiStyle.FIELD_BG);
            int fillW = (int) Math.round((value - min) / (max - min) * w);
            if (fillW > 0) {
                graphics.fill(x, y, x + fillW, y + h, ModUiStyle.BTN_BG_SELECTED);
            }
            int handleX = x + fillW;
            graphics.fill(handleX - 2, y + 1, handleX + 2, y + h - 1, ModUiStyle.VALUE_COLOR);
            graphics.drawString(font, formatNumber(value), valueX, y + 2, ModUiStyle.VALUE_COLOR, false);
        }
    }

    private interface DoubleSetter {
        void accept(double value);
    }

    public DisplayStandSettingsOverlay(DisplayStandScreen screen, DisplayStandMenu menu) {
        this.screen = screen;
        this.menu = menu;
        for (int group = 0; group < 3; group++) {
            for (int axis = 0; axis < 3; axis++) {
                inputModes[group][axis] = InputMode.SLIDER;
            }
        }
    }

    public boolean active() {
        return active;
    }

    public GizmoMode gizmoMode() {
        return gizmoMode;
    }

    public DisplayConfig getDraft() {
        return draft;
    }

    public void setDraft(DisplayConfig config) {
        this.draft = config;
        syncValues();
    }

    public void open() {
        this.original = readStoredConfig();
        this.draft = original;
        this.gizmoMode = GizmoMode.NONE;
        this.active = true;
        rebuild();
    }

    public void close() {
        this.active = false;
        this.gizmoMode = GizmoMode.NONE;
        this.draggingSlider = null;
        this.focusedField = null;
        this.labels.clear();
        this.hitBoxes.clear();
        for (int group = 0; group < 3; group++) {
            for (int axis = 0; axis < 3; axis++) {
                editBoxes[group][axis] = null;
                sliders[group][axis] = null;
            }
        }
        this.lightSlider = null;
    }

    public void refresh() {
        if (active) {
            rebuild();
        }
    }

    private DisplayConfig readStoredConfig() {
        return DisplayStandManager.readConfig(Minecraft.getInstance().level, menu.getBlockPos()).normalized();
    }

    private void rebuild() {
        int availW = screen.width - 24;
        int availH = screen.height - 24;
        this.uiScale = Math.min(1.0f, Math.min(availW / (float) PANEL_W, availH / (float) PANEL_H));
        int baseLeft = (int) Math.max(0, (screen.width - PANEL_W * uiScale) / 2);
        int maxLeft = Math.max(baseLeft, screen.width - (int) (PANEL_W * uiScale) - 8);
        this.panelLeft = baseLeft + Math.min(PANEL_SHIFT, Math.max(0, maxLeft - baseLeft));
        this.panelTop = (int) Math.max(0, (screen.height - PANEL_H * uiScale) / 2);
        this.labels.clear();
        this.hitBoxes.clear();
        this.focusedField = null;
        this.draggingSlider = null;
        buildLayout();
    }

    private void buildLayout() {
        Font font = screen.getUiFont();
        String[] titleKeys = {
                "entitysnapper.display_stand.config.offset",
                "entitysnapper.display_stand.config.scale",
                "entitysnapper.display_stand.config.rotation"
        };
        String[] ranges = { "-1 ~ 1", "0 ~ 2", "-360 ~ 360" };
        String[] axisKeys = {
                "entitysnapper.display_stand.config.x",
                "entitysnapper.display_stand.config.y",
                "entitysnapper.display_stand.config.z"
        };
        GizmoMode[] modes = { GizmoMode.TRANSLATE, GizmoMode.SCALE, GizmoMode.ROTATE };
        double[][] values = {
                { draft.offsetX(), draft.offsetY(), draft.offsetZ() },
                { draft.scaleX(), draft.scaleY(), draft.scaleZ() },
                { draft.rotX(), draft.rotY(), draft.rotZ() }
        };
        double[][] mins = {
                { OFFSET_MIN, OFFSET_MIN, OFFSET_MIN },
                { SCALE_UI_MIN, SCALE_UI_MIN, SCALE_UI_MIN },
                { ROTATION_MIN, ROTATION_MIN, ROTATION_MIN }
        };
        double[][] maxs = {
                { OFFSET_MAX, OFFSET_MAX, OFFSET_MAX },
                { SCALE_UI_MAX, SCALE_UI_MAX, SCALE_UI_MAX },
                { ROTATION_MAX, ROTATION_MAX, ROTATION_MAX }
        };
        double[][] fieldMins = {
                { -INPUT_LIMIT, -INPUT_LIMIT, -INPUT_LIMIT },
                { -INPUT_LIMIT, -INPUT_LIMIT, -INPUT_LIMIT },
                { ROTATION_MIN, ROTATION_MIN, ROTATION_MIN }
        };
        double[][] fieldMaxs = {
                { INPUT_LIMIT, INPUT_LIMIT, INPUT_LIMIT },
                { INPUT_LIMIT, INPUT_LIMIT, INPUT_LIMIT },
                { ROTATION_MAX, ROTATION_MAX, ROTATION_MAX }
        };
        double[][] steps = {
                { STEP_DECIMAL, STEP_DECIMAL, STEP_DECIMAL },
                { STEP_DECIMAL, STEP_DECIMAL, STEP_DECIMAL },
                { STEP_DEGREE, STEP_DEGREE, STEP_DEGREE }
        };
        boolean[] integers = { false, false, true };

        for (int group = 0; group < 3; group++) {
            int groupY = GROUP_START_Y + group * GROUP_STEP;
            GizmoMode mode = modes[group];
            int titleColor = gizmoMode == mode ? ModUiStyle.ON_ACCENT : ModUiStyle.LABEL_COLOR;
            labels.add(new LabelRow(CONTENT_X, groupY + 2, t(titleKeys[group]), titleColor));
            labels.add(new LabelRow(CONTENT_X + 70, groupY + 3, ranges[group], ModUiStyle.SUBTITLE_COLOR));
            hitBoxes.add(new HitBox(CONTENT_X, groupY, PANEL_W - CONTENT_X * 2, TITLE_H,
                    () -> activateGizmo(mode)));

            for (int axis = 0; axis < 3; axis++) {
                int rowY = groupY + ROW_OFFSET + axis * ROW_STEP;
                int g = group;
                int a = axis;
                DoubleSetter setter = value -> setAxisValue(g, a, value);
                labels.add(new LabelRow(AXIS_LABEL_X, rowY + 2, t(axisKeys[axis]), ModUiStyle.SUBTITLE_COLOR));
                sliders[group][axis] = new SliderControl(SLIDER_X, rowY, SLIDER_W, SLIDER_H, VALUE_X,
                        mins[group][axis], maxs[group][axis], steps[group][axis], integers[group],
                        values[group][axis], setter);
                editBoxes[group][axis] = createField(VALUE_X, rowY, VALUE_W, integers[group],
                        fieldMins[group][axis], fieldMaxs[group][axis], values[group][axis], setter);
                hitBoxes.add(new HitBox(TOGGLE_X, rowY, TOGGLE_W, TOGGLE_H, () -> {
                    inputModes[g][a] = inputModes[g][a] == InputMode.SLIDER ? InputMode.INPUT : InputMode.SLIDER;
                    activateGizmo(modes[g]);
                    syncValues();
                }));
            }
        }

        labels.add(new LabelRow(CONTENT_X, LIGHT_Y + 3,
                t("entitysnapper.display_stand.config.light"), ModUiStyle.LABEL_COLOR));
        lightSlider = new SliderControl(LIGHT_SLIDER_X, LIGHT_Y, LIGHT_SLIDER_W, SLIDER_H, VALUE_X,
                LIGHT_MIN, LIGHT_MAX, 1.0, true, draft.lightLevel(),
                value -> setAxisValue(3, 0, value));

        int contentW = PANEL_W - CONTENT_X * 2;
        int btnW = (contentW - 8) / 2;
        hitBoxes.add(new HitBox(CONTENT_X, BTN_Y, btnW, 20, this::saveAndClose));
        hitBoxes.add(new HitBox(CONTENT_X + btnW + 8, BTN_Y, btnW, 20, this::discardAndClose));
        hitBoxes.add(new HitBox(CONTENT_X, RESET_Y, 120, 20, this::resetDefaults));
    }

    private EditBox createField(int x, int y, int w, boolean integer, double min, double max,
            double value, DoubleSetter setter) {
        EditBox box = new EditBox(screen.getUiFont(), x, y, w, FIELD_H, Component.empty());
        box.setBordered(false);
        box.setTextColor(ModUiStyle.VALUE_COLOR);
        box.setValue(formatNumber(value));
        box.setMaxLength(10);
        box.setFilter(input -> input.isEmpty() || input.matches(integer ? "-?\\d*" : "-?\\d*\\.?\\d*"));
        box.setResponder(input -> {
            if (suppressSync) {
                return;
            }
            if (integer) {
                Integer parsed = parseInteger(input);
                if (parsed != null) {
                    double clamped = clamp(parsed, min, max);
                    if (clamped != parsed.doubleValue()) {
                        setFieldText(box, formatNumber(clamped));
                    }
                    setter.accept(clamped);
                }
            } else {
                Double parsed = parseNumber(input);
                if (parsed != null) {
                    double clamped = clamp(parsed, min, max);
                    if (clamped != parsed) {
                        setFieldText(box, formatNumber(clamped));
                    }
                    setter.accept(clamped);
                }
            }
        });
        return box;
    }

    private void setFieldText(EditBox box, String text) {
        suppressSync = true;
        try {
            box.setValue(text);
        } finally {
            suppressSync = false;
        }
    }

    private static GizmoMode gizmoModeOf(int group) {
        return group == 0 ? GizmoMode.TRANSLATE : group == 1 ? GizmoMode.SCALE : GizmoMode.ROTATE;
    }

    private void activateGizmo(GizmoMode mode) {
        if (gizmoMode != mode) {
            gizmoMode = mode;
            rebuild();
        }
    }

    private void setAxisValue(int group, int axis, double value) {
        double ox = draft.offsetX();
        double oy = draft.offsetY();
        double oz = draft.offsetZ();
        double sx = draft.scaleX();
        double sy = draft.scaleY();
        double sz = draft.scaleZ();
        double rx = draft.rotX();
        double ry = draft.rotY();
        double rz = draft.rotZ();
        int light = draft.lightLevel();
        if (group == 0) {
            if (axis == 0) ox = clamp(value, -INPUT_LIMIT, INPUT_LIMIT);
            else if (axis == 1) oy = clamp(value, -INPUT_LIMIT, INPUT_LIMIT);
            else oz = clamp(value, -INPUT_LIMIT, INPUT_LIMIT);
        } else if (group == 1) {
            if (axis == 0) sx = clamp(value, -INPUT_LIMIT, INPUT_LIMIT);
            else if (axis == 1) sy = clamp(value, -INPUT_LIMIT, INPUT_LIMIT);
            else sz = clamp(value, -INPUT_LIMIT, INPUT_LIMIT);
        } else if (group == 2) {
            if (axis == 0) rx = clamp(value, ROTATION_MIN, ROTATION_MAX);
            else if (axis == 1) ry = clamp(value, ROTATION_MIN, ROTATION_MAX);
            else rz = clamp(value, ROTATION_MIN, ROTATION_MAX);
        } else {
            light = (int) Math.round(clamp(value, LIGHT_MIN, LIGHT_MAX));
        }
        this.draft = new DisplayConfig(ox, oy, oz, sx, sy, sz, rx, ry, rz, light);
        syncValues();
    }

    private void syncValues() {
        suppressSync = true;
        try {
            double[][] values = {
                    { draft.offsetX(), draft.offsetY(), draft.offsetZ() },
                    { draft.scaleX(), draft.scaleY(), draft.scaleZ() },
                    { draft.rotX(), draft.rotY(), draft.rotZ() }
            };
            for (int group = 0; group < 3; group++) {
                for (int axis = 0; axis < 3; axis++) {
                    sliders[group][axis].value = clamp(values[group][axis],
                            sliders[group][axis].min, sliders[group][axis].max);
                    EditBox box = editBoxes[group][axis];
                    if (box != null && box != focusedField) {
                        box.setValue(formatNumber(values[group][axis]));
                    }
                }
            }
            if (lightSlider != null) {
                lightSlider.value = clamp(draft.lightLevel(), LIGHT_MIN, LIGHT_MAX);
            }
        } finally {
            suppressSync = false;
        }
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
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

    private static Integer parseInteger(String input) {
        if (input == null || input.isEmpty() || input.equals("-")) {
            return null;
        }
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String formatNumber(Number value) {
        double d = value.doubleValue();
        if (d == Math.floor(d) && !Double.isInfinite(d)) {
            return Long.toString((long) d);
        }
        return String.format(Locale.ROOT, "%.2f", d);
    }

    private static String t(String key) {
        return Component.translatable(key).getString();
    }

    private void resetDefaults() {
        draft = DisplayConfig.DEFAULT;
        rebuild();
    }

    private boolean isDirty() {
        return !draft.normalized().equals(original.normalized());
    }

    private void saveSettings() {
        DisplayConfig normalized = draft.normalized();
        SnapperNetwork.sendDisplayStandSettings(menu.getBlockPos(), normalized);
        DisplayStandManager.setLocalConfig(Minecraft.getInstance().level, menu.getBlockPos(), normalized);
        original = normalized;
        draft = normalized;
        close();
    }

    private void saveAndClose() {
        saveSettings();
        Minecraft.getInstance().setScreen(screen);
    }

    public void attemptClose() {
        if (isDirty()) {
            Minecraft.getInstance().setScreen(new ExitConfirmScreen(screen, this::saveAndClose, this::discardAndClose));
            return;
        }
        discardAndClose();
    }

    private void discardAndClose() {
        close();
        Minecraft.getInstance().setScreen(screen);
    }

    private double toLocalX(double mouseX) {
        return (mouseX - panelLeft) / uiScale;
    }

    private double toLocalY(double mouseY) {
        return (mouseY - panelTop) / uiScale;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return false;
        }
        double lx = toLocalX(mouseX);
        double ly = toLocalY(mouseY);
        if (lx < 0 || ly < 0 || lx >= PANEL_W || ly >= PANEL_H) {
            attemptClose();
            return true;
        }
        for (int group = 0; group < 3; group++) {
            for (int axis = 0; axis < 3; axis++) {
                if (inputModes[group][axis] == InputMode.INPUT && fieldContains(editBoxes[group][axis], lx, ly)) {
                    activateGizmo(gizmoModeOf(group));
                    EditBox box = editBoxes[group][axis];
                    for (int g2 = 0; g2 < 3; g2++) {
                        for (int a2 = 0; a2 < 3; a2++) {
                            editBoxes[g2][a2].setFocused(editBoxes[g2][a2] == box);
                        }
                    }
                    focusedField = box;
                    box.mouseClicked(lx, ly, button);
                    return true;
                }
            }
        }
        for (int group = 0; group < 3; group++) {
            for (int axis = 0; axis < 3; axis++) {
                if (inputModes[group][axis] == InputMode.SLIDER && sliders[group][axis].inside(lx, ly)) {
                    activateGizmo(gizmoModeOf(group));
                    for (int g2 = 0; g2 < 3; g2++) {
                        for (int a2 = 0; a2 < 3; a2++) {
                            editBoxes[g2][a2].setFocused(false);
                        }
                    }
                    focusedField = null;
                    syncValues();
                    draggingSlider = sliders[group][axis];
                    draggingSlider.updateFromMouse(lx);
                    return true;
                }
            }
        }
        if (lightSlider.inside(lx, ly)) {
            draggingSlider = lightSlider;
            draggingSlider.updateFromMouse(lx);
            return true;
        }
        for (HitBox box : hitBoxes) {
            if (box.inside(lx, ly)) {
                box.action().run();
                return true;
            }
        }
        for (int group = 0; group < 3; group++) {
            for (int axis = 0; axis < 3; axis++) {
                editBoxes[group][axis].setFocused(false);
            }
        }
        focusedField = null;
        syncValues();
        return true;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingSlider != null) {
            draggingSlider.updateFromMouse(toLocalX(mouseX));
            return true;
        }
        if (focusedField != null) {
            focusedField.mouseDragged(toLocalX(mouseX), toLocalY(mouseY), button, dragX, dragY);
        }
        return true;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingSlider = null;
        if (focusedField != null) {
            focusedField.mouseReleased(toLocalX(mouseX), toLocalY(mouseY), button);
        }
        return true;
    }

    public boolean charTyped(char codePoint, int modifiers) {
        if (focusedField != null) {
            return focusedField.charTyped(codePoint, modifiers);
        }
        return false;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            attemptClose();
            return true;
        }
        if (focusedField != null) {
            if (keyCode == 257 || keyCode == 335) {
                focusedField.setFocused(false);
                focusedField = null;
                syncValues();
                return true;
            }
            if (focusedField.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
        }
        return true;
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (!active) {
            return;
        }
        Font font = screen.getUiFont();
        double lx = toLocalX(mouseX);
        double ly = toLocalY(mouseY);
        graphics.pose().pushPose();
        graphics.pose().translate(panelLeft, panelTop, 500);
        graphics.pose().scale(uiScale, uiScale, 1.0f);

        graphics.fill(0, 0, PANEL_W, PANEL_H, ModUiStyle.PANEL_BG);
        graphics.fill(0, 0, PANEL_W, HEADER_H, ModUiStyle.HEADER_BG);
        graphics.fill(0, HEADER_H, PANEL_W, HEADER_H + 1, ModUiStyle.DIVIDER);
        ModUiStyle.drawBorder(graphics, PANEL_W, PANEL_H);

        graphics.drawString(font, t("entitysnapper.display_stand.config.title"),
                CONTENT_X, 12, ModUiStyle.TITLE_COLOR, false);
        graphics.drawString(font, t("block.entitysnapper.physical_display_stand"),
                CONTENT_X, 25, ModUiStyle.SUBTITLE_COLOR, false);

        int contentW = PANEL_W - CONTENT_X * 2;
        int btnW = (contentW - 8) / 2;
        ModUiStyle.drawButton(graphics, CONTENT_X, BTN_Y, btnW, 20,
                ModUiStyle.DONE_BG, ModUiStyle.DONE_BORDER, lx, ly);
        ModUiStyle.drawButton(graphics, CONTENT_X + btnW + 8, BTN_Y, btnW, 20,
                ModUiStyle.CANCEL_BG, ModUiStyle.CANCEL_BORDER, lx, ly);
        ModUiStyle.drawButton(graphics, CONTENT_X, RESET_Y, 120, 20,
                ModUiStyle.BTN_BG, ModUiStyle.BTN_BORDER, lx, ly);

        for (int group = 0; group < 3; group++) {
            int groupY = GROUP_START_Y + group * GROUP_STEP;
            GizmoMode mode = group == 0 ? GizmoMode.TRANSLATE
                    : group == 1 ? GizmoMode.SCALE : GizmoMode.ROTATE;
            if (gizmoMode == mode) {
                graphics.fill(CONTENT_X - 3, groupY - 2, PANEL_W - CONTENT_X + 3, groupY + TITLE_H + 1,
                        ModUiStyle.BTN_BG_SELECTED);
            }
            for (int axis = 0; axis < 3; axis++) {
                int rowY = groupY + ROW_OFFSET + axis * ROW_STEP;
                if (inputModes[group][axis] == InputMode.SLIDER) {
                    sliders[group][axis].render(graphics, font);
                } else {
                    drawFieldFrame(graphics, editBoxes[group][axis]);
                    editBoxes[group][axis].renderWidget(graphics, (int) lx, (int) ly, partialTick);
                }
                drawToggleIcon(graphics, TOGGLE_X, rowY, inputModes[group][axis], lx, ly);
            }
        }
        lightSlider.render(graphics, font);

        for (LabelRow label : labels) {
            graphics.drawString(font, label.text(), label.x(), label.y(), label.color(), false);
        }

        String saveText = t("entitysnapper.display_stand.config.save");
        String cancelText = t("entitysnapper.display_stand.config.cancel");
        String resetText = t("entitysnapper.display_stand.config.reset");
        graphics.drawString(font, saveText,
                CONTENT_X + (btnW - font.width(saveText)) / 2, BTN_Y + 6, ModUiStyle.VALUE_COLOR, false);
        graphics.drawString(font, cancelText,
                CONTENT_X + btnW + 8 + (btnW - font.width(cancelText)) / 2, BTN_Y + 6,
                ModUiStyle.VALUE_COLOR, false);
        graphics.drawString(font, resetText,
                CONTENT_X + (120 - font.width(resetText)) / 2, RESET_Y + 6, ModUiStyle.VALUE_COLOR, false);

        graphics.pose().popPose();
    }

    private void drawToggleIcon(GuiGraphics graphics, int x, int y, InputMode mode, double mx, double my) {
        boolean hover = mx >= x && mx < x + TOGGLE_W && my >= y && my < y + TOGGLE_H;
        ModUiStyle.drawButton(graphics, x, y, TOGGLE_W, TOGGLE_H,
                hover ? ModUiStyle.BTN_BG_HOVER : ModUiStyle.BTN_BG,
                hover ? ModUiStyle.BTN_BORDER_SELECTED : ModUiStyle.BTN_BORDER, mx, my);
        int cx = x + TOGGLE_W / 2;
        int cy = y + TOGGLE_H / 2;
        if (mode == InputMode.SLIDER) {
            graphics.fill(cx - 6, cy - 4, cx + 6, cy - 3, ModUiStyle.VALUE_COLOR);
            graphics.fill(cx - 6, cy - 1, cx + 6, cy, ModUiStyle.VALUE_COLOR);
            graphics.fill(cx - 6, cy + 2, cx + 6, cy + 3, ModUiStyle.VALUE_COLOR);
            graphics.fill(cx + 2, cy - 5, cx + 4, cy + 5, ModUiStyle.ON_ACCENT);
        } else {
            graphics.fill(cx - 6, cy - 4, cx + 6, cy - 3, ModUiStyle.VALUE_COLOR);
            graphics.fill(cx - 6, cy + 3, cx + 6, cy + 4, ModUiStyle.VALUE_COLOR);
            graphics.fill(cx - 6, cy - 4, cx - 5, cy + 4, ModUiStyle.VALUE_COLOR);
            graphics.fill(cx + 5, cy - 4, cx + 6, cy + 4, ModUiStyle.VALUE_COLOR);
            graphics.fill(cx - 2, cy - 1, cx, cy + 1, ModUiStyle.ON_ACCENT);
        }
    }

    private static boolean fieldContains(EditBox box, double mx, double my) {
        return mx >= box.getX() - 2 && mx < box.getX() + box.getWidth() + 2
                && my >= box.getY() - 2 && my < box.getY() + box.getHeight() + 2;
    }

    private void drawFieldFrame(GuiGraphics graphics, EditBox box) {
        int bx = box.getX();
        int by = box.getY();
        int bw = box.getWidth();
        int bh = box.getHeight();
        graphics.fill(bx - 2, by - 2, bx + bw + 2, by + bh + 2, ModUiStyle.FIELD_BG);
        int border = box == focusedField ? ModUiStyle.FIELD_BORDER_ACTIVE : ModUiStyle.FIELD_BORDER;
        graphics.fill(bx - 2, by - 2, bx + bw + 2, by - 1, border);
        graphics.fill(bx - 2, by + bh + 1, bx + bw + 2, by + bh + 2, border);
        graphics.fill(bx - 2, by - 2, bx - 1, by + bh + 2, border);
        graphics.fill(bx + bw + 1, by - 2, bx + bw + 2, by + bh + 2, border);
    }
}
