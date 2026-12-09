package com.malhadin.client.ui.clickgui;

import com.malhadin.client.setting.ColorSetting;
import com.malhadin.client.ui.Theme;
import com.malhadin.client.ui.UiDraw;
import com.malhadin.client.util.Animation;
import com.malhadin.client.util.ColorUtil;
import com.malhadin.client.util.Easing;
import com.malhadin.client.util.SmoothValue;
import com.malhadin.client.util.render.FontUtil;
import com.malhadin.client.util.render.RenderUtil;

/**
 * Cor com editor expansível (matiz, saturação, brilho e, se permitido, alpha).
 * Guarda H/S/B localmente: no int ARGB o matiz se perde quando saturação ou brilho chegam a zero.
 */
final class ColorWidget extends SettingWidget {

    private static final float TRACK_X = 24.0f;
    private static final float ROW = 15.0f;
    private static final String[] LABELS = {"H", "S", "B", "A"};

    private final ColorSetting setting;
    private final Animation expand = new Animation(0.22f, false);
    private final SmoothValue hover = new SmoothValue(0.0f, 14.0f);
    private final int sliders;

    private float hue;
    private float sat;
    private float bri;
    private int lastArgb;
    private int dragging = -1;

    ColorWidget(ColorSetting setting) {
        super(setting.getName(), setting.getDescription(), setting);
        this.setting = setting;
        this.sliders = setting.isAlphaAllowed() ? 4 : 3;
        syncFromSetting();
    }

    private void syncFromSetting() {
        lastArgb = setting.get();
        float[] hsb = setting.getHsb(new float[3]);
        if (hsb[1] > 0.0f && hsb[2] > 0.0f) {
            hue = hsb[0];
        }
        sat = hsb[1];
        bri = hsb[2];
    }

    private float expandedExtra() {
        return sliders * ROW + 8.0f;
    }

    @Override
    float getHeight() {
        return baseHeight() + expandedExtra() * expand.eased(Easing.IN_OUT_CUBIC);
    }

    @Override
    protected void render(float mx, float my, float dt) {
        if (setting.get() != lastArgb) {
            syncFromSetting();
        }
        expand.update(dt);
        float h = getHeight();
        float head = baseHeight();
        hover.setTarget(UiDraw.inside(mx, my, x, y, w, head) ? 1.0f : 0.0f);
        hover.update(dt);

        drawRow(h, hover.get());
        drawLabel();

        float chipW = 40.0f;
        float chipX = x + w - chipW - 8;
        float chipY = y + (head - 14) / 2.0f;
        int solid = setting.get() | 0xFF000000;
        UiDraw.chip(chipX, chipY, chipW, 14, solid, Theme.CHIP_BORDER);
        if (setting.isAlphaAllowed() && setting.getAlpha() < 255) {
            RenderUtil.rect(chipX + chipW / 2.0f, chipY + 1, chipW / 2.0f - 1, 12, 0xFF1B1F27);
            RenderUtil.rect(chipX + chipW / 2.0f, chipY + 1, chipW / 2.0f - 1, 12, setting.get());
        }

        if (expand.progress() > 0.02f) {
            RenderUtil.pushScissor(x, y, w, h);
            drawEditor(y + head, mx, my);
            RenderUtil.popScissor();
        }
    }

    private void drawEditor(float top, float mx, float my) {
        float trackX = x + TRACK_X;
        float trackW = w - TRACK_X - 12.0f;
        int pureHue = ColorUtil.hsbToRgb(hue, 1.0f, 1.0f);
        int satEnd = ColorUtil.hsbToRgb(hue, 1.0f, bri);
        int satStart = ColorUtil.hsbToRgb(hue, 0.0f, bri);
        int briEnd = ColorUtil.hsbToRgb(hue, sat, 1.0f);
        float[] values = {hue, sat, bri, ColorUtil.alpha(setting.get()) / 255.0f};

        for (int i = 0; i < sliders; i++) {
            float ty = top + 5 + i * ROW;
            FontUtil.drawScaled(LABELS[i], x + 10, ty - 1.5f, 0.85f, Theme.TEXT_DIM);
            if (i == 0) {
                float seg = trackW / 6.0f;
                for (int k = 0; k < 6; k++) {
                    RenderUtil.gradientRect(trackX + seg * k, ty, seg + 0.5f, 5,
                            ColorUtil.hsbToRgb(k / 6.0f, 1, 1), ColorUtil.hsbToRgb((k + 1) / 6.0f, 1, 1),
                            ColorUtil.hsbToRgb((k + 1) / 6.0f, 1, 1), ColorUtil.hsbToRgb(k / 6.0f, 1, 1));
                }
            } else if (i == 1) {
                RenderUtil.gradientRect(trackX, ty, trackW, 5, satStart, satEnd, satEnd, satStart);
            } else if (i == 2) {
                RenderUtil.gradientRect(trackX, ty, trackW, 5, 0xFF000000, briEnd, briEnd, 0xFF000000);
            } else {
                int base = pureHue;
                RenderUtil.rect(trackX, ty, trackW, 5, 0xFF1B1F27);
                RenderUtil.gradientRect(trackX, ty, trackW, 5, base & 0x00FFFFFF, base, base, base & 0x00FFFFFF);
            }
            float kx = trackX + trackW * Math.max(0.0f, Math.min(1.0f, values[i]));
            RenderUtil.circle(kx, ty + 2.5f, 4.5f, 0x59000000);
            RenderUtil.circle(kx, ty + 2.5f, 3.5f, Theme.TEXT);
        }
        String hex = setting.toHex();
        FontUtil.drawScaled(hex, x + w - 12 - FontUtil.width(hex, 0.8f), top + sliders * ROW + 0.5f, 0.8f, Theme.TEXT_DIM);
    }

    private void applyDrag(int index, float mx) {
        float trackX = x + TRACK_X;
        float trackW = w - TRACK_X - 12.0f;
        float v = Math.max(0.0f, Math.min(1.0f, (mx - trackX) / trackW));
        if (index == 0) {
            hue = v;
        } else if (index == 1) {
            sat = v;
        } else if (index == 2) {
            bri = v;
        } else {
            setting.setAlpha(Math.round(v * 255.0f));
            lastArgb = setting.get();
            return;
        }
        setting.setHsb(hue, sat, bri);
        lastArgb = setting.get();
    }

    @Override
    boolean mouseClicked(float mx, float my, int button) {
        if (button != 0) {
            return false;
        }
        float head = baseHeight();
        if (my < y + head) {
            expand.setForward(!expand.isForward());
            return true;
        }
        if (expand.progress() < 0.9f) {
            return true;
        }
        int index = (int) ((my - (y + head + 3.0f)) / ROW);
        if (index >= 0 && index < sliders) {
            dragging = index;
            applyDrag(index, mx);
        }
        return true;
    }

    @Override
    void mouseDragged(float mx, float my) {
        if (dragging >= 0) {
            applyDrag(dragging, mx);
        }
    }

    @Override
    void mouseReleased() {
        dragging = -1;
    }
}
