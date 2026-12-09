package com.malhadin.client.setting;

/**
 * Observador do valor de uma {@link Setting}. É chamado somente quando o valor
 * realmente muda (depois da validação/normalização).
 */
public interface SettingChangeListener<T> {

    void onChanged(Setting<T> setting, T oldValue, T newValue);
}
