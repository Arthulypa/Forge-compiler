package com.malhadin.client.ui;

import com.malhadin.client.module.Category;
import com.malhadin.client.module.Module;
import com.malhadin.client.setting.BooleanSetting;
import org.lwjgl.input.Keyboard;

/**
 * Configurações do próprio ClickGUI. Não é um módulo "ligável": não aparece na grade,
 * abre pelo botão Configurações, e o atalho dele (padrão: Shift direito) é a tecla que
 * abre a interface. Como é um {@link Module} comum, é salvo no JSON de graça.
 */
public final class ClickGuiModule extends Module {

    private final BooleanSetting animations = addSetting(
            new BooleanSetting("Animações", "Transições suaves nos cards e menus", true));

    public ClickGuiModule() {
        super("clickgui", "Configurações", "Ajustes do client e do ClickGUI", Category.MISC);
        setKeyCode(Keyboard.KEY_RSHIFT);
    }

    @Override
    public boolean isToggleable() {
        return false;
    }

    public boolean areAnimationsEnabled() {
        return animations.get();
    }
}
