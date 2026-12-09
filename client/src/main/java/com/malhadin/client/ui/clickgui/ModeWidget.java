package com.malhadin.client.ui.clickgui;

import com.malhadin.client.setting.ModeSetting;
import com.malhadin.client.ui.Theme;
import com.malhadin.client.ui.UiDraw;
import com.malhadin.client.util.SmoothValue;
import com.malhadin.client.util.render.FontUtil;

/** Clique esquerdo avança o modo, clique direito volta. */
final class ModeWidget extends SettingWidget {

    private final ModeSetting setting;
    private final SmoothValue hover = new SmoothValue(0.0f, 14.0f);

    ModeWidget(ModeSetting setting) {
        super(setting.getName(), setting.getDescription(), setting);
        this.setting = setting;
    }

    @Override
    float getHeight() {
        return baseHeight();
    }

    @Override
    protected void render(float mx, float my, float dt) {
        float h = getHeight();
        hover.setTarget(UiDraw.inside(mx, my, x, y, w, h) ? 1.0f : 0.0f);
        hover.update(dt);

        drawRow(h, hover.get());
        drawLabel();

        String mode = setting.get();
        float textW = FontUtil.width(mode, 0.85f);
        float chipW = textW + 14;
        float chipX = x + w - chipW - 8;
        float chipY = y + (h - 14) / 2.0f;
        UiDraw.chip(chipX, chipY, chipW, 14, Theme.ACCENT_SOFT, Theme.ACCENT_SOFT_BORDER);
        FontUtil.drawScaled(mode, chipX + 7, chipY + 3.5f, 0.85f, Theme.ACCENT_LIGHT);
    }

    @Override
    boolean mouseClicked(float mx, float my, int button) {
        if (button == 0) {
            setting.next();
            return true;
        }
        if (button == 1) {
            setting.previous();
            return true;
        }
        return false;
    }
}
