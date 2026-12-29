package com.dips.adblocktest.probe

import android.app.Activity
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import java.util.concurrent.ConcurrentHashMap

/**
 * Provides isolated off-screen 320x50dp [FrameLayout] containers per ad network.
 *
 * Banner SDKs require window attachment and non-zero layout bounds to measure
 * and load ads. Giving every network its own slot lets all 7 networks probe
 * banners in parallel without clobbering a shared container.
 */
class BannerSlotHost(private val activity: Activity) {
    private val slots = ConcurrentHashMap<String, FrameLayout>()
    private var rootContainer: FrameLayout? = null

    /** Must be called on the main thread. */
    fun slotFor(networkId: String): FrameLayout {
        val root = ensureRoot()
        val existing = slots[networkId]
        if (existing != null && existing.parent === root) {
            existing.removeAllViews()
            return existing
        }
        val w = dp(320)
        val h = dp(50)
        val slot = FrameLayout(activity).apply {
            visibility = View.VISIBLE
            minimumWidth = w
            minimumHeight = h
        }
        root.addView(slot, FrameLayout.LayoutParams(w, h))
        slots[networkId] = slot
        return slot
    }

    fun clearAll() {
        slots.values.forEach { it.removeAllViews() }
    }

    private fun ensureRoot(): FrameLayout {
        val current = rootContainer
        if (current != null && current.isAttachedToWindow) return current
        val container = FrameLayout(activity).apply {
            visibility = View.VISIBLE
            // Keep laid out with real 320x50 dimensions while shifted off-screen.
            translationX = -10_000f
            translationY = -10_000f
        }
        activity.addContentView(
            container,
            ViewGroup.LayoutParams(dp(320), dp(50)),
        )
        rootContainer = container
        return container
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        activity.resources.displayMetrics,
    ).toInt()
}
