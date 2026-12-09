package com.malhadin.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Setting liga/desliga. No JSON vira {@code true}/{@code false}. */
public final class BooleanSetting extends Setting<Boolean> {

    public BooleanSetting(String name, String description, boolean defaultValue) {
        super(name, description, defaultValue);
    }

    /** Atalho sem boxing para {@link #get()}. */
    public boolean isEnabled() {
        return get();
    }

    public void toggle() {
        set(!get());
    }

    @Override
    protected Boolean sanitize(Boolean raw) {
        return raw != null && raw;
    }

    @Override
    public JsonElement serialize() {
        return new JsonPrimitive(get());
    }

    @Override
    public boolean deserialize(JsonElement element) {
        if (element == null || !element.isJsonPrimitive()) {
            return false;
        }
        JsonPrimitive primitive = element.getAsJsonPrimitive();
        if (!primitive.isBoolean()) {
            return false;
        }
        set(primitive.getAsBoolean());
        return true;
    }
}
