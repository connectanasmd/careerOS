package com.example.data

import java.net.URI

/**
 * Input validation and sanitization helpers for user-entered prompts, skills, notes, and URLs.
 */
object InputSanitizer {

    const val MAX_INTERESTS_LENGTH = 600
    const val MAX_SKILL_NAME_LENGTH = 80
    const val MAX_REPO_URL_LENGTH = 300
    const val MAX_BUILD_NOTES_LENGTH = 1000
    const val MAX_AGENT_MESSAGE_LENGTH = 1000

    private val blockedSchemes = setOf("javascript", "data", "file", "vbscript", "content")

    /**
     * Strips control characters (retaining newlines when [allowNewlines] is true) and bounds length.
     */
    fun sanitizeText(
        raw: String,
        maxLength: Int,
        allowNewlines: Boolean = false
    ): String {
        val sb = StringBuilder(raw.length.coerceAtMost(maxLength))
        for (ch in raw) {
            if (sb.length >= maxLength) break
            when {
                ch == '\n' && allowNewlines -> sb.append(ch)
                ch == '\r' || ch == '\t' -> if (allowNewlines) sb.append(' ')
                ch.isISOControl() -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Sanitizes text before passing it into Gemini prompt templates.
     */
    fun sanitizeForPrompt(raw: String, maxLength: Int): String =
        sanitizeText(raw, maxLength, allowNewlines = true)
            .replace("\"\"\"", "\"")
            .trim()

    /**
     * Sanitizes interactive text entry for a repository/demo URL field without disrupting typing.
     */
    fun sanitizeRepoUrlInput(raw: String): String =
        sanitizeText(raw, MAX_REPO_URL_LENGTH, allowNewlines = false)
            .filterNot { it.isWhitespace() }

    /**
     * Validates an optional repository/demo URL.
     * Returns `null` when empty or valid (`http://` or `https://` with a non-empty host),
     * or a user-facing validation error message otherwise.
     */
    fun validateRepoUrl(url: String): String? {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.length > MAX_REPO_URL_LENGTH) {
            return "Link must be $MAX_REPO_URL_LENGTH characters or fewer."
        }
        val schemePrefix = trimmed.substringBefore(':', missingDelimiterValue = "").lowercase()
        if (schemePrefix in blockedSchemes) {
            return "Unsafe link scheme is not allowed. Use https:// or http://."
        }
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase()
            val host = uri.host
            when {
                scheme !in setOf("http", "https") ->
                    "Use a full http:// or https:// repository or demo link."
                host.isNullOrBlank() || !host.contains('.') ->
                    "Enter a valid host (for example, https://github.com/user/repo)."
                else -> null
            }
        } catch (_: Exception) {
            "Enter a valid repository or demo URL (https://...)."
        }
    }
}
