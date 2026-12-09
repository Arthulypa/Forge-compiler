package com.malhadin.client.ui.clickgui;

import com.malhadin.client.setting.SliderSetting;
import com.malhadin.client.ui.Theme;
import com.malhadin.client.ui.UiDraw;
import com.malhadin.client.util.SmoothValue;
import com.malhadin.client.util.render.FontUtil;

final class SliderWidget extends SettingWidget {

    private static final float PAD = 10.0f;

    private final SliderSetting setting;
    private final SmoothValue shown;
    private final SmoothValue hover = new SmoothValue(0.0f, 14.0f);
    private boolean dragging;

    SliderWidget(SliderSetting setting) {
        super(setting.getName(), setting.getDescription(), setting);
        this.setting = setting;
        this.shown = new SmoothValue((float) setting.getNormalized(), 22.0f);
    }

    @Override
    float getHeight() {
        return hasDescription() ? 42.0f : 34.0f;
    }

    @Override
    protected void render(float mx, float my, float dt) {
        float h = getHeight();
        hover.setTarget(dragging || UiDraw.inside(mx, my, x, y, w, h) ? 1.0f : 0.0f);
        hover.update(dt);
        shown.setTarget((float) setting.getNormalized());
        shown.update(dt);

        drawRow(h, hover.get());
        FontUtil.draw(setting.getName(), x + 8, y + 5, Theme.TEXT);
        String value = setting.getDisplayValue();
        FontUtil.drawScaled(value, x + w - 8 - FontUtil.width(value, 0.85f), y + 6, 0.85f, Theme.ACCENT_LIGHT);
        if (hasDescription()) {
            FontUtil.drawScaled(trimTo(setting.getDescription(), w - 16, 0.7f), x + 8, y + 16, 0.7f, Theme.TEXT_DIM);
        }
        UiDraw.sliderTrack(x + PAD, y + h - 11, w - PAD * 2, shown.get(), Theme.ACCENT);
    }

    private void applyMouse(float mx) {
        float trackX = x + PAD;
        float trackW = w - PAD * 2;
        setting.setNormalized((mx - trackX) / trackW);
    }

    @Override
    boolean mouseClicked(float mx, float my, int button) {
        if (button != 0) {
            return false;
        }
        dragging = true;
        applyMouse(mx);
        return true;
    }

    @Override
    void mouseDragged(float mx, float my) {
        if (dragging) {
            applyMouse(mx);
        }
    }

    @Override
    void mouseReleased() {
        dragging = false;
    }
}
