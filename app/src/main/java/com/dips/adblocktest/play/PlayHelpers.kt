package com.dips.adblocktest.play

import android.app.Activity
import android.util.Log
import com.dips.adblocktest.data.Prefs
import com.dips.adblocktest.model.ProbeResult
import com.dips.adblocktest.model.ProbeStatus
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.TimeUnit

/**
 * Flexible in-app update wrapper. Exposes [updateDownloaded] as a StateFlow so
 * Compose can render a non-intrusive banner instead of blocking AlertDialogs.
 * Safe no-op on sideloaded / debug builds without Play Store.
 */
class PlayUpdateController(private val activity: Activity) {
    private var manager: AppUpdateManager? = null
    private val _updateDownloaded = MutableStateFlow(false)
    val updateDownloaded: StateFlow<Boolean> = _updateDownloaded.asStateFlow()

    private val listener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            _updateDownloaded.value = true
        }
    }

    fun check(promptIfAvailable: Boolean = true) {
        try {
            val mgr = manager ?: AppUpdateManagerFactory.create(activity).also {
                it.registerListener(listener)
                manager = it
            }
            mgr.appUpdateInfo.addOnSuccessListener { info ->
                try {
                    when {
                        info.installStatus() == InstallStatus.DOWNLOADED -> _updateDownloaded.value = true
                        promptIfAvailable &&
                            info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                            info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> {
                            @Suppress("DEPRECATION")
                            mgr.startUpdateFlowForResult(
                                info,
                                activity,
                                AppUpdateOptions.defaultOptions(AppUpdateType.FLEXIBLE),
                                REQUEST_UPDATE,
                            )
                        }
                    }
                } catch (t: Throwable) {
                    Log.w(TAG, "update check flow failed", t)
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Play AppUpdate unavailable", t)
        }
    }

    fun completeUpdate() {
        runCatching { manager?.completeUpdate() }
    }

    fun dispose() {
        runCatching { manager?.unregisterListener(listener) }
    }

    companion object {
        private const val TAG = "AdBlockTest"
        const val REQUEST_UPDATE = 4242
    }
}

/**
 * Non-intrusive Play in-app review helper.
 * Fires at most once per 30 days (max 5 times total) after a completed run.
 */
object PlayReviewHelper {
    private const val TAG = "AdBlockTest"
    private val COOLDOWN_MS = TimeUnit.DAYS.toMillis(30)
    private const val MAX_PROMPTS = 5

    fun maybePrompt(activity: Activity, prefs: Prefs, results: List<ProbeResult>) {
        try {
            if (results.none { it.status == ProbeStatus.BLOCKED || it.status == ProbeStatus.AD_LOADED }) return
            val now = System.currentTimeMillis()
            if (now - prefs.lastReviewPrompt < COOLDOWN_MS) return
            if (prefs.reviewPromptCount >= MAX_PROMPTS) return

            prefs.lastReviewPrompt = now
            prefs.reviewPromptCount = prefs.reviewPromptCount + 1

            val manager = ReviewManagerFactory.create(activity)
            manager.requestReviewFlow().addOnCompleteListener { task ->
                runCatching {
                    if (task.isSuccessful) {
                        manager.launchReviewFlow(activity, task.result)
                    }
                }.onFailure { Log.w(TAG, "review flow failed", it) }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Play Review unavailable", t)
        }
    }
}
