package com.malhadin.client.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Registro central dos módulos. Pensado para ser usado apenas pela thread do
 * client do Minecraft (tick/render/input).
 *
 * <p>Todos os módulos devem ser registrados <b>antes</b> de carregar a configuração
 * (veja {@code ClientCore#loadConfig()}), porque é o carregamento que define o
 * estado inicial de cada módulo.</p>
 */
public final class ModuleManager {

    private final List<Module> modules = new ArrayList<Module>();
    private final List<Module> modulesView = Collections.unmodifiableList(modules);
    private final Map<String, Module> modulesById = new HashMap<String, Module>();
    private final List<ModuleListener> listeners = new CopyOnWriteArrayList<ModuleListener>();

    /** Registra um módulo. O id precisa ser único. */
    public void register(Module module) {
        if (module == null) {
            throw new IllegalArgumentException("module == null");
        }
        if (modulesById.containsKey(module.getId())) {
            throw new IllegalArgumentException("Module id already registered: " + module.getId());
        }
        module.attach(this);
        modules.add(module);
        modulesById.put(module.getId(), module);
    }

    public void registerAll(Module... toRegister) {
        for (Module module : toRegister) {
            register(module);
        }
    }

    /** Todos os módulos, na ordem de registro (visão somente leitura). */
    public List<Module> getModules() {
        return modulesView;
    }

    /** Módulos de uma categoria, na ordem de registro. */
    public List<Module> getModules(Category category) {
        List<Module> result = new ArrayList<Module>();
        for (Module module : modules) {
            if (module.getCategory() == category) {
                result.add(module);
            }
        }
        return result;
    }

    public Module getById(String id) {
        return id == null ? null : modulesById.get(id);
    }

    /** Primeiro módulo registrado que seja instância de {@code type}, ou {@code null}. */
    public <M extends Module> M get(Class<M> type) {
        for (Module module : modules) {
            if (type.isInstance(module)) {
                return type.cast(module);
            }
        }
        return null;
    }

    /**
     * Alterna todos os módulos cujo atalho é {@code keyCode}.
     * A camada do Forge deve chamar isto no evento de teclado, ignorando quando
     * há uma tela aberta.
     *
     * @return {@code true} se algum módulo foi alternado
     */
    public boolean handleKeyPress(int keyCode) {
        if (keyCode == Module.KEY_NONE) {
            return false;
        }
        boolean toggled = false;
        // cópia para permitir que hooks registrem/alterem módulos sem ConcurrentModificationException
        for (Module module : new ArrayList<Module>(modules)) {
            if (module.isToggleable() && module.getKeyCode() == keyCode) {
                module.toggle();
                toggled = true;
            }
        }
        return toggled;
    }

    public void addListener(ModuleListener listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public void removeListener(ModuleListener listener) {
        listeners.remove(listener);
    }

    void fireToggled(Module module) {
        for (ModuleListener listener : listeners) {
            listener.onToggled(module);
        }
    }

    void fireChanged(Module module) {
        for (ModuleListener listener : listeners) {
            listener.onChanged(module);
        }
    }
}
