package com.malhadin.client.util;

/**
 * Utilidades de cor em inteiros ARGB ({@code 0xAARRGGBB}) e conversão HSB.
 * Implementação própria, sem {@code java.awt}, para o núcleo continuar portátil.
 */
public final class ColorUtil {

    private ColorUtil() {
    }

    public static int argb(int alpha, int red, int green, int blue) {
        return (clamp255(alpha) << 24) | (clamp255(red) << 16) | (clamp255(green) << 8) | clamp255(blue);
    }

    public static int alpha(int argb) {
        return (argb >>> 24) & 0xFF;
    }

    public static int red(int argb) {
        return (argb >>> 16) & 0xFF;
    }

    public static int green(int argb) {
        return (argb >>> 8) & 0xFF;
    }

    public static int blue(int argb) {
        return argb & 0xFF;
    }

    /** Interpola cada canal (incluindo alpha) entre duas cores ARGB; {@code t} de 0.0 a 1.0. */
    public static int lerp(int from, int to, float t) {
        float f = Math.max(0.0f, Math.min(1.0f, t));
        return argb(
                Math.round(alpha(from) + (alpha(to) - alpha(from)) * f),
                Math.round(red(from) + (red(to) - red(from)) * f),
                Math.round(green(from) + (green(to) - green(from)) * f),
                Math.round(blue(from) + (blue(to) - blue(from)) * f));
    }

    /** Multiplica o alpha da cor por {@code factor} (0.0 a 1.0), útil para animações de fade. */
    public static int multiplyAlpha(int argb, float factor) {
        float f = Math.max(0.0f, Math.min(1.0f, factor));
        int newAlpha = Math.round(alpha(argb) * f);
        return (newAlpha << 24) | (argb & 0x00FFFFFF);
    }

    /**
     * Converte a cor para matiz, saturação e brilho (cada um de 0.0 a 1.0).
     *
     * @param out vetor de pelo menos 3 posições para receber o resultado (reaproveite para evitar alocação)
     * @return o próprio {@code out}
     */
    public static float[] toHsb(int argb, float[] out) {
        int r = red(argb);
        int g = green(argb);
        int b = blue(argb);

        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));

        float brightness = max / 255.0f;
        float saturation = max != 0 ? (float) (max - min) / (float) max : 0.0f;
        float hue;
        if (saturation == 0.0f) {
            hue = 0.0f;
        } else {
            float redc = (float) (max - r) / (float) (max - min);
            float greenc = (float) (max - g) / (float) (max - min);
            float bluec = (float) (max - b) / (float) (max - min);
            if (r == max) {
                hue = bluec - greenc;
            } else if (g == max) {
                hue = 2.0f + redc - bluec;
            } else {
                hue = 4.0f + greenc - redc;
            }
            hue /= 6.0f;
            if (hue < 0.0f) {
                hue += 1.0f;
            }
        }
        out[0] = hue;
        out[1] = saturation;
        out[2] = brightness;
        return out;
    }

    /**
     * Converte HSB em RGB opaco ({@code 0xFFRRGGBB}). O matiz dá a volta (1.0 = 0.0);
     * saturação e brilho são limitados a 0.0 a 1.0.
     */
    public static int hsbToRgb(float hue, float saturation, float brightness) {
        float s = Math.max(0.0f, Math.min(1.0f, saturation));
        float v = Math.max(0.0f, Math.min(1.0f, brightness));

        int r;
        int g;
        int b;
        if (s == 0.0f) {
            r = g = b = (int) (v * 255.0f + 0.5f);
        } else {
            float h = (hue - (float) Math.floor(hue)) * 6.0f;
            float f = h - (float) Math.floor(h);
            float p = v * (1.0f - s);
            float q = v * (1.0f - s * f);
            float t = v * (1.0f - (s * (1.0f - f)));
            switch (Math.min(5, (int) h)) {
                case 0:
                    r = (int) (v * 255.0f + 0.5f);
                    g = (int) (t * 255.0f + 0.5f);
                    b = (int) (p * 255.0f + 0.5f);
                    break;
                case 1:
                    r = (int) (q * 255.0f + 0.5f);
                    g = (int) (v * 255.0f + 0.5f);
                    b = (int) (p * 255.0f + 0.5f);
                    break;
                case 2:
                    r = (int) (p * 255.0f + 0.5f);
                    g = (int) (v * 255.0f + 0.5f);
                    b = (int) (t * 255.0f + 0.5f);
                    break;
                case 3:
                    r = (int) (p * 255.0f + 0.5f);
                    g = (int) (q * 255.0f + 0.5f);
                    b = (int) (v * 255.0f + 0.5f);
                    break;
                case 4:
                    r = (int) (t * 255.0f + 0.5f);
                    g = (int) (p * 255.0f + 0.5f);
                    b = (int) (v * 255.0f + 0.5f);
                    break;
                default:
                    r = (int) (v * 255.0f + 0.5f);
                    g = (int) (p * 255.0f + 0.5f);
                    b = (int) (q * 255.0f + 0.5f);
                    break;
            }
        }
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int clamp255(int value) {
        return Math.max(0, Math.min(255, value));
    }
}
