package com.malhadin.client.module;

/**
 * Observador de mudanças nos módulos. Usado pela UI (notificações, animações
 * de toggle) e pelo gerenciador de configuração (marcar como "sujo" para o
 * salvamento automático). Ambos os métodos têm implementação vazia por padrão,
 * então quem implementa só sobrescreve o que precisa.
 */
public interface ModuleListener {

    /** Chamado quando o módulo é ligado/desligado por uma ação do usuário ou do código. */
    default void onToggled(Module module) {
    }

    /**
     * Chamado quando qualquer estado persistente do módulo muda: ligado/desligado,
     * tecla de atalho ou valor de qualquer setting.
     */
    default void onChanged(Module module) {
    }
}
