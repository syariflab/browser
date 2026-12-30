package com.litebrowser.app

import java.net.URLEncoder

object UrlUtil {
    private val HOST = Regex(
        """^(localhost|(\d{1,3}\.){3}\d{1,3}|[\p{L}\p{N}-]+(\.[\p{L}\p{N}-]+)*\.\p{L}{2,})(:\d+)?([/?#]\S*)?$"""
    )

    fun isWeb(url: String) =
        url.startsWith("http://", true) || url.startsWith("https://", true)

    fun toUrl(input: String): String? {
        val text = input.trim()
        return when {
            text.isEmpty() -> null
            isWeb(text) -> text
            HOST.matches(text) -> "https://$text"
            else -> "https://www.google.com/search?q=" + URLEncoder.encode(text, "UTF-8")
        }
    }
}
