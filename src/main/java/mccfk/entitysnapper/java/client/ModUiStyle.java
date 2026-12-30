package mccfk.entitysnapper.java.client;

public final class ModUiStyle {

    public static final int PANEL_BG = 0xFF232323;
    public static final int HEADER_BG = 0xFF2E2E2E;
    public static final int DIVIDER = 0xFF4A4A4A;
    public static final int PANEL_BORDER = 0xFF101010;
    public static final int TITLE_COLOR = 0xFFE8E8E8;
    public static final int SUBTITLE_COLOR = 0xFF9E9E9E;
    public static final int LABEL_COLOR = 0xFFD0D0D0;
    public static final int VALUE_COLOR = 0xFFE8E8E8;
    public static final int FIELD_BG = 0xFF1A1A1A;
    public static final int FIELD_BORDER = 0xFF3F3F3F;
    public static final int FIELD_BORDER_ACTIVE = 0xFF7FBF9A;
    public static final int SLOT_BORDER = 0xFF8A8A8A;
    public static final int BTN_BG = 0xFF3A3A3A;
    public static final int BTN_BG_SELECTED = 0xFF2E5A3E;
    public static final int BTN_BG_HOVER = 0xFF4A4A4A;
    public static final int BTN_BORDER = 0xFF606060;
    public static final int BTN_BORDER_SELECTED = 0xFF7FBF9A;
    public static final int ON_ACCENT = 0xFF9AD9B0;
    public static final int DONE_BG = 0xFF2E4A36;
    public static final int DONE_BORDER = 0xFF6FAF88;
    public static final int CANCEL_BG = 0xFF4A2E2E;
    public static final int CANCEL_BORDER = 0xFFAF7A7A;

    private ModUiStyle() {
    }

    public static void drawBorder(net.minecraft.client.gui.GuiGraphics graphics, int w, int h) {
        graphics.fill(0, 0, w, 1, PANEL_BORDER);
        graphics.fill(0, h - 1, w, h, PANEL_BORDER);
        graphics.fill(0, 0, 1, h, PANEL_BORDER);
        graphics.fill(w - 1, 0, w, h, PANEL_BORDER);
    }

    public static void drawButton(net.minecraft.client.gui.GuiGraphics graphics, int x, int y, int w, int h,
            int bg, int border, double mx, double my) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, border);
        graphics.fill(x, y, x + w, y + h, hover ? BTN_BG_HOVER : bg);
    }

    public static void drawGearIcon(net.minecraft.client.gui.GuiGraphics graphics, int cx, int cy) {
        graphics.fill(cx - 2, cy - 6, cx + 2, cy + 6, VALUE_COLOR);
        graphics.fill(cx - 6, cy - 2, cx + 6, cy + 2, VALUE_COLOR);
        graphics.fill(cx - 4, cy - 4, cx + 4, cy + 4, VALUE_COLOR);
        graphics.fill(cx - 1, cy - 1, cx + 1, cy + 1, HEADER_BG);
    }
}
