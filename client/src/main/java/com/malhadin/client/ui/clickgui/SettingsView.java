package com.malhadin.client.ui.clickgui;

import com.malhadin.client.module.Module;
import com.malhadin.client.setting.BooleanSetting;
import com.malhadin.client.setting.ColorSetting;
import com.malhadin.client.setting.ModeSetting;
import com.malhadin.client.setting.Setting;
import com.malhadin.client.setting.SliderSetting;
import com.malhadin.client.ui.Theme;
import com.malhadin.client.ui.UiDraw;
import com.malhadin.client.util.SmoothValue;
import com.malhadin.client.util.render.FontUtil;
import com.malhadin.client.util.render.RenderUtil;

import java.util.ArrayList;
import java.util.List;

/** Página de configurações de um módulo (aberta ao clicar na parte grande do card). */
final class SettingsView {

    private static final float PAD = 12.0f;

    private final Module module;
    private final List<SettingWidget> widgets = new ArrayList<SettingWidget>();
    private final KeyBindWidget keyBind;
    private final SmoothValue scroll = new SmoothValue(0.0f, 16.0f);

    private float scrollTarget;
    private SettingWidget active;
    private float areaX;
    private float areaY;
    private float areaW;
    private float areaH;

    SettingsView(Module module) {
        this.module = module;
        this.keyBind = new KeyBindWidget(module);
        widgets.add(keyBind);
        for (Setting<?> setting : module.getSettings()) {
            SettingWidget widget = createWidget(setting);
            if (widget != null) {
                widgets.add(widget);
            }
        }
    }

    private static SettingWidget createWidget(Setting<?> setting) {
        if (setting instanceof BooleanSetting) {
            return new BooleanWidget((BooleanSetting) setting);
        }
        if (setting instanceof SliderSetting) {
            return new SliderWidget((SliderSetting) setting);
        }
        if (setting instanceof ModeSetting) {
            return new ModeWidget((ModeSetting) setting);
        }
        if (setting instanceof ColorSetting) {
            return new ColorWidget((ColorSetting) setting);
        }
        return null;
    }

    Module getModule() {
        return module;
    }

    boolean isListeningForKey() {
        return keyBind.isListening();
    }

    boolean keyTyped(int keyCode) {
        return keyBind.keyTyped(keyCode);
    }

    void scrollBy(float amount) {
        scrollTarget += amount;
    }

    void draw(float x, float y, float w, float h, float mx, float my, float dt) {
        areaX = x;
        areaY = y;
        areaW = w;
        areaH = h;

        float innerX = x + PAD;
        float innerW = w - PAD * 2 - 6;

        float descH = 0.0f;
        List<String> descLines = null;
        if (!module.getDescription().isEmpty()) {
            descLines = FontUtil.wrap(module.getDescription(), innerW, 0.8f);
            descH = descLines.size() * 9.0f + 8.0f;
        }

        float total = PAD + descH;
        for (SettingWidget widget : widgets) {
            if (widget.isVisible()) {
                total += widget.getHeight() + SettingWidget.ROW_GAP;
            }
        }
        total += PAD - SettingWidget.ROW_GAP;

        float maxScroll = Math.max(0.0f, total - h);
        scrollTarget = Math.max(0.0f, Math.min(maxScroll, scrollTarget));
        scroll.setTarget(scrollTarget);
        scroll.update(dt);

        boolean pointerInside = UiDraw.inside(mx, my, x, y, w, h);
        float cursor = y + PAD - scroll.get();

        RenderUtil.pushScissor(x, y, w, h);
        if (descLines != null) {
            for (int i = 0; i < descLines.size(); i++) {
                FontUtil.drawScaled(descLines.get(i), innerX, cursor + i * 9.0f, 0.8f, Theme.TEXT_MUTED);
            }
            cursor += descH;
        }
        for (SettingWidget widget : widgets) {
            if (!widget.isVisible()) {
                continue;
            }
            widget.draw(innerX, cursor, innerW, pointerInside ? mx : -9999, pointerInside ? my : -9999, dt);
            cursor += widget.getHeight() + SettingWidget.ROW_GAP;
        }

        if (maxScroll > 0.0f) {
            float trackH = h - 12;
            float thumbH = Math.max(18.0f, trackH * h / total);
            float thumbY = y + 6 + (trackH - thumbH) * (scroll.get() / maxScroll);
            RenderUtil.roundedRect(x + w - 7, thumbY, 3, thumbH, 1.5f, 0xFF27272A);
        }
        RenderUtil.popScissor();
    }

    boolean mouseClicked(float mx, float my, int button) {
        if (!UiDraw.inside(mx, my, areaX, areaY, areaW, areaH)) {
            return false;
        }
        for (SettingWidget widget : widgets) {
            if (widget.isVisible() && widget.contains(mx, my)) {
                if (keyBind.isListening() && widget != keyBind) {
                    keyBind.cancel();
                }
                if (widget.mouseClicked(mx, my, button)) {
                    active = widget;
                }
                return true;
            }
        }
        keyBind.cancel();
        return true;
    }

    void mouseDragged(float mx, float my) {
        if (active != null) {
            active.mouseDragged(mx, my);
        }
    }

    void mouseReleased() {
        if (active != null) {
            active.mouseReleased();
            active = null;
        }
    }
}
