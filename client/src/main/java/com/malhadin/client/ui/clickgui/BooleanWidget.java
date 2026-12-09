package com.malhadin.client.ui.clickgui;

import com.malhadin.client.setting.BooleanSetting;
import com.malhadin.client.ui.UiDraw;
import com.malhadin.client.util.Animation;
import com.malhadin.client.util.SmoothValue;

final class BooleanWidget extends SettingWidget {

    private final BooleanSetting setting;
    private final Animation anim;
    private final SmoothValue hover = new SmoothValue(0.0f, 14.0f);

    BooleanWidget(BooleanSetting setting) {
        super(setting.getName(), setting.getDescription(), setting);
        this.setting = setting;
        this.anim = new Animation(0.22f, setting.get());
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
        anim.setForward(setting.get());
        anim.update(dt);

        drawRow(h, hover.get());
        drawLabel();
        UiDraw.switchControl(x + w - 32, y + (h - 14) / 2.0f, 24, 14, anim.progress());
    }

    @Override
    boolean mouseClicked(float mx, float my, int button) {
        if (button != 0) {
            return false;
        }
        setting.toggle();
        return true;
    }
}
