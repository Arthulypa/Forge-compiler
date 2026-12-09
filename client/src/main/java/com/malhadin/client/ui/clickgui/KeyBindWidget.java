package com.malhadin.client.ui.clickgui;

import com.malhadin.client.module.Module;
import com.malhadin.client.ui.Theme;
import com.malhadin.client.ui.UiDraw;
import com.malhadin.client.util.SmoothValue;
import com.malhadin.client.util.render.FontUtil;
import org.lwjgl.input.Keyboard;

/**
 * Atalho do módulo. Clique para escutar; a próxima tecla vira o atalho.
 * Esc cancela, Delete/Backspace remove o atalho.
 */
final class KeyBindWidget extends SettingWidget {

    private final Module module;
    private final SmoothValue hover = new SmoothValue(0.0f, 14.0f);
    private boolean listening;

    KeyBindWidget(Module module) {
        super(module.isToggleable() ? "Atalho" : "Tecla para abrir",
                module.isToggleable() ? "Liga e desliga o módulo" : "Abre e fecha o ClickGUI", null);
        this.module = module;
    }

    boolean isListening() {
        return listening;
    }

    void cancel() {
        listening = false;
    }

    /** @return {@code true} se a tecla foi consumida */
    boolean keyTyped(int keyCode) {
        if (!listening) {
            return false;
        }
        listening = false;
        if (keyCode == Keyboard.KEY_ESCAPE) {
            return true;
        }
        if (keyCode == Keyboard.KEY_DELETE || keyCode == Keyboard.KEY_BACK) {
            module.setKeyCode(Module.KEY_NONE);
        } else {
            module.setKeyCode(keyCode);
        }
        return true;
    }

    @Override
    float getHeight() {
        return baseHeight();
    }

    @Override
    protected void render(float mx, float my, float dt) {
        float h = getHeight();
        hover.setTarget(listening || UiDraw.inside(mx, my, x, y, w, h) ? 1.0f : 0.0f);
        hover.update(dt);

        drawRow(h, hover.get());
        drawLabel();

        String text;
        if (listening) {
            text = "Pressione uma tecla...";
        } else if (module.getKeyCode() == Module.KEY_NONE) {
            text = "Nenhuma";
        } else {
            String name = Keyboard.getKeyName(module.getKeyCode());
            text = name == null ? "?" : name;
        }
        float textW = FontUtil.width(text, 0.85f);
        float chipW = textW + 14;
        float chipX = x + w - chipW - 8;
        float chipY = y + (h - 14) / 2.0f;
        if (listening) {
            UiDraw.chip(chipX, chipY, chipW, 14, Theme.ACCENT_SOFT, Theme.ACCENT);
            FontUtil.drawScaled(text, chipX + 7, chipY + 3.5f, 0.85f, Theme.ACCENT_LIGHT);
        } else {
            UiDraw.chip(chipX, chipY, chipW, 14, Theme.CHIP_BG, Theme.CHIP_BORDER);
            FontUtil.drawScaled(text, chipX + 7, chipY + 3.5f, 0.85f, Theme.TEXT_MUTED);
        }
    }

    @Override
    boolean mouseClicked(float mx, float my, int button) {
        if (button != 0) {
            return false;
        }
        listening = !listening;
        return true;
    }
}
