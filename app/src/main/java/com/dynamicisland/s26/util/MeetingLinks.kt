package com.dynamicisland.s26.util

/** Encontra o link de videochamada (Meet, Zoom, Teams, Webex) em textos de um evento da agenda. */
object MeetingLinks {

    data class Link(val url: String, val provider: String)

    private val urlRegex = Regex("""https?://[^\s<>"'()\[\]]+""", RegexOption.IGNORE_CASE)

    private val providers = listOf(
        "meet.google.com" to "Meet",
        "zoom.us" to "Zoom",
        "zoom.com" to "Zoom",
        "teams.microsoft.com" to "Teams",
        "teams.live.com" to "Teams",
        "webex.com" to "Webex"
    )

    fun find(vararg texts: String?): Link? {
        for (text in texts) {
            if (text.isNullOrBlank()) continue
            for (match in urlRegex.findAll(text)) {
                val url = match.value.trimEnd('.', ',', ';', ':', '!', '?', '>')
                val host = hostOf(url) ?: continue
                val provider = providers.firstOrNull { (domain, _) ->
                    host == domain || host.endsWith(".$domain")
                }?.second ?: continue
                return Link(url, provider)
            }
        }
        return null
    }

    private fun hostOf(url: String): String? {
        val afterScheme = url.substringAfter("://", missingDelimiterValue = "")
        if (afterScheme.isEmpty()) return null
        return afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
            .substringAfterLast('@').substringBefore(':').lowercase().ifEmpty { null }
    }
}
