package com.malhadin.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.malhadin.client.module.Module;
import com.malhadin.client.module.ModuleListener;
import com.malhadin.client.module.ModuleManager;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Carrega e salva a configuração de todos os módulos em um arquivo JSON.
 *
 * <ul>
 *   <li><b>Salvamento automático com debounce:</b> qualquer mudança em módulo/setting marca a
 *       configuração como "suja"; {@link #tick()} grava quando passou {@code autosaveDelayMillis}
 *       sem novas mudanças (arrastar um slider não grava a cada frame).</li>
 *   <li><b>Gravação segura:</b> escreve em um arquivo temporário e troca pelo definitivo, então
 *       uma queda no meio da gravação não corrompe a configuração.</li>
 *   <li><b>Arquivo corrompido:</b> é renomeado para {@code config.json.corrupt-<tempo>} e o client
 *       sobe com os padrões, sem perder o arquivo original.</li>
 *   <li><b>Tolerância:</b> valores inválidos são ignorados e módulos desconhecidos no arquivo são
 *       preservados ao salvar.</li>
 * </ul>
 *
 * Apenas a thread do client deve usar esta classe.
 */
public final class ConfigManager {

    /** Versão do formato do arquivo, gravada em {@code configVersion}. */
    public static final int CONFIG_VERSION = 1;

    public static final String DEFAULT_FILE_NAME = "config.json";
    public static final long DEFAULT_AUTOSAVE_DELAY_MILLIS = 1000L;

    private static final long RETRY_AFTER_FAILURE_MILLIS = 5000L;
    private static final Logger LOGGER = Logger.getLogger(ConfigManager.class.getName());

    private final Path configFile;
    private final ModuleManager moduleManager;
    private final long autosaveDelayMillis;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private JsonObject orphanedModules = new JsonObject();
    private boolean loading;
    private boolean dirty;
    private long lastChangeMillis;
    private long retryNotBeforeMillis;

    public ConfigManager(Path directory, ModuleManager moduleManager) {
        this(directory, DEFAULT_FILE_NAME, moduleManager, DEFAULT_AUTOSAVE_DELAY_MILLIS);
    }

    public ConfigManager(Path directory, String fileName, ModuleManager moduleManager, long autosaveDelayMillis) {
        if (directory == null || fileName == null || moduleManager == null) {
            throw new IllegalArgumentException("directory, fileName and moduleManager must not be null");
        }
        this.configFile = directory.resolve(fileName);
        this.moduleManager = moduleManager;
        this.autosaveDelayMillis = Math.max(0L, autosaveDelayMillis);

        moduleManager.addListener(new ModuleListener() {
            @Override
            public void onChanged(Module module) {
                if (!loading) {
                    markDirty(System.currentTimeMillis());
                }
            }
        });
    }

    public Path getConfigFile() {
        return configFile;
    }

    // ------------------------------------------------------------------ carregar

    /**
     * Lê o arquivo (se existir) e define o estado de todos os módulos registrados. Chame depois
     * de registrar todos os módulos. Nunca lança: em qualquer problema, usa os valores padrão.
     * Ao final, agenda uma gravação para normalizar o arquivo (criar o arquivo na primeira
     * execução e adicionar settings novas com seus padrões).
     */
    public void load() {
        JsonObject root = readRoot();
        loading = true;
        try {
            orphanedModules = ConfigSerializer.apply(root, moduleManager);
        } finally {
            loading = false;
        }
        markDirty(System.currentTimeMillis());
    }

    private JsonObject readRoot() {
        if (!Files.exists(configFile)) {
            return null;
        }
        try (Reader reader = Files.newBufferedReader(configFile, StandardCharsets.UTF_8)) {
            JsonElement element = new JsonParser().parse(reader);
            if (element == null || element.isJsonNull()) {
                return null; // arquivo vazio
            }
            if (element.isJsonObject()) {
                return element.getAsJsonObject();
            }
            quarantine("the root element is not a JSON object");
        } catch (JsonParseException e) {
            quarantine("invalid JSON (" + e.getMessage() + ")");
        } catch (IOException e) {
            quarantine("could not be read (" + e.getMessage() + ")");
        }
        return null;
    }

    private void quarantine(String reason) {
        Path target = configFile.resolveSibling(configFile.getFileName() + ".corrupt-" + System.currentTimeMillis());
        try {
            Files.move(configFile, target, StandardCopyOption.REPLACE_EXISTING);
            LOGGER.warning("Config " + reason + "; moved it to " + target + " and using default values.");
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Config " + reason + " and could not be moved aside; using default values.", e);
        }
    }

    // ------------------------------------------------------------------ salvar

    /**
     * Grava a configuração agora, de forma atômica quando o sistema de arquivos suporta.
     *
     * @return {@code true} se gravou com sucesso
     */
    public boolean save() {
        return save(System.currentTimeMillis());
    }

    private boolean save(long nowMillis) {
        dirty = false;
        try {
            JsonObject root = ConfigSerializer.serialize(moduleManager, CONFIG_VERSION, orphanedModules);
            String json = gson.toJson(root);

            Path parent = configFile.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path temp = configFile.resolveSibling(configFile.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                writer.write(json);
            }
            replaceFile(temp, configFile);
            return true;
        } catch (IOException | RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not save config to " + configFile, e);
            dirty = true;
            lastChangeMillis = nowMillis;
            retryNotBeforeMillis = nowMillis + RETRY_AFTER_FAILURE_MILLIS;
            return false;
        }
    }

    private static void replaceFile(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    // ------------------------------------------------------------------ autosave

    public boolean isDirty() {
        return dirty;
    }

    /** Marca a configuração como alterada. Normalmente não precisa chamar: os módulos avisam sozinhos. */
    public void markDirty() {
        markDirty(System.currentTimeMillis());
    }

    private void markDirty(long nowMillis) {
        dirty = true;
        lastChangeMillis = nowMillis;
    }

    /** Chame uma vez por tick do client: grava se há mudanças e já passou o tempo de debounce. */
    public void tick() {
        tick(System.currentTimeMillis());
    }

    /** Variante com relógio explícito (útil para testes). */
    public void tick(long nowMillis) {
        if (dirty && nowMillis - lastChangeMillis >= autosaveDelayMillis && nowMillis >= retryNotBeforeMillis) {
            save(nowMillis);
        }
    }

    /** Grava imediatamente se houver mudanças pendentes. Chame ao fechar o jogo. */
    public void flush() {
        if (dirty) {
            save(System.currentTimeMillis());
        }
    }
}
