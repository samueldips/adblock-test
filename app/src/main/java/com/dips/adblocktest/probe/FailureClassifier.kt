package com.dips.adblocktest.probe

import com.dips.adblocktest.model.ProbeStatus
import java.util.Locale

/**
 * Classifies SDK initialization and ad-load errors into [ProbeStatus].
 *
 * When [internetAvailable] is true (verified against generate_204), DNS,
 * socket, TLS, and timeout errors reaching an ad endpoint indicate active
 * ad-blocking (DNS sinkhole, VPN firewall, hosts file, etc.).
 */
object FailureClassifier {

    private val NO_FILL_TOKENS = listOf(
        "no fill", "no_fill", "no ad", "no ads", "ad not available",
        "no ad found", "ad_no_fill", "204",
    )

    private val NETWORK_TOKENS = listOf(
        "network", "connection", "connect", "timeout", "timed out",
        "unreachable", "unknownhost", "resolve host", "dns", "socket",
        "internet", "offline", "ssl", "tls", "econn", "reset by peer",
        "nodename", "eai_", "watchdog", "ioexception", "http",
        "failed to connect", "refused", "cleartext", "blocked",
    )

    fun classifyLoad(
        code: String?,
        message: String?,
        internetAvailable: Boolean,
        networkSpecific: ProbeStatus? = null,
    ): ProbeStatus {
        if (networkSpecific != null) {
            // If an SDK reports a network block code while the device is offline, avoid false "Blocked".
            return if (networkSpecific == ProbeStatus.BLOCKED && !internetAvailable) {
                ProbeStatus.ERROR
            } else {
                networkSpecific
            }
        }
        val combined = "${code.orEmpty()} ${message.orEmpty()}".lowercase(Locale.US)
        if (NO_FILL_TOKENS.any { it in combined } || ("fill" in combined && "unavailable" in combined)) {
            return ProbeStatus.NO_FILL
        }
        if (NETWORK_TOKENS.any { it in combined }) {
            return if (internetAvailable) ProbeStatus.BLOCKED else ProbeStatus.ERROR
        }
        return ProbeStatus.ERROR
    }

    fun classifyInit(code: String?, message: String?, internetAvailable: Boolean): ProbeStatus {
        if (code == "init_timeout") {
            return if (internetAvailable) ProbeStatus.BLOCKED else ProbeStatus.TIMEOUT
        }
        val combined = "${code.orEmpty()} ${message.orEmpty()}".lowercase(Locale.US)
        if (internetAvailable && NETWORK_TOKENS.any { it in combined }) {
            return ProbeStatus.BLOCKED
        }
        return ProbeStatus.INIT_FAILED
    }
}
