package com.example.data

import android.net.Uri

/**
 * Validates and classifies user-supplied media URLs (profile photos, gallery photos, match videos).
 * Strictly enforces http/https schemes and rejects unsafe or ephemeral schemes (blob:, file:, javascript:, data:).
 */
object MediaUrlValidator {

    private val YOUTUBE_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")

    fun sanitizeHttpUrl(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank() || trimmed.length > 600) return ""
        return try {
            val uri = Uri.parse(trimmed)
            val scheme = uri.scheme?.lowercase()
            val host = uri.host
            if ((scheme == "https" || scheme == "http") && !host.isNullOrBlank()) {
                trimmed
            } else {
                ""
            }
        } catch (_: Exception) {
            ""
        }
    }

    fun isValidHttpUrl(raw: String?): Boolean = sanitizeHttpUrl(raw).isNotEmpty()

    /**
     * Extracts an 11-character YouTube video ID from standard watch, short, shorts, or embed URLs.
     */
    fun extractYouTubeId(rawUrl: String?): String? {
        val clean = sanitizeHttpUrl(rawUrl)
        if (clean.isEmpty()) return null
        return try {
            val uri = Uri.parse(clean)
            val host = uri.host?.lowercase()?.removePrefix("www.")?.removePrefix("m.") ?: return null
            val candidate = when {
                host == "youtu.be" -> uri.pathSegments.firstOrNull()
                host == "youtube.com" || host == "youtube-nocookie.com" -> {
                    val segments = uri.pathSegments
                    when {
                        segments.isEmpty() -> null
                        segments[0] == "watch" -> uri.getQueryParameter("v")
                        segments[0] in listOf("embed", "shorts", "live", "v") -> segments.getOrNull(1)
                        else -> uri.getQueryParameter("v")
                    }
                }
                else -> null
            }
            candidate?.takeIf { YOUTUBE_ID_REGEX.matches(it) }
        } catch (_: Exception) {
            null
        }
    }

    fun youtubeThumbnailUrl(videoId: String): String {
        return "https://img.youtube.com/vi/$videoId/hqdefault.jpg"
    }

    fun youtubeWatchUrl(videoId: String): String {
        return "https://www.youtube.com/watch?v=$videoId"
    }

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

    /**
     * Formats phone/WhatsApp input with +91 default support while keeping digits clean for tel: and wa.me intents.
     */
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
}
