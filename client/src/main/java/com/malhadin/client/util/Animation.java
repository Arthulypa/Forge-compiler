package com.malhadin.client.util;

/**
 * Progresso 0.0 a 1.0 com duração fixa, indo para frente ou para trás conforme o alvo.
 * Independente de FPS: quem chama passa o {@code dt} (segundos) de cada frame.
 */
public final class Animation {

    private final float durationSeconds;
    private float progress;
    private boolean forward;

    public Animation(float durationSeconds, boolean startForwardFinished) {
        this.durationSeconds = Math.max(0.001f, durationSeconds);
        this.forward = startForwardFinished;
        this.progress = startForwardFinished ? 1.0f : 0.0f;
    }

    public void setForward(boolean forward) {
        this.forward = forward;
    }

    public boolean isForward() {
        return forward;
    }

    public void update(float dt) {
        float step = dt / durationSeconds;
        progress = Math.max(0.0f, Math.min(1.0f, progress + (forward ? step : -step)));
    }

    public float progress() {
        return progress;
    }

    public float eased(Easing easing) {
        return easing.apply(progress);
    }

    public void snap(boolean forward) {
        this.forward = forward;
        this.progress = forward ? 1.0f : 0.0f;
    }

    public boolean isFinished() {
        return forward ? progress >= 1.0f : progress <= 0.0f;
    }
}
