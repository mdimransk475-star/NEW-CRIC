package com.cricsquad.shared.data

/**
 * Pure Kotlin URL & phone validator (Android + iOS compatible).
 */
object MediaUrlValidator {

    private val YOUTUBE_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    private val HOST_VALID_REGEX = Regex("^[a-z0-9.-]+(:[0-9]+)?$")

    fun sanitizeHttpUrl(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank() || trimmed.length > 600) return ""
        val lower = trimmed.lowercase()
        val afterScheme = when {
            lower.startsWith("https://") -> trimmed.substring(8)
            lower.startsWith("http://") -> trimmed.substring(7)
            else -> return ""
        }
        val authority = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        val host = authority.substringAfter('@').lowercase()
        if (host.isEmpty() || !HOST_VALID_REGEX.matches(host)) return ""
        if (trimmed.any { it.isWhitespace() || it == '"' || it == '\'' || it == '<' || it == '>' }) {
            return ""
        }
        return trimmed
    }

    fun isValidHttpUrl(raw: String?): Boolean = sanitizeHttpUrl(raw).isNotEmpty()

    fun extractYouTubeId(rawUrl: String?): String? {
        val clean = sanitizeHttpUrl(rawUrl)
        if (clean.isEmpty()) return null
        val afterScheme = clean.substringAfter("://")
        val authority = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        val host = authority.substringAfter('@').substringBefore(':').lowercase()
            .removePrefix("www.").removePrefix("m.")
        val pathAndQuery = if ('/' in afterScheme) afterScheme.substringAfter('/') else ""
        val pathOnly = pathAndQuery.substringBefore('?').substringBefore('#')
        val queryPart = pathAndQuery.substringAfter('?', "").substringBefore('#')

        val candidate: String? = when {
            host == "youtu.be" -> {
                pathOnly.split('/').firstOrNull { it.isNotBlank() }
            }
            host == "youtube.com" || host == "youtube-nocookie.com" -> {
                val segments = pathOnly.split('/').filter { it.isNotBlank() }
                when {
                    segments.isEmpty() -> null
                    segments[0] == "watch" -> extractQueryParam(queryPart, "v")
                    segments[0] in listOf("embed", "shorts", "live", "v") -> segments.getOrNull(1)
                    else -> extractQueryParam(queryPart, "v")
                }
            }
            else -> null
        }
        return candidate?.takeIf { YOUTUBE_ID_REGEX.matches(it) }
    }

    private fun extractQueryParam(query: String, key: String): String? {
        if (query.isEmpty()) return null
        for (pair in query.split('&')) {
            val idx = pair.indexOf('=')
            if (idx > 0 && pair.substring(0, idx) == key) {
                return pair.substring(idx + 1)
            }
        }
        return null
    }

    fun youtubeThumbnailUrl(videoId: String): String =
        "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

    fun youtubeWatchUrl(videoId: String): String =
        "https://www.youtube.com/watch?v=$videoId"

    fun isDirectVideoUrl(rawUrl: String?): Boolean {
        val clean = sanitizeHttpUrl(rawUrl)
        if (clean.isEmpty()) return false
        if (extractYouTubeId(clean) != null) return false
        return true
    }

    fun videoSourceBadge(rawUrl: String?): String {
        val clean = sanitizeHttpUrl(rawUrl)
        if (clean.isEmpty()) return "Invalid URL"
        if (extractYouTubeId(clean) != null) return "YouTube"
        val lower = clean.lowercase()
        return when {
            lower.contains("cloudinary.com") -> "Cloudinary"
            lower.contains("archive.org") -> "Archive.org"
            lower.contains(".mp4") -> "MP4"
            lower.contains(".webm") -> "WebM"
            lower.contains(".mov") -> "MOV"
            else -> "Video"
        }
    }

    fun normalizePhoneWithIndiaDefault(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        val digits = trimmed.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return when {
            digits.length == 10 -> "+91$digits"
            digits.length == 12 && digits.startsWith("91") -> "+$digits"
            trimmed.startsWith("+") -> "+${digits.take(15)}"
            else -> "+${digits.take(15)}"
        }
    }

    fun formatDisplayPhone(raw: String): String {
        val normalized = normalizePhoneWithIndiaDefault(raw)
        val digits = normalized.filter { it.isDigit() }
        return if (digits.length == 12 && digits.startsWith("91")) {
            "+91 ${digits.substring(2, 7)} ${digits.substring(7, 12)}"
        } else {
            normalized
        }
    }

    fun toWhatsAppDigits(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            else -> digits.take(15)
        }
    }

    fun urlEncodeComponent(value: String): String {
        val sb = StringBuilder(value.length * 2)
        val utf8 = value.encodeToByteArray()
        for (b in utf8) {
            val unsigned = b.toInt() and 0xFF
            val c = unsigned.toChar()
            if (
                (c in 'a'..'z') || (c in 'A'..'Z') || (c in '0'..'9') ||
                c == '-' || c == '_' || c == '.' || c == '~'
            ) {
                sb.append(c)
            } else if (c == ' ') {
                sb.append("%20")
            } else {
                sb.append('%')
                sb.append(HEX_DIGITS[(unsigned ushr 4) and 0x0F])
                sb.append(HEX_DIGITS[unsigned and 0x0F])
            }
        }
        return sb.toString()
    }

    private const val HEX_DIGITS = "0123456789ABCDEF"
}
