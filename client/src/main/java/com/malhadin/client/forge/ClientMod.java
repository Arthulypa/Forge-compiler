package com.malhadin.client.forge;

import com.malhadin.client.ClientCore;
import com.malhadin.client.ui.ClickGuiModule;
import com.malhadin.client.ui.clickgui.ClickGuiScreen;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

import java.io.File;

/**
 * Camada do Forge 1.8.9: cria o {@link ClientCore}, registra os módulos e repassa teclado e tick.
 * É a única classe aqui; para portar para 1.7.10 ou Fabric, troque este pacote.
 */
@Mod(modid = ClientMod.MODID, name = ClientCore.NAME, version = ClientCore.VERSION,
        clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public class ClientMod {

    public static final String MODID = "meuclient";

    private ClientCore core;
    private ClickGuiModule clickGui;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        core = new ClientCore(new File(mc.mcDataDir, "meuclient").toPath());

        clickGui = new ClickGuiModule();
        core.getModuleManager().register(clickGui);
        // os módulos de verdade são registrados aqui, antes do loadConfig()

        core.loadConfig();
        MinecraftForge.EVENT_BUS.register(this);

        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            @Override
            public void run() {
                core.shutdown();
            }
        }, "meuclient-config-flush"));
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        if (!Keyboard.getEventKeyState()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen != null) {
            return;
        }
        int key = Keyboard.getEventKey();
        if (key != 0 && key == clickGui.getKeyCode()) {
            mc.displayGuiScreen(new ClickGuiScreen(core, clickGui, null));
            return;
        }
        core.getModuleManager().handleKeyPress(key);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            core.tick();
        }
    }
}
