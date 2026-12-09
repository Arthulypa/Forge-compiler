package com.malhadin.client.setting;

import com.google.gson.JsonElement;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;

/**
 * Base de todo valor configurável de um módulo.
 *
 * <p>Cada setting sabe validar o próprio valor ({@link #sanitize(Object)}) e se
 * converter de/para JSON. Nenhuma dependência de Minecraft, Forge ou LWJGL.</p>
 *
 * <p>O {@code name} é também a chave no JSON, então deve ser estável e único
 * dentro do módulo.</p>
 *
 * <p><b>Compatibilidade:</b> usa somente a API do Gson 2.2.4 (a versão que
 * acompanha o Minecraft 1.8.9).</p>
 */
public abstract class Setting<T> {

    private final String name;
    private final String description;
    private final T defaultValue;
    private final List<SettingChangeListener<T>> listeners = new CopyOnWriteArrayList<SettingChangeListener<T>>();

    private T value;
    private BooleanSupplier visibility = alwaysVisible();
    private Runnable owner;

    /**
     * @param defaultValue valor padrão <b>já normalizado</b> pela subclasse (as subclasses
     *                     fazem isso com um método estático na chamada de {@code super}).
     */
    protected Setting(String name, String description, T defaultValue) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Setting name must not be empty");
        }
        this.name = name;
        this.description = description == null ? "" : description;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public final String getName() {
        return name;
    }

    public final String getDescription() {
        return description;
    }

    public final T get() {
        return value;
    }

    public final T getDefault() {
        return defaultValue;
    }

    public final boolean isDefault() {
        return defaultValue.equals(value);
    }

    /**
     * Define um novo valor. O valor passa por {@link #sanitize(Object)} primeiro.
     *
     * @return {@code true} se o valor mudou
     */
    public final boolean set(T newValue) {
        T sanitized = sanitize(newValue);
        if (value.equals(sanitized)) {
            return false;
        }
        T oldValue = value;
        value = sanitized;
        for (SettingChangeListener<T> listener : listeners) {
            listener.onChanged(this, oldValue, sanitized);
        }
        if (owner != null) {
            owner.run();
        }
        return true;
    }

    public final void reset() {
        set(defaultValue);
    }

    public final void addListener(SettingChangeListener<T> listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public final void removeListener(SettingChangeListener<T> listener) {
        listeners.remove(listener);
    }

    /**
     * Define quando a setting aparece na UI (por exemplo, só mostrar "Radius" quando
     * "Rounded" está ligado). Não afeta o valor nem o salvamento.
     */
    public final Setting<T> visibleWhen(BooleanSupplier condition) {
        this.visibility = condition == null ? alwaysVisible() : condition;
        return this;
    }

    public final boolean isVisible() {
        return visibility.getAsBoolean();
    }

    /**
     * Liga esta setting ao módulo dono, que é avisado a cada mudança. Chamado por
     * {@code Module#addSetting}; uma setting só pode pertencer a um módulo.
     */
    public final void bindOwner(Runnable onChange) {
        if (owner != null) {
            throw new IllegalStateException("Setting '" + name + "' already belongs to a module");
        }
        owner = onChange;
    }

    /**
     * Converte qualquer valor recebido para um valor válido (limites, passo, lista de
     * modos, etc.). Deve sempre retornar um valor não nulo e válido.
     */
    protected abstract T sanitize(T raw);

    /** Valor atual em JSON. */
    public abstract JsonElement serialize();

    /**
     * Aplica um valor vindo do JSON. Deve ser tolerante: nunca lançar por dado inválido.
     *
     * @return {@code true} se o elemento era válido e foi aplicado; {@code false} se foi
     *         ignorado (o valor atual permanece)
     */
    public abstract boolean deserialize(JsonElement element);

    private static BooleanSupplier alwaysVisible() {
        return () -> true;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + name + "=" + value + "]";
    }
}
