package com.malhadin.client.ui.clickgui;

import com.malhadin.client.setting.Setting;
import com.malhadin.client.ui.Theme;
import com.malhadin.client.ui.UiDraw;
import com.malhadin.client.util.render.FontUtil;
import com.malhadin.client.util.render.RenderUtil;

/**
 * Linha de configuração na tela do módulo. Guarda só estado visual (animações); o valor
 * vive sempre na {@link Setting}. Posição e largura da última renderização ficam guardadas
 * para tratar clique e arraste.
 */
abstract class SettingWidget {

    static final float ROW_GAP = 5.0f;

    private final String label;
    private final String description;
    private final Setting<?> setting;

    protected float x;
    protected float y;
    protected float w;

    protected SettingWidget(String label, String description, Setting<?> setting) {
        this.label = label;
        this.description = description == null ? "" : description;
        this.setting = setting;
    }

    final boolean isVisible() {
        return setting == null || setting.isVisible();
    }

    final void draw(float x, float y, float w, float mx, float my, float dt) {
        this.x = x;
        this.y = y;
        this.w = w;
        render(mx, my, dt);
    }

    final boolean contains(float mx, float my) {
        return UiDraw.inside(mx, my, x, y, w, getHeight());
    }

    abstract float getHeight();

    protected abstract void render(float mx, float my, float dt);

    boolean mouseClicked(float mx, float my, int button) {
        return false;
    }

    void mouseDragged(float mx, float my) {
    }

    void mouseReleased() {
    }

    // ------------------------------------------------------------------ helpers

    protected final boolean hasDescription() {
        return !description.isEmpty();
    }

    /** Altura de uma linha simples (título e, se houver, descrição). */
    protected final float baseHeight() {
        return hasDescription() ? 28.0f : 22.0f;
    }

    protected final void drawRow(float height, float hover) {
        int border = com.malhadin.client.util.ColorUtil.lerp(Theme.ROW_BORDER, Theme.BORDER_CARD_HOVER, hover);
        RenderUtil.roundedRect(x, y, w, height, 6.0f, border);
        RenderUtil.roundedRect(x + 1, y + 1, w - 2, height - 2, 5.5f, Theme.ROW_BG);
    }

    protected final void drawLabel() {
        if (hasDescription()) {
            FontUtil.draw(label, x + 8, y + 5, Theme.TEXT);
            FontUtil.drawScaled(trimTo(description, w - 90, 0.7f), x + 8, y + 16.5f, 0.7f, Theme.TEXT_DIM);
        } else {
            FontUtil.draw(label, x + 8, y + 6.5f, Theme.TEXT);
        }
    }

    protected static String trimTo(String text, float maxWidth, float scale) {
        return FontUtil.trim(text, maxWidth, scale);
    }
}
