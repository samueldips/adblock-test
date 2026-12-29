package com.dips.adblocktest.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import com.dips.adblocktest.config.AdIds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** Snapshot of how the device is currently connected — helpful context for ad-block testing. */
data class NetworkEnvironment(
    val internetReachable: Boolean,
    val transport: String,
    val vpnActive: Boolean,
    val privateDnsMode: String,
    val privateDnsHost: String?,
) {
    val blockerHint: String
        get() = buildList {
            if (vpnActive) add("VPN active")
            if (!privateDnsHost.isNullOrBlank()) add("Private DNS ($privateDnsHost)")
            else if (privateDnsMode == "opportunistic") add("Private DNS (Auto)")
        }.joinToString(" · ").ifEmpty { "Standard DNS · No VPN" }
}

object NetworkInspector {
    fun snapshot(context: Context, internetReachable: Boolean = true): NetworkEnvironment {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val active = cm?.activeNetwork
        val caps = active?.let { cm.getNetworkCapabilities(it) }
        val link = active?.let { cm.getLinkProperties(it) }

        val transport = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }
        val vpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val dnsHost = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) link?.privateDnsServerName else null
        val dnsMode = runCatching {
            Settings.Global.getString(context.contentResolver, "private_dns_mode")
        }.getOrNull() ?: if (dnsHost != null) "hostname" else "off"

        return NetworkEnvironment(
            internetReachable = internetReachable,
            transport = transport,
            vpnActive = vpn,
            privateDnsMode = dnsMode,
            privateDnsHost = dnsHost,
        )
    }

    suspend fun checkConnectivity(context: Context): NetworkEnvironment = withContext(Dispatchers.IO) {
        val reachable = probeGenerate204()
        snapshot(context, internetReachable = reachable)
    }

    private fun probeGenerate204(): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(AdIds.CONNECTIVITY_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5_000
                readTimeout = 5_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "AdBlockTest/2.0 connectivity-check")
            }
            val code = conn.responseCode
            code == 204 || code == 200
        } catch (_: Throwable) {
            false
        } finally {
            conn?.disconnect()
        }
    }
}
