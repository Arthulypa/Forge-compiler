/**
 * Primitivas de renderização (retângulos arredondados, sombras, blur, texto).
 *
 * <p>É a fronteira com o Minecraft 1.8.9 e o LWJGL 2 (GL11, GlStateManager, ScaledResolution).
 * Manter todo o código dependente de versão aqui e na camada de eventos do Forge/Mixins é o que
 * permite portar o restante do client para a 1.7.10 ou para Fabric trocando apenas estes
 * pacotes.</p>
 */
package com.malhadin.client.util.render;
