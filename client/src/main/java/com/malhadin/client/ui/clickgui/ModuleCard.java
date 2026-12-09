package com.malhadin.client.ui.clickgui;

import com.malhadin.client.module.Module;
import com.malhadin.client.ui.Theme;
import com.malhadin.client.ui.UiDraw;
import com.malhadin.client.util.Animation;
import com.malhadin.client.util.ColorUtil;
import com.malhadin.client.util.Easing;
import com.malhadin.client.util.SmoothValue;
import com.malhadin.client.util.render.FontUtil;
import com.malhadin.client.util.render.RenderUtil;
import org.lwjgl.input.Keyboard;

import java.util.List;

/**
 * Card quadrado de um módulo. A parte grande (em cima) abre as configurações; o switch da
 * barra inferior liga e desliga. Guarda só animações; o estado real está no {@link Module}.
 */
final class ModuleCard {

    private static final float PAD = 9.0f;
    private static final float BAR = 26.0f;
    private static final float SWITCH_W = 24.0f;
    private static final float SWITCH_H = 14.0f;

    private final Module module;
    private final Animation active;
    private final SmoothValue hover = new SmoothValue(0.0f, 14.0f);

    private float x;
    private float y;
    private float size;

    ModuleCard(Module module) {
        this.module = module;
        this.active = new Animation(0.24f, module.isEnabled());
    }

    Module getModule() {
        return module;
    }

    boolean contains(float mx, float my) {
        return UiDraw.inside(mx, my, x, y, size, size);
    }

    /** Área do switch com uma folga de 4px para facilitar o clique. */
    boolean overSwitch(float mx, float my) {
        float sx = x + size - PAD - SWITCH_W;
        float sy = y + size - BAR + (BAR - SWITCH_H) / 2.0f;
        return UiDraw.inside(mx, my, sx - 4, sy - 4, SWITCH_W + 8, SWITCH_H + 8);
    }

    void draw(float x, float y, float size, float mx, float my, boolean pointerActive, float dt) {
        this.x = x;
        this.y = y;
        this.size = size;

        active.setForward(module.isEnabled());
        active.update(dt);
        hover.setTarget(pointerActive && contains(mx, my) ? 1.0f : 0.0f);
        hover.update(dt);

        float a = active.eased(Easing.OUT_CUBIC);
        float hv = hover.get();
        float radius = Math.max(6.0f, Math.min(12.0f, size * 0.09f));

        RenderUtil.shadow(x, y, size, size, radius, 8.0f, ColorUtil.multiplyAlpha(0xFF000000, 0.28f + 0.14f * a));
        int border = ColorUtil.lerp(ColorUtil.lerp(Theme.BORDER_CARD, Theme.BORDER_CARD_HOVER, hv), Theme.BORDER_CARD_ACTIVE, a);
        int fill = ColorUtil.lerp(ColorUtil.lerp(Theme.BG_CARD, Theme.BG_CARD_HOVER, hv), Theme.BG_CARD_ACTIVE, a);
        RenderUtil.roundedRect(x, y, size, size, radius, fill);
        RenderUtil.roundedRectOutline(x, y, size, size, radius, 1.0f, border);

        drawTop(a);
        drawBottom(a);
    }

    private void drawTop(float a) {
        float innerW = size - PAD * 2;

        String category = module.getCategory().getDisplayName();
        float chipW = FontUtil.width(category, 0.75f) + 10;
        UiDraw.chip(x + PAD, y + PAD, chipW, 11, Theme.CHIP_BG, Theme.CHIP_BORDER);
        FontUtil.drawScaled(category, x + PAD + 5, y + PAD + 2.6f, 0.75f, Theme.TEXT_MUTED);

        if (module.getKeyCode() != Module.KEY_NONE) {
            String key = Keyboard.getKeyName(module.getKeyCode());
            if (key != null) {
                float kw = FontUtil.width(key, 0.7f);
                FontUtil.drawScaled(key, x + size - PAD - kw, y + PAD + 2.8f, 0.7f, Theme.TEXT_DIM);
            }
        }

        float nameY = y + PAD + 11 + 8;
        FontUtil.draw(FontUtil.trim(module.getName(), innerW, 1.0f), x + PAD, nameY, Theme.TEXT);

        float descY = nameY + 13;
        float lineH = 8.0f;
        int maxLines = (int) Math.floor((y + size - BAR - 4 - descY) / lineH);
        if (maxLines > 0 && !module.getDescription().isEmpty()) {
            List<String> lines = FontUtil.wrap(module.getDescription(), innerW, 0.75f);
            for (int i = 0; i < lines.size() && i < maxLines; i++) {
                String line = lines.get(i);
                if (i == maxLines - 1 && lines.size() > maxLines) {
                    line = FontUtil.trim(line, innerW - 8, 0.75f) + "...";
                }
                FontUtil.drawScaled(line, x + PAD, descY + i * lineH, 0.75f, Theme.TEXT_MUTED);
            }
        }
    }

    private void drawBottom(float a) {
        float barY = y + size - BAR;
        RenderUtil.rect(x + PAD, barY, size - PAD * 2, 1.0f, ColorUtil.lerp(Theme.DIVIDER, 0xFF23264A, a));

        float midY = barY + BAR / 2.0f + 0.5f;
        RenderUtil.circle(x + PAD + 2.5f, midY, 2.5f, ColorUtil.lerp(0xFF52525B, Theme.ACCENT_HOVER, a));
        String status = module.isEnabled() ? "Ativado" : "Desativado";
        FontUtil.drawScaled(status, x + PAD + 9, midY - 3.4f, 0.8f, ColorUtil.lerp(Theme.TEXT_DIM, Theme.ACCENT_LIGHT, a));

        UiDraw.switchControl(x + size - PAD - SWITCH_W, barY + (BAR - SWITCH_H) / 2.0f + 0.5f, SWITCH_W, SWITCH_H, active.progress());
    }
}
