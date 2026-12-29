package com.dips.adblocktest.probe

import android.app.Activity
import android.view.View
import com.dips.adblocktest.model.AdFormat
import com.dips.adblocktest.model.ProbeResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

sealed interface AdPreview {
    data class Banner(val title: String, val view: View) : AdPreview
    data class Fullscreen(val title: String, val launch: (Activity) -> Unit) : AdPreview
}

/**
 * Ephemeral store of loaded test-ad instances for the active session so
 * [ProbeResult] stays a pure serializable data class with zero Activity leaks.
 */
class AdPreviewRegistry {
    private val map = ConcurrentHashMap<String, AdPreview>()
    private val _availableKeys = MutableStateFlow<Set<String>>(emptySet())
    val availableKeys: StateFlow<Set<String>> = _availableKeys.asStateFlow()

    fun put(networkId: String, format: AdFormat, preview: AdPreview) {
        val key = ProbeResult.key(networkId, format)
        map[key] = preview
        _availableKeys.value = map.keys.toSet()
    }

    fun get(networkId: String, format: AdFormat): AdPreview? =
        map[ProbeResult.key(networkId, format)]

    fun removeNetwork(networkId: String) {
        val prefix = "$networkId|"
        map.keys.removeIf { it.startsWith(prefix) }
        _availableKeys.value = map.keys.toSet()
    }

    fun clear() {
        map.clear()
        _availableKeys.value = emptySet()
    }
}
