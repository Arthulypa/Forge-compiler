package com.malhadin.client.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.malhadin.client.module.Module;
import com.malhadin.client.module.ModuleManager;
import com.malhadin.client.setting.Setting;

import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Converte o estado dos módulos de/para uma árvore JSON. Não toca em disco
 * (isso é trabalho do {@link ConfigManager}) e só usa a API do Gson 2.2.4.
 *
 * <p>Formato:</p>
 * <pre>
 * {
 *   "configVersion": 1,
 *   "modules": {
 *     "keystrokes": {
 *       "enabled": true,
 *       "key": 0,
 *       "settings": { "Show CPS": true, "Scale": 1.0, "Color": "#FF3366FF", "Style": "Rounded" },
 *       "extra": { ... }
 *     }
 *   }
 * }
 * </pre>
 */
final class ConfigSerializer {

    private static final Logger LOGGER = Logger.getLogger(ConfigSerializer.class.getName());

    private ConfigSerializer() {
    }

    /**
     * @param orphans entradas de módulos que existiam no arquivo mas não estão registrados agora
     *                (por exemplo, ao voltar para uma versão mais antiga); são preservadas para
     *                não apagar configurações do usuário. Pode ser {@code null}.
     */
    static JsonObject serialize(ModuleManager manager, int version, JsonObject orphans) {
        JsonObject root = new JsonObject();
        root.addProperty("configVersion", version);

        JsonObject modules = new JsonObject();
        if (orphans != null) {
            for (Map.Entry<String, JsonElement> entry : orphans.entrySet()) {
                modules.add(entry.getKey(), entry.getValue());
            }
        }
        for (Module module : manager.getModules()) {
            modules.add(module.getId(), serializeModule(module));
        }
        root.add("modules", modules);
        return root;
    }

    private static JsonObject serializeModule(Module module) {
        JsonObject out = new JsonObject();
        out.addProperty("enabled", module.isEnabled());
        out.addProperty("key", module.getKeyCode());

        JsonObject settings = new JsonObject();
        for (Setting<?> setting : module.getSettings()) {
            try {
                settings.add(setting.getName(), setting.serialize());
            } catch (RuntimeException e) {
                LOGGER.log(Level.WARNING, "Could not serialize setting '" + setting.getName()
                        + "' of module " + module.getId(), e);
            }
        }
        out.add("settings", settings);

        try {
            JsonObject extra = module.serializeExtra();
            if (extra != null) {
                out.add("extra", extra);
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not serialize extra data of module " + module.getId(), e);
        }
        return out;
    }

    /**
     * Aplica o JSON aos módulos registrados. Para <b>todo</b> módulo registrado define o
     * estado inicial: o salvo no arquivo ou, se não houver, {@link Module#isEnabledByDefault()}.
     * Qualquer valor inválido é ignorado e o padrão da setting permanece.
     *
     * @param root raiz lida do arquivo, ou {@code null} se não há arquivo válido
     * @return entradas de módulos desconhecidos, para serem preservadas ao salvar
     */
    static JsonObject apply(JsonObject root, ModuleManager manager) {
        JsonObject modulesObject = asObject(root == null ? null : root.get("modules"));
        JsonObject orphans = new JsonObject();

        if (root != null) {
            JsonElement version = root.get("configVersion");
            if (version != null && version.isJsonPrimitive() && version.getAsJsonPrimitive().isNumber()
                    && version.getAsInt() > ConfigManager.CONFIG_VERSION) {
                LOGGER.warning("Config was written by a newer version (configVersion=" + version.getAsInt()
                        + "); unknown fields are kept but may be ignored.");
            }
        }

        if (modulesObject != null) {
            for (Map.Entry<String, JsonElement> entry : modulesObject.entrySet()) {
                if (manager.getById(entry.getKey()) == null) {
                    orphans.add(entry.getKey(), entry.getValue());
                }
            }
        }

        for (Module module : manager.getModules()) {
            JsonObject saved = modulesObject == null ? null : asObject(modulesObject.get(module.getId()));
            boolean enabled = module.isEnabledByDefault();
            if (saved != null) {
                applySettings(module, asObject(saved.get("settings")));
                applyKey(module, saved.get("key"));
                applyExtra(module, asObject(saved.get("extra")));
                JsonElement enabledElement = saved.get("enabled");
                if (enabledElement != null && enabledElement.isJsonPrimitive()
                        && enabledElement.getAsJsonPrimitive().isBoolean()) {
                    enabled = enabledElement.getAsBoolean();
                }
            }
            // por último, para onEnable()/onDisable() já enxergarem as settings carregadas
            try {
                module.restoreEnabled(enabled);
            } catch (RuntimeException e) {
                LOGGER.log(Level.WARNING, "Module " + module.getId() + " failed while restoring its enabled state", e);
            }
        }
        return orphans;
    }

    private static void applySettings(Module module, JsonObject settingsObject) {
        if (settingsObject == null) {
            return;
        }
        for (Setting<?> setting : module.getSettings()) {
            JsonElement element = settingsObject.get(setting.getName());
            if (element == null) {
                continue;
            }
            try {
                if (!setting.deserialize(element)) {
                    LOGGER.warning("Ignored invalid value for setting '" + setting.getName()
                            + "' of module " + module.getId() + ": " + element);
                }
            } catch (RuntimeException e) {
                LOGGER.log(Level.WARNING, "Failed to load setting '" + setting.getName()
                        + "' of module " + module.getId(), e);
            }
        }
    }

    private static void applyKey(Module module, JsonElement element) {
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            module.setKeyCode(element.getAsInt());
        }
    }

    private static void applyExtra(Module module, JsonObject extra) {
        if (extra == null) {
            return;
        }
        try {
            module.deserializeExtra(extra);
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Module " + module.getId() + " failed to load its extra data", e);
        }
    }

    private static JsonObject asObject(JsonElement element) {
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
    }
}
