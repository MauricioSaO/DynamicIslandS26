package com.dynamicisland.s26.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Modo "acima da barra de status" (opcional).
 *
 * Janelas de apps comuns (TYPE_APPLICATION_OVERLAY) ficam ABAIXO da barra de status, então o
 * toque em cima da ilha, ao lado da câmera, vai para a barra e nunca chega até nós. Um serviço
 * de acessibilidade pode criar uma janela TYPE_ACCESSIBILITY_OVERLAY, que fica acima da barra e
 * recebe o toque direto na pílula.
 *
 * Este serviço não lê o conteúdo da tela nem eventos de outros apps: ele só existe para
 * emprestar o seu WindowManager à ilha. Ativar é escolha do usuário em Configurações.
 */
class IslandAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        _instance.value = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        _instance.value = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        _instance.value = null
        super.onDestroy()
    }

    companion object {
        private val _instance = MutableStateFlow<IslandAccessibilityService?>(null)
        /** Serviço conectado, ou null quando o modo acessibilidade está desligado. */
        val instance: StateFlow<IslandAccessibilityService?> = _instance.asStateFlow()
    }
}
