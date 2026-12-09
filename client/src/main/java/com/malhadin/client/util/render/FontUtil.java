package com.malhadin.client.util.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;

import java.util.List;

/**
 * Texto via {@code FontRenderer} da 1.8.9. Toda a UI passa por aqui, então trocar por uma
 * fonte própria (TTF em atlas) depois exige mexer só neste arquivo.
 */
public final class FontUtil {

    private FontUtil() {
    }

    private static FontRenderer fr() {
        return Minecraft.getMinecraft().fontRendererObj;
    }

    public static int height() {
        return fr().FONT_HEIGHT;
    }

    public static float width(String text) {
        return fr().getStringWidth(text);
    }

    public static float width(String text, float scale) {
        return fr().getStringWidth(text) * scale;
    }

    public static void draw(String text, float x, float y, int color) {
        drawScaled(text, x, y, 1.0f, color);
    }

    /** Desenha com escala; {@code x,y} são o canto superior esquerdo já em coordenadas da GUI. */
    public static void drawScaled(String text, float x, float y, float scale, int color) {
        if (text == null || text.isEmpty() || ((color >>> 24) & 0xFF) < 4) {
            return; // o FontRenderer da 1.8.9 trata alpha < 4 como opaco
        }
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        if (scale == 1.0f) {
            fr().drawString(text, x, y, color, false);
        } else {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, 0.0f);
            GlStateManager.scale(scale, scale, 1.0f);
            fr().drawString(text, 0.0f, 0.0f, color, false);
            GlStateManager.popMatrix();
        }
        GlStateManager.disableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    public static void drawCentered(String text, float cx, float y, float scale, int color) {
        drawScaled(text, cx - width(text, scale) / 2.0f, y, scale, color);
    }

    /** Altura de uma linha na escala dada. */
    public static float lineHeight(float scale) {
        return fr().FONT_HEIGHT * scale;
    }

    /** Quebra em linhas que cabem em {@code maxWidth} (já na escala usada para desenhar). */
    public static List<String> wrap(String text, float maxWidth, float scale) {
        return fr().listFormattedStringToWidth(text, Math.max(1, (int) (maxWidth / scale)));
    }

    /** Corta o texto para caber na largura (na escala usada). */
    public static String trim(String text, float maxWidth, float scale) {
        return fr().trimStringToWidth(text, Math.max(1, (int) (maxWidth / scale)));
    }
}
