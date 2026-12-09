package com.malhadin.client.util;

/** Curvas de interpolação para animações. Entrada e saída em 0.0 a 1.0 (OUT_BACK passa um pouco de 1.0). */
public enum Easing {

    LINEAR,
    OUT_CUBIC,
    IN_OUT_CUBIC,
    /** "Elástico" suave: ultrapassa o destino e volta, como o toggle do Jello. */
    OUT_BACK;

    private static final float BACK = 1.45f;

    public float apply(float t) {
        float x = Math.max(0.0f, Math.min(1.0f, t));
        switch (this) {
            case OUT_CUBIC: {
                float inv = 1.0f - x;
                return 1.0f - inv * inv * inv;
            }
            case IN_OUT_CUBIC:
                if (x < 0.5f) {
                    return 4.0f * x * x * x;
                } else {
                    float v = -2.0f * x + 2.0f;
                    return 1.0f - (v * v * v) / 2.0f;
                }
            case OUT_BACK: {
                float c3 = BACK + 1.0f;
                float v = x - 1.0f;
                return 1.0f + c3 * v * v * v + BACK * v * v;
            }
            case LINEAR:
            default:
                return x;
        }
    }
}
