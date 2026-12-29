package com.dips.adblocktest.data

import android.content.Context
import android.content.SharedPreferences
import com.dips.adblocktest.model.AdFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Which networks / formats the user wants to test. */
data class Scope(private val enabled: Map<String, Set<AdFormat>>) {
    fun formatsFor(networkId: String): Set<AdFormat> = enabled[networkId].orEmpty()
    fun isEnabled(networkId: String, format: AdFormat) = format in formatsFor(networkId)
    fun isNetworkEnabled(networkId: String) = formatsFor(networkId).isNotEmpty()
    val activeCount: Int get() = enabled.values.sumOf { it.size }
}

enum class ThemeMode(val label: String) { SYSTEM("System"), DARK("Dark"), LIGHT("Light") }

data class Settings(
    val probeTimeoutSec: Int = 30,
    val parallel: Boolean = true,
    val theme: ThemeMode = ThemeMode.DARK,
)

/**
 * SharedPreferences-backed configuration. Uses the same file and keys as v1.x
 * (`adblock_test_lab`, `enabled_<id>`, `fmt_enabled_<id>_<FORMAT>`) so existing
 * users keep their scope selection after upgrading.
 */
class Prefs(context: Context, private val catalog: Map<String, List<AdFormat>>) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _scope = MutableStateFlow(readScope())
    val scope: StateFlow<Scope> = _scope.asStateFlow()

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private fun readScope(): Scope = Scope(catalog.mapValues { (id, formats) ->
        if (!prefs.getBoolean(KEY_ENABLED + id, true)) emptySet()
        else formats.filter { prefs.getBoolean(fmtKey(id, it), true) }.toSet()
    })

    private fun readSettings() = Settings(
        probeTimeoutSec = prefs.getInt(KEY_TIMEOUT, 30),
        parallel = prefs.getBoolean(KEY_PARALLEL, true),
        theme = runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, null)!!) }
            .getOrDefault(ThemeMode.DARK),
    )

    fun setFormat(networkId: String, format: AdFormat, on: Boolean) {
        val current = _scope.value.formatsFor(networkId)
        writeNetwork(networkId, if (on) current + format else current - format)
    }

    fun setNetwork(networkId: String, on: Boolean) {
        writeNetwork(networkId, if (on) catalog[networkId].orEmpty().toSet() else emptySet())
    }

    /** Applies the same format selection to every network. */
    fun applyPreset(formats: Set<AdFormat>) {
        val e = prefs.edit()
        catalog.forEach { (id, supported) -> putNetwork(e, id, supported.filter { it in formats }.toSet()) }
        e.apply()
        _scope.value = readScope()
    }

    private fun writeNetwork(id: String, formats: Set<AdFormat>) {
        val e = prefs.edit()
        putNetwork(e, id, formats)
        e.apply()
        _scope.value = readScope()
    }

    private fun putNetwork(e: SharedPreferences.Editor, id: String, formats: Set<AdFormat>) {
        e.putBoolean(KEY_ENABLED + id, formats.isNotEmpty())
        catalog[id].orEmpty().forEach { e.putBoolean(fmtKey(id, it), it in formats) }
    }

    fun updateSettings(transform: (Settings) -> Settings) {
        val s = transform(_settings.value)
        prefs.edit()
            .putInt(KEY_TIMEOUT, s.probeTimeoutSec)
            .putBoolean(KEY_PARALLEL, s.parallel)
            .putString(KEY_THEME, s.theme.name)
            .apply()
        _settings.value = s
    }

    var runCount: Int
        get() = prefs.getInt(KEY_RUN_COUNT, 0)
        set(v) = prefs.edit().putInt(KEY_RUN_COUNT, v).apply()

    var lastReviewPrompt: Long
        get() = prefs.getLong(KEY_LAST_REVIEW_PROMPT, 0)
        set(v) = prefs.edit().putLong(KEY_LAST_REVIEW_PROMPT, v).apply()

    var reviewPromptCount: Int
        get() = prefs.getInt(KEY_REVIEW_PROMPTS, 0)
        set(v) = prefs.edit().putInt(KEY_REVIEW_PROMPTS, v).apply()

    /** v1.x stored only the last run as a JSON array; read once for migration. */
    fun takeLegacyResults(): String? {
        val json = prefs.getString(KEY_LEGACY_RESULTS, null) ?: return null
        prefs.edit().remove(KEY_LEGACY_RESULTS).apply()
        return json
    }

    private fun fmtKey(id: String, f: AdFormat) = KEY_FORMAT + id + "_" + f.name

    private companion object {
        const val PREFS = "adblock_test_lab"
        const val KEY_LEGACY_RESULTS = "last_results_json"
        const val KEY_RUN_COUNT = "run_count"
        const val KEY_LAST_REVIEW_PROMPT = "last_review_prompt_ms"
        const val KEY_REVIEW_PROMPTS = "review_prompt_count"
        const val KEY_ENABLED = "enabled_"
        const val KEY_FORMAT = "fmt_enabled_"
        const val KEY_TIMEOUT = "probe_timeout_s"
        const val KEY_PARALLEL = "parallel_probing"
        const val KEY_THEME = "theme_mode"
    }
}
