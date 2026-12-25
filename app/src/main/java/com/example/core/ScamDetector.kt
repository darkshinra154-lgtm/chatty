package com.example.core

/**
 * Local, privacy-preserving heuristic scam & phishing link analyzer.
 * Runs exclusively on device — never sends private message text to external services.
 */
object ScamDetector {
    private val suspiciousKeywords = listOf(
        "verify-account", "claim-prize", "free-crypto", "urgent-bank",
        "login-reset-now", "otp-confirm", "bit.ly/", "tinyurl.com/",
    )

    private val ipUrlRegex = Regex("""https?://\d{1,3}(\.\d{1,3}){3}""")

    fun analyze(text: String): String? {
        val lower = text.lowercase()
        if (ipUrlRegex.containsMatchIn(lower)) {
            return "Direct IP address URL detected"
        }
        val matched = suspiciousKeywords.firstOrNull { lower.contains(it) }
        if (matched != null) {
            return "Suspicious link pattern ($matched)"
        }
        return null
    }
}
