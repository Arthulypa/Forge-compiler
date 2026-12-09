package com.malhadin.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.malhadin.client.util.ColorUtil;

import java.util.Locale;

/**
 * Setting de cor, guardada como inteiro ARGB ({@code 0xAARRGGBB}), o formato que o
 * código de renderização espera. No JSON vira texto legível: {@code "#AARRGGBB"}
 * (ou {@code "#RRGGBB"} quando a setting não usa transparência). Ao carregar,
 * aceita {@code #RRGGBB}, {@code #AARRGGBB} e também um número inteiro.
 */
public final class ColorSetting extends Setting<Integer> {

    private final boolean allowAlpha;

    /** Cor com transparência permitida. */
    public ColorSetting(String name, String description, int defaultArgb) {
        this(name, description, defaultArgb, true);
    }

    /**
     * @param allowAlpha se {@code false}, a cor é sempre opaca (alpha 255)
     */
    public ColorSetting(String name, String description, int defaultArgb, boolean allowAlpha) {
        super(name, description, applyAlphaRule(defaultArgb, allowAlpha));
        this.allowAlpha = allowAlpha;
    }

    public boolean isAlphaAllowed() {
        return allowAlpha;
    }

    /** Cor atual como {@code int} ARGB, sem boxing. */
    public int getArgb() {
        return get();
    }

    public int getAlpha() {
        return ColorUtil.alpha(get());
    }

    public int getRed() {
        return ColorUtil.red(get());
    }

    public int getGreen() {
        return ColorUtil.green(get());
    }

    public int getBlue() {
        return ColorUtil.blue(get());
    }

    /** Matiz, saturação e brilho (0.0 a 1.0) da cor atual, escritos em {@code out[0..2]}. */
    public float[] getHsb(float[] out) {
        return ColorUtil.toHsb(get(), out);
    }

    public float getHue() {
        return getHsb(new float[3])[0];
    }

    public float getSaturation() {
        return getHsb(new float[3])[1];
    }

    public float getBrightness() {
        return getHsb(new float[3])[2];
    }

    /** Troca matiz/saturação/brilho (0.0 a 1.0) mantendo o alpha atual. */
    public void setHsb(float hue, float saturation, float brightness) {
        int rgb = ColorUtil.hsbToRgb(hue, saturation, brightness) & 0x00FFFFFF;
        set((get() & 0xFF000000) | rgb);
    }

    /** Troca o alpha (0 a 255) mantendo o RGB atual. Sem efeito se a setting for opaca. */
    public void setAlpha(int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        set((a << 24) | (get() & 0x00FFFFFF));
    }

    public void setRgb(int red, int green, int blue) {
        set(ColorUtil.argb(getAlpha(), red, green, blue));
    }

    /** Texto no mesmo formato salvo no JSON. */
    public String toHex() {
        return allowAlpha
                ? String.format(Locale.ROOT, "#%08X", get())
                : String.format(Locale.ROOT, "#%06X", get() & 0x00FFFFFF);
    }

    @Override
    protected Integer sanitize(Integer raw) {
        return raw == null ? getDefault() : applyAlphaRule(raw, allowAlpha);
    }

    @Override
    public JsonElement serialize() {
        return new JsonPrimitive(toHex());
    }

    @Override
    public boolean deserialize(JsonElement element) {
        if (element == null || !element.isJsonPrimitive()) {
            return false;
        }
        JsonPrimitive primitive = element.getAsJsonPrimitive();
        if (primitive.isNumber()) {
            set((int) primitive.getAsLong());
            return true;
        }
        if (primitive.isString()) {
            Integer parsed = parseHex(primitive.getAsString());
            if (parsed != null) {
                set(parsed);
                return true;
            }
        }
        return false;
    }

    private static int applyAlphaRule(int argb, boolean allowAlpha) {
        return allowAlpha ? argb : (argb | 0xFF000000);
    }

    /** Aceita {@code #RRGGBB}, {@code #AARRGGBB}, {@code 0xRRGGBB}, {@code 0xAARRGGBB} ou só os dígitos. */
    private static Integer parseHex(String text) {
        String digits = text.trim();
        if (digits.startsWith("#")) {
            digits = digits.substring(1);
        } else if (digits.startsWith("0x") || digits.startsWith("0X")) {
            digits = digits.substring(2);
        }
        if (digits.length() != 6 && digits.length() != 8) {
            return null;
        }
        for (int i = 0; i < digits.length(); i++) {
            if (Character.digit(digits.charAt(i), 16) < 0) {
                return null;
            }
        }
        long parsed = Long.parseLong(digits, 16);
        if (digits.length() == 6) {
            parsed |= 0xFF000000L;
        }
        return (int) parsed;
    }
}
