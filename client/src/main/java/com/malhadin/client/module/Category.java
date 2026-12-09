package com.malhadin.client.module;

/**
 * Categorias exibidas no ClickGUI. A ordem de declaração é a ordem em que
 * os painéis aparecem na interface.
 *
 * <p>Lógica pura: nenhuma dependência de Minecraft, Forge ou LWJGL.</p>
 */
public enum Category {

    HUD("HUD"),
    COMBAT("Combat"),
    RENDER("Render"),
    UTILITY("Utility"),
    MISC("Misc");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    /** Nome exibido na interface. */
    public String getDisplayName() {
        return displayName;
    }
}
