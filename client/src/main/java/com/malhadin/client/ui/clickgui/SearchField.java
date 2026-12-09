package com.malhadin.client.ui.clickgui;

import com.malhadin.client.ui.Theme;
import com.malhadin.client.util.ColorUtil;
import com.malhadin.client.util.SmoothValue;
import com.malhadin.client.util.render.FontUtil;
import com.malhadin.client.util.render.RenderUtil;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ChatAllowedCharacters;
import org.lwjgl.input.Keyboard;

/** Campo de busca do cabeçalho. */
final class SearchField {

    private static final int MAX_LENGTH = 40;

    private final SmoothValue focus = new SmoothValue(0.0f, 14.0f);
    private String text = "";
    private boolean focused;

    String getText() {
        return text;
    }

    boolean isFocused() {
        return focused;
    }

    void setFocused(boolean focused) {
        this.focused = focused;
    }

    void draw(float x, float y, float w, float h, float dt) {
        focus.setTarget(focused ? 1.0f : 0.0f);
        focus.update(dt);

        RenderUtil.roundedRect(x, y, w, h, 6.0f, ColorUtil.lerp(Theme.FIELD_BORDER, 0xFF3B3D82, focus.get()));
        RenderUtil.roundedRect(x + 1, y + 1, w - 2, h - 2, 5.5f, Theme.FIELD_BG);

        float cy = y + h / 2.0f;
        RenderUtil.roundedRectOutline(x + 6, cy - 4.5f, 7, 7, 3.5f, 1.0f, Theme.TEXT_DIM);
        RenderUtil.line(x + 11.5f, cy + 1.8f, x + 14.5f, cy + 4.8f, 1.0f, Theme.TEXT_DIM);

        float textX = x + 19;
        float avail = w - 19 - 6;
        RenderUtil.pushScissor(textX, y, avail, h);
        if (text.isEmpty()) {
            FontUtil.drawScaled("Buscar módulo...", textX, cy - 3.6f, 0.85f, Theme.TEXT_DIM);
        } else {
            float tw = FontUtil.width(text, 0.85f);
            float offset = Math.min(0.0f, avail - tw - 2.0f);
            FontUtil.drawScaled(text, textX + offset, cy - 3.6f, 0.85f, Theme.TEXT);
            if (focused && (System.currentTimeMillis() / 500L) % 2L == 0L) {
                RenderUtil.rect(textX + offset + tw + 1, cy - 4, 1, 8, Theme.ACCENT_LIGHT);
            }
        }
        if (text.isEmpty() && focused && (System.currentTimeMillis() / 500L) % 2L == 0L) {
            RenderUtil.rect(textX, cy - 4, 1, 8, Theme.ACCENT_LIGHT);
        }
        RenderUtil.popScissor();
    }

    /** @return {@code true} se a tecla foi consumida pelo campo */
    boolean keyTyped(char typed, int keyCode) {
        if (!focused) {
            return false;
        }
        if (keyCode == Keyboard.KEY_BACK) {
            if (!text.isEmpty()) {
                text = text.substring(0, text.length() - 1);
            }
            return true;
        }
        if (GuiScreen.isKeyComboCtrlV(keyCode)) {
            append(GuiScreen.getClipboardString());
            return true;
        }
        if (ChatAllowedCharacters.isAllowedCharacter(typed)) {
            append(String.valueOf(typed));
        }
        return true;
    }

    private void append(String more) {
        if (more == null) {
            return;
        }
        StringBuilder sb = new StringBuilder(text);
        for (int i = 0; i < more.length() && sb.length() < MAX_LENGTH; i++) {
            char c = more.charAt(i);
            if (ChatAllowedCharacters.isAllowedCharacter(c)) {
                sb.append(c);
            }
        }
        text = sb.toString();
    }
}
