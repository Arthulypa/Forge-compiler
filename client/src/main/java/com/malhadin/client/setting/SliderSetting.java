package com.malhadin.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * Setting numérica com mínimo, máximo e passo. Todo valor é limitado a
 * [min, max], encaixado no passo e arredondado para evitar ruído de ponto
 * flutuante (0.1 + 0.2 vira 0.3, não 0.30000000000000004).
 *
 * <p>Observação: o máximo só é alcançável se {@code (max - min)} for múltiplo do passo.</p>
 */
public final class SliderSetting extends Setting<Double> {

    private final double min;
    private final double max;
    private final double step;
    private final int decimals;

    public SliderSetting(String name, String description, double defaultValue, double min, double max, double step) {
        super(name, description, normalize(defaultValue, min, max, step));
        this.min = min;
        this.max = max;
        this.step = step;
        this.decimals = decimalsFor(min, step);
    }

    public double getMin() {
        return min;
    }

    public double getMax() {
        return max;
    }

    public double getStep() {
        return step;
    }

    /** Casas decimais significativas (derivadas do passo e do mínimo). */
    public int getDecimals() {
        return decimals;
    }

    /** Sobrecarga sem boxing: permite {@code slider.set(9)} e {@code slider.set(1.5)}. */
    public boolean set(double value) {
        return set(Double.valueOf(value));
    }

    public double getDouble() {
        return get();
    }

    public float getFloat() {
        return (float) get().doubleValue();
    }

    public int getInt() {
        return (int) Math.round(get());
    }

    /** Posição do valor entre o mínimo e o máximo, de 0.0 a 1.0 (para desenhar o slider). */
    public double getNormalized() {
        return (get() - min) / (max - min);
    }

    /** Define o valor a partir de uma posição de 0.0 a 1.0 (para arrastar o slider). */
    public void setNormalized(double position) {
        double clamped = Math.max(0.0, Math.min(1.0, position));
        set(min + clamped * (max - min));
    }

    /** Valor formatado com o número certo de casas decimais, independente do idioma do sistema. */
    public String getDisplayValue() {
        return String.format(Locale.ROOT, "%." + decimals + "f", get());
    }

    @Override
    protected Double sanitize(Double raw) {
        return raw == null ? getDefault() : normalize(raw, min, max, step);
    }

    @Override
    public JsonElement serialize() {
        // sliders de passo inteiro ficam como 9 e não 9.0 no JSON
        return decimals == 0 ? new JsonPrimitive(Long.valueOf(Math.round(get()))) : new JsonPrimitive(get());
    }

    @Override
    public boolean deserialize(JsonElement element) {
        if (element == null || !element.isJsonPrimitive()) {
            return false;
        }
        JsonPrimitive primitive = element.getAsJsonPrimitive();
        if (!primitive.isNumber()) {
            return false;
        }
        set(primitive.getAsDouble());
        return true;
    }

    // ------------------------------------------------------------------ helpers estáticos

    private static double normalize(double value, double min, double max, double step) {
        validate(min, max, step);
        double v = (Double.isNaN(value) || Double.isInfinite(value)) ? min : value;
        double clamped = Math.min(max, Math.max(min, v));
        double snapped = min + Math.floor((clamped - min) / step + 0.5) * step;
        snapped = Math.min(max, Math.max(min, snapped));
        return BigDecimal.valueOf(snapped).setScale(decimalsFor(min, step), RoundingMode.HALF_UP).doubleValue();
    }

    private static void validate(double min, double max, double step) {
        if (Double.isNaN(min) || Double.isInfinite(min) || Double.isNaN(max) || Double.isInfinite(max)
                || Double.isNaN(step) || Double.isInfinite(step)) {
            throw new IllegalArgumentException("min, max and step must be finite numbers");
        }
        if (!(max > min)) {
            throw new IllegalArgumentException("max must be greater than min (min=" + min + ", max=" + max + ")");
        }
        if (!(step > 0.0)) {
            throw new IllegalArgumentException("step must be greater than 0 (step=" + step + ")");
        }
    }

    private static int decimalsFor(double min, double step) {
        return Math.max(scaleOf(step), scaleOf(min));
    }

    private static int scaleOf(double value) {
        return Math.max(0, BigDecimal.valueOf(value).stripTrailingZeros().scale());
    }
}
