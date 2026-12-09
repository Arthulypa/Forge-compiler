package com.malhadin.client.util;

/**
 * Valor que persegue um alvo com suavização exponencial (hover, scroll, barras).
 * Independente de FPS: depende só do {@code dt} em segundos.
 */
public final class SmoothValue {

    private final float speed;
    private float value;
    private float target;

    /** @param speed maior = mais rápido (8 a 20 é uma faixa agradável) */
    public SmoothValue(float initial, float speed) {
        this.value = initial;
        this.target = initial;
        this.speed = speed;
    }

    public void setTarget(float target) {
        this.target = target;
    }

    public float getTarget() {
        return target;
    }

    public float get() {
        return value;
    }

    public void snap(float v) {
        this.value = v;
        this.target = v;
    }

    public void update(float dt) {
        float diff = target - value;
        if (Math.abs(diff) < 0.0005f) {
            value = target;
            return;
        }
        value += diff * (1.0f - (float) Math.exp(-speed * dt));
    }
}
