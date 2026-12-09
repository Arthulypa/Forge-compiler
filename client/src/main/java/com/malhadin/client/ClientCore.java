package com.malhadin.client;

import com.malhadin.client.config.ConfigManager;
import com.malhadin.client.module.ModuleManager;

import java.nio.file.Path;

/**
 * Ponto de entrada do <b>núcleo</b> do client: junta o {@link ModuleManager} e o
 * {@link ConfigManager}. Não tem estado estático e não importa nada de Minecraft,
 * Forge, Mixins ou LWJGL; a camada específica de versão (Forge 1.8.9 hoje, 1.7.10 ou
 * Fabric amanhã) apenas cria uma instância e repassa os eventos.
 *
 * <p>Ciclo de vida esperado na camada do Forge:</p>
 * <ol>
 *   <li>criar: {@code new ClientCore(configDir)}</li>
 *   <li>registrar módulos: {@code core.getModuleManager().register(...)}</li>
 *   <li>{@link #loadConfig()}</li>
 *   <li>a cada tick do client: {@link #tick()}</li>
 *   <li>ao fechar o jogo: {@link #shutdown()}</li>
 * </ol>
 */
public final class ClientCore {

    public static final String NAME = "MeuClient";
    public static final String VERSION = "0.1.0";

    private final ModuleManager moduleManager = new ModuleManager();
    private final ConfigManager configManager;

    /**
     * @param configDirectory pasta onde fica o {@code config.json} (por exemplo,
     *                        {@code new File(mc.mcDataDir, "meuclient").toPath()})
     */
    public ClientCore(Path configDirectory) {
        this.configManager = new ConfigManager(configDirectory, moduleManager);
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    /** Carrega a configuração e define o estado inicial de todos os módulos já registrados. */
    public void loadConfig() {
        configManager.load();
    }

    /** Deve ser chamado uma vez por tick do client; faz o salvamento automático. */
    public void tick() {
        configManager.tick();
    }

    /** Grava mudanças pendentes. Chame ao fechar o jogo. */
    public void shutdown() {
        configManager.flush();
    }
}
