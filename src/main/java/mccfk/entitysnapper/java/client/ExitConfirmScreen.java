package mccfk.entitysnapper.java.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ExitConfirmScreen extends Screen {

    private static final int DIALOG_W = 300;
    private static final int DIALOG_H = 130;

    private static final int PANEL_BG = 0xFF232323;
    private static final int HEADER_BG = 0xFF2E2E2E;
    private static final int PANEL_BORDER = 0xFF101010;
    private static final int TITLE_COLOR = 0xFFE8E8E8;
    private static final int VALUE_COLOR = 0xFFE8E8E8;
    private static final int BTN_BG = 0xFF3A3A3A;
    private static final int BTN_BG_HOVER = 0xFF4A4A4A;
    private static final int BTN_BORDER = 0xFF606060;
    private static final int DONE_BG = 0xFF2E4A36;
    private static final int DONE_BORDER = 0xFF6FAF88;
    private static final int CANCEL_BG = 0xFF4A2E2E;
    private static final int CANCEL_BORDER = 0xFFAF7A7A;

    private final Screen parent;
    private final Runnable onSave;
    private final Runnable onDiscard;

    private int panelLeft;
    private int panelTop;

    public ExitConfirmScreen(Screen parent, Runnable onSave, Runnable onDiscard) {
        super(Component.translatable("entitysnapper.exit_confirm.title"));
        this.parent = parent;
        this.onSave = onSave;
        this.onDiscard = onDiscard;
    }

    @Override
    protected void init() {
        this.panelLeft = (this.width - DIALOG_W) / 2;
        this.panelTop = (this.height - DIALOG_H) / 2;
    }

    private int buttonY() {
        return panelTop + DIALOG_H - 40;
    }

    private int buttonW() {
        return (DIALOG_W - 28 - 12) / 3;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int by = buttonY();
            int bw = buttonW();
            int saveX = panelLeft + 14;
            int discardX = saveX + bw + 6;
            int cancelX = discardX + bw + 6;
            if (mouseX >= saveX && mouseX < saveX + bw && mouseY >= by && mouseY < by + 20) {
                onSave.run();
                return true;
            }
            if (mouseX >= discardX && mouseX < discardX + bw && mouseY >= by && mouseY < by + 20) {
                onDiscard.run();
                return true;
            }
            if (mouseX >= cancelX && mouseX < cancelX + bw && mouseY >= by && mouseY < by + 20) {
                back();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            back();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        back();
    }

    private void back() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0x99000000);
        int w = DIALOG_W;
        int h = DIALOG_H;
        graphics.fill(panelLeft, panelTop, panelLeft + w, panelTop + h, PANEL_BG);
        graphics.fill(panelLeft, panelTop, panelLeft + w, panelTop + 28, HEADER_BG);
        graphics.fill(panelLeft, panelTop, panelLeft + w, panelTop + 1, PANEL_BORDER);
        graphics.fill(panelLeft, panelTop + h - 1, panelLeft + w, panelTop + h, PANEL_BORDER);
        graphics.fill(panelLeft, panelTop, panelLeft + 1, panelTop + h, PANEL_BORDER);
        graphics.fill(panelLeft + w - 1, panelTop, panelLeft + w, panelTop + h, PANEL_BORDER);

        Component title = Component.translatable("entitysnapper.exit_confirm.title");
        graphics.drawString(this.font, title, panelLeft + 14, panelTop + 10, TITLE_COLOR, false);
        Component message = Component.translatable("entitysnapper.exit_confirm.message");
        graphics.drawString(this.font, message, panelLeft + 14, panelTop + 44, VALUE_COLOR, false);

        int by = buttonY();
        int bw = buttonW();
        int saveX = panelLeft + 14;
        drawButton(graphics, saveX, by, bw, 20, Component.translatable("entitysnapper.exit_confirm.save"),
                DONE_BG, DONE_BORDER, mouseX, mouseY);
        drawButton(graphics, saveX + bw + 6, by, bw, 20,
                Component.translatable("entitysnapper.exit_confirm.discard"), BTN_BG, BTN_BORDER, mouseX, mouseY);
        drawButton(graphics, saveX + (bw + 6) * 2, by, bw, 20,
                Component.translatable("entitysnapper.exit_confirm.cancel"), CANCEL_BG, CANCEL_BORDER, mouseX, mouseY);
    }

    private void drawButton(GuiGraphics graphics, int x, int y, int w, int h, Component text, int bg, int border,
            double mx, double my) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, border);
        graphics.fill(x, y, x + w, y + h, hover ? BTN_BG_HOVER : bg);
        int tw = this.font.width(text);
        graphics.drawString(this.font, text, x + (w - tw) / 2, y + (h - 8) / 2 + 1,
                hover ? TITLE_COLOR : VALUE_COLOR, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}