package com.malhadin.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Setting de escolha entre opções de texto (por exemplo "Rounded", "Square").
 * A comparação ignora maiúsculas/minúsculas, mas o valor guardado e salvo é
 * sempre o texto exatamente como foi declarado na lista de modos.
 */
public final class ModeSetting extends Setting<String> {

    private final List<String> modes;

    /**
     * @param defaultMode modo inicial; precisa existir em {@code modes}
     * @param modes       opções, sem repetição e sem texto vazio
     */
    public ModeSetting(String name, String description, String defaultMode, String... modes) {
        super(name, description, resolveDefault(defaultMode, modes));
        this.modes = Collections.unmodifiableList(new ArrayList<String>(Arrays.asList(modes)));
    }

    /** Opções na ordem declarada (visão somente leitura). */
    public List<String> getModes() {
        return modes;
    }

    public int getIndex() {
        return modes.indexOf(get());
    }

    /** Seleciona pelo índice; índices fora do intervalo dão a volta (útil para ciclar). */
    public void setIndex(int index) {
        set(modes.get(Math.floorMod(index, modes.size())));
    }

    public void next() {
        setIndex(getIndex() + 1);
    }

    public void previous() {
        setIndex(getIndex() - 1);
    }

    /** {@code true} se o modo atual é {@code mode} (sem diferenciar maiúsculas). */
    public boolean is(String mode) {
        return get().equalsIgnoreCase(mode);
    }

    @Override
    protected String sanitize(String raw) {
        String canonical = canonical(raw);
        return canonical != null ? canonical : get();
    }

    @Override
    public JsonElement serialize() {
        return new JsonPrimitive(get());
    }

    @Override
    public boolean deserialize(JsonElement element) {
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            return false;
        }
        String canonical = canonical(element.getAsString());
        if (canonical == null) {
            return false;
        }
        set(canonical);
        return true;
    }

    private String canonical(String candidate) {
        if (candidate == null) {
            return null;
        }
        for (String mode : modes) {
            if (mode.equalsIgnoreCase(candidate)) {
                return mode;
            }
        }
        return null;
    }

    private static String resolveDefault(String defaultMode, String[] modes) {
        if (modes == null || modes.length == 0) {
            throw new IllegalArgumentException("ModeSetting needs at least one mode");
        }
        for (int i = 0; i < modes.length; i++) {
            if (modes[i] == null || modes[i].trim().isEmpty()) {
                throw new IllegalArgumentException("Mode names must not be empty");
            }
            for (int j = 0; j < i; j++) {
                if (modes[j].equalsIgnoreCase(modes[i])) {
                    throw new IllegalArgumentException("Duplicate mode: " + modes[i]);
                }
            }
        }
        for (String mode : modes) {
            if (mode.equalsIgnoreCase(defaultMode)) {
                return mode;
            }
        }
        throw new IllegalArgumentException("Default mode '" + defaultMode + "' is not in " + Arrays.toString(modes));
    }
}
