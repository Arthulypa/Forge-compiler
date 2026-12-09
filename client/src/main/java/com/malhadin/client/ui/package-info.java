/**
 * Camada de interface (ClickGUI, editor de HUD, animações).
 *
 * <p>Regra de arquitetura: classes deste pacote só <b>leem e alteram</b> o estado que vive em
 * {@code module} e {@code setting}; nunca guardam estado de configuração por conta própria.
 * Todo desenho passa por {@code util.render}, que é a única camada que fala com GL11,
 * GlStateManager e ScaledResolution da 1.8.9.</p>
 */
package com.malhadin.client.ui;
