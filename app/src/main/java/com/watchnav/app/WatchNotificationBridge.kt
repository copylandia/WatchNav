package com.watchnav.app

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object WatchNotificationBridge {
    private val listener = MutableStateFlow(false)
    val connected = listener.asStateFlow()
    fun setConnected(value: Boolean) { listener.value = value }
    private val mapsDiagnostic = MutableStateFlow("No Maps notification seen this session")
    val diagnostic = mapsDiagnostic.asStateFlow()
    fun setDiagnostic(value: String) { mapsDiagnostic.value = value }
    private val current = MutableStateFlow<NavigationData?>(null)
    val navigation = current.asStateFlow()
    fun update(data: NavigationData?) { current.value = data }
}
