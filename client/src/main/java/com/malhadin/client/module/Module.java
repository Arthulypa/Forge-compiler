package com.malhadin.client.module;

import com.google.gson.JsonObject;
import com.malhadin.client.setting.Setting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Base de todo módulo do client.
 *
 * <p>Um módulo guarda apenas <b>estado e lógica</b> (ligado, tecla, settings).
 * Renderização e eventos do Forge/Mixins ficam em outras camadas, que consultam
 * o módulo e chamam {@link #isEnabled()}. Esta classe não importa nada de
 * Minecraft, Forge ou LWJGL, o que permite portar o núcleo para 1.7.10 e Fabric.</p>
 *
 * <p>Uso típico numa subclasse:</p>
 * <pre>
 * public final class Keystrokes extends Module {
 *     private final BooleanSetting showCps = addSetting(new BooleanSetting("Show CPS", "Mostra os cliques por segundo", true));
 *
 *     public Keystrokes() {
 *         super("keystrokes", "Keystrokes", "Mostra as teclas pressionadas", Category.HUD, true);
 *     }
 * }
 * </pre>
 */
public abstract class Module {

    /** Valor de {@link #getKeyCode()} quando não há atalho. Igual a {@code Keyboard.KEY_NONE} do LWJGL 2. */
    public static final int KEY_NONE = 0;

    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_]+");

    private final String id;
    private final String name;
    private final String description;
    private final Category category;
    private final boolean enabledByDefault;

    private final List<Setting<?>> settings = new ArrayList<Setting<?>>();
    private final List<Setting<?>> settingsView = Collections.unmodifiableList(settings);
    private final Map<String, Setting<?>> settingsByName = new LinkedHashMap<String, Setting<?>>();

    private boolean enabled;
    private int keyCode = KEY_NONE;
    private ModuleManager manager;

    protected Module(String id, String name, String description, Category category) {
        this(id, name, description, category, false);
    }

    /**
     * @param id               identificador estável usado como chave no JSON (somente a-z, 0-9 e _).
     *                         Não mude depois de lançado, senão as configurações salvas se perdem.
     * @param name             nome exibido na interface
     * @param description      descrição curta exibida no ClickGUI
     * @param category         categoria do módulo
     * @param enabledByDefault estado inicial quando não há configuração salva
     */
    protected Module(String id, String name, String description, Category category, boolean enabledByDefault) {
        if (id == null || !ID_PATTERN.matcher(id).matches()) {
            throw new IllegalArgumentException("Module id must match [a-z0-9_]+ : " + id);
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Module name must not be empty (id=" + id + ")");
        }
        if (category == null) {
            throw new IllegalArgumentException("Module category must not be null (id=" + id + ")");
        }
        this.id = id;
        this.name = name;
        this.description = description == null ? "" : description;
        this.category = category;
        this.enabledByDefault = enabledByDefault;
    }

    // ------------------------------------------------------------------ identidade

    public final String getId() {
        return id;
    }

    public final String getName() {
        return name;
    }

    public final String getDescription() {
        return description;
    }

    public final Category getCategory() {
        return category;
    }

    public final boolean isEnabledByDefault() {
        return enabledByDefault;
    }

    // ------------------------------------------------------------------ estado

    /**
     * {@code false} para módulos internos que não são ligados/desligados (por exemplo, as
     * configurações do próprio ClickGUI): eles não aparecem como card na grade e seu atalho
     * não alterna o estado.
     */
    public boolean isToggleable() {
        return true;
    }

    public final boolean isEnabled() {
        return enabled;
    }

    public final void toggle() {
        setEnabled(!enabled);
    }

    /** Liga/desliga o módulo, executa {@link #onEnable()}/{@link #onDisable()} e notifica os listeners. */
    public final void setEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }
        this.enabled = enabled;
        runHook(enabled);
        if (manager != null) {
            manager.fireToggled(this);
        }
        notifyChanged();
    }

    /**
     * Usado pelo carregamento de configuração: aplica o estado executando os hooks
     * {@link #onEnable()}/{@link #onDisable()}, mas sem notificar listeners (evita
     * notificações de "módulo ligado" durante a inicialização).
     */
    public final void restoreEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }
        this.enabled = enabled;
        runHook(enabled);
    }

    private void runHook(boolean nowEnabled) {
        if (nowEnabled) {
            onEnable();
        } else {
            onDisable();
        }
    }

    /** Chamado quando o módulo passa a ficar ligado. */
    protected void onEnable() {
    }

    /** Chamado quando o módulo passa a ficar desligado. */
    protected void onDisable() {
    }

    // ------------------------------------------------------------------ atalho

    /** Código de tecla do LWJGL 2 ({@code Keyboard.KEY_*}) ou {@link #KEY_NONE}. */
    public final int getKeyCode() {
        return keyCode;
    }

    public final void setKeyCode(int keyCode) {
        if (this.keyCode == keyCode) {
            return;
        }
        this.keyCode = keyCode;
        notifyChanged();
    }

    // ------------------------------------------------------------------ settings

    /**
     * Registra uma setting neste módulo. Deve ser chamado no construtor da subclasse.
     * O nome da setting precisa ser único dentro do módulo (sem diferenciar maiúsculas).
     *
     * @return a própria setting, para guardar em um campo
     */
    protected final <S extends Setting<?>> S addSetting(S setting) {
        if (setting == null) {
            throw new IllegalArgumentException("setting == null (module " + id + ")");
        }
        String key = setting.getName().toLowerCase(Locale.ROOT);
        if (settingsByName.containsKey(key)) {
            throw new IllegalArgumentException("Duplicate setting '" + setting.getName() + "' in module " + id);
        }
        setting.bindOwner(new Runnable() {
            @Override
            public void run() {
                notifyChanged();
            }
        });
        settingsByName.put(key, setting);
        settings.add(setting);
        return setting;
    }

    /** Settings na ordem de registro (visão somente leitura). */
    public final List<Setting<?>> getSettings() {
        return settingsView;
    }

    /** Busca uma setting pelo nome (sem diferenciar maiúsculas) ou {@code null}. */
    public final Setting<?> getSetting(String settingName) {
        if (settingName == null) {
            return null;
        }
        return settingsByName.get(settingName.toLowerCase(Locale.ROOT));
    }

    /** Busca uma setting pelo nome e tipo; {@code null} se não existir ou for de outro tipo. */
    public final <S extends Setting<?>> S getSetting(String settingName, Class<S> type) {
        Setting<?> found = getSetting(settingName);
        return type.isInstance(found) ? type.cast(found) : null;
    }

    // ------------------------------------------------------------------ dados extras

    /**
     * Permite que módulos salvem dados além das settings (por exemplo, a lista de
     * KeyElements do Keystrokes ou a posição de um elemento de HUD). Retorne
     * {@code null} se não há nada extra. O objeto vai para a chave {@code "extra"}
     * do módulo no JSON.
     */
    public JsonObject serializeExtra() {
        return null;
    }

    /** Recebe de volta o objeto devolvido por {@link #serializeExtra()}. Deve ser tolerante a dados inválidos. */
    public void deserializeExtra(JsonObject extra) {
    }

    // ------------------------------------------------------------------ ligação com o gerenciador

    final void attach(ModuleManager newManager) {
        if (manager != null && manager != newManager) {
            throw new IllegalStateException("Module " + id + " is already registered in another ModuleManager");
        }
        manager = newManager;
    }

    private void notifyChanged() {
        if (manager != null) {
            manager.fireChanged(this);
        }
    }

    @Override
    public String toString() {
        return "Module[" + id + "]";
    }
}
