package mccfk.entitysnapper.java.client;

public record DisplayStandLayout(
        float uiScale,
        int previewX, int previewY, int previewW, int previewH,
        int panelX, int panelY, int panelW, int panelH) {

    public static final int PREVIEW_W = 260;
    public static final int PREVIEW_H = 360;
    public static final int PANEL_W = 320;
    public static final int PANEL_H = 202;
    private static final int MARGIN = 16;
    private static final int GAP = 16;
    private static final int PANEL_SHIFT = 200;

    public static DisplayStandLayout compute(int screenW, int screenH) {
        float scaleW = Math.max(1, screenW - MARGIN * 2) / (float) (PREVIEW_W + GAP + PANEL_W);
        float scaleH = Math.max(1, screenH - MARGIN * 2) / (float) Math.max(PREVIEW_H, PANEL_H);
        float scale = Math.min(1.0f, Math.min(scaleW, scaleH));

        int pad = Math.max(4, (int) Math.round(MARGIN * scale));
        int gap = Math.max(4, (int) Math.round(GAP * scale));
        int pw = Math.max(1, (int) Math.round(PREVIEW_W * scale));
        int ph = Math.max(1, (int) Math.round(PREVIEW_H * scale));
        int gw = Math.max(1, (int) Math.round(PANEL_W * scale));
        int gh = Math.max(1, (int) Math.round(PANEL_H * scale));
        int px = pad;
        int py = (screenH - ph) / 2;
        int minPanelX = px + pw + gap;
        int idealPanelX = (int) Math.round((screenW - gw) / 2.0f + PANEL_SHIFT * scale);
        int maxPanelX = Math.max(minPanelX, screenW - gw - pad);
        int gx = Math.min(maxPanelX, Math.max(minPanelX, idealPanelX));
        int gy = (screenH - gh) / 2;
        return new DisplayStandLayout(scale, px, py, pw, ph, gx, gy, gw, gh);
    }
}
