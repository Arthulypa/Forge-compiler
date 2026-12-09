package com.malhadin.client.ui;

import com.malhadin.client.util.ColorUtil;
import com.malhadin.client.util.Easing;
import com.malhadin.client.util.render.RenderUtil;

/** Componentes visuais reutilizados pelos cards e pelas configurações. */
public final class UiDraw {

    private UiDraw() {
    }

    public static boolean inside(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /**
     * Switch quadrado arredondado com polegar deslizante e linha interna (como no protótipo).
     *
     * @param progress 0.0 (desligado) a 1.0 (ligado); o polegar usa uma curva elástica
     */
    public static void switchControl(float x, float y, float w, float h, float progress) {
        float p = Math.max(0.0f, Math.min(1.0f, progress));
        float radius = Math.min(5.0f, h / 2.5f);
        RenderUtil.roundedRect(x, y, w, h, radius, ColorUtil.lerp(Theme.SWITCH_BORDER_OFF, Theme.SWITCH_BORDER_ON, p));
        RenderUtil.roundedRect(x + 1, y + 1, w - 2, h - 2, radius - 0.5f, ColorUtil.lerp(Theme.SWITCH_TRACK_OFF, Theme.SWITCH_TRACK_ON, p));

        float thumb = h - 6.0f;
        float travel = w - 6.0f - thumb;
        float tx = x + 3.0f + travel * Easing.OUT_BACK.apply(p);
        float ty = y + 3.0f;
        int thumbColor = ColorUtil.lerp(Theme.SWITCH_THUMB_OFF, Theme.ACCENT, p);
        if (p > 0.01f) {
            RenderUtil.roundedRect(tx - 0.5f, ty - 0.5f, thumb + 1.0f, thumb + 1.0f, thumb / 3.0f + 0.5f,
                    ColorUtil.multiplyAlpha(Theme.SWITCH_THUMB_BORDER_ON, 0.85f * p));
        }
        RenderUtil.roundedRect(tx, ty, thumb, thumb, thumb / 3.0f, thumbColor);

        float lineH = (thumb * 0.5f) * (0.4f + 0.6f * p);
        RenderUtil.roundedRect(tx + thumb / 2.0f - 0.5f, ty + (thumb - lineH) / 2.0f, 1.0f, lineH, 0.5f,
                ColorUtil.multiplyAlpha(Theme.SWITCH_LINE, p));
    }

    /** Trilho de slider com preenchimento; {@code value} de 0.0 a 1.0. */
    public static void sliderTrack(float x, float y, float w, float value, int fillColor) {
        float v = Math.max(0.0f, Math.min(1.0f, value));
        RenderUtil.roundedRect(x, y, w, 4.0f, 2.0f, Theme.CHIP_BORDER);
        if (v > 0.0f) {
            RenderUtil.roundedRect(x, y, Math.max(4.0f, w * v), 4.0f, 2.0f, fillColor);
        }
        float kx = x + w * v;
        RenderUtil.circle(kx, y + 2.0f, 4.5f, ColorUtil.multiplyAlpha(0xFF000000, 0.35f));
        RenderUtil.circle(kx, y + 2.0f, 3.5f, Theme.TEXT);
    }

    public static void chip(float x, float y, float w, float h, int fill, int border) {
        RenderUtil.roundedRect(x, y, w, h, Math.min(4.0f, h / 2.0f), border);
        RenderUtil.roundedRect(x + 1, y + 1, w - 2, h - 2, Math.min(4.0f, h / 2.0f) - 0.5f, fill);
    }
}
