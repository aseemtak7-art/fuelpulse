package com.fuelpulse.app.update

data class AppUpdateInfo(
    val versionName: String,
    val versionCode: Int? = null,
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val apkUrl: String,
    val sha256: String? = null,
    val fileSizeBytes: Long? = null,
    val isFromReleaseAsset: Boolean = false
)

object UpdateHelper {
    const val GITHUB_LATEST_RELEASE_API =
        "https://api.github.com/repos/aseemtak7-art/fuelpulse/releases/latest"
    const val FALLBACK_UPDATE_MANIFEST_URL =
        "https://raw.githubusercontent.com/aseemtak7-art/fuelpulse/main/docs/update.json"
    const val APKS_BRANCH_BASE_URL =
        "https://raw.githubusercontent.com/aseemtak7-art/fuelpulse/apks/"

    private val SHA256_REGEX = Regex(
        """SHA-?256[\s:*`=-]*([0-9a-fA-F]{64})""",
        RegexOption.IGNORE_CASE
    )
    private val BARE_VERSION_PREFIX = Regex("""^[vV]\s*""")
    private val NON_DIGITS = Regex("""[^0-9]""")

    fun normalizeVersion(raw: String): String {
        val trimmed = raw.trim().replace(BARE_VERSION_PREFIX, "")
        return trimmed.substringBefore('-').substringBefore('+').trim()
    }

    fun parseVersionParts(raw: String): List<Int> {
        val clean = normalizeVersion(raw)
        if (clean.isEmpty()) return emptyList()
        return clean.split('.').mapNotNull { part ->
            val digits = part.replace(NON_DIGITS, "")
            digits.toIntOrNull()
        }
    }

    fun isNewerVersion(
        remoteVersion: String,
        localVersion: String,
        remoteVersionCode: Int? = null,
        localVersionCode: Int? = null
    ): Boolean {
        if (remoteVersionCode != null && localVersionCode != null &&
            remoteVersionCode > 0 && localVersionCode > 0
        ) {
            return remoteVersionCode > localVersionCode
        }
        val remoteParts = parseVersionParts(remoteVersion)
        val localParts = parseVersionParts(localVersion)
        if (remoteParts.isEmpty() || localParts.isEmpty()) return false
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }

    fun extractSha256(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val match = SHA256_REGEX.find(text) ?: return null
        return match.groupValues[1].lowercase()
    }

    fun fallbackApkUrlForTag(tagName: String, apksBaseUrl: String = APKS_BRANCH_BASE_URL): String {
        val normalizedTag = if (tagName.startsWith("v", ignoreCase = true)) {
            "v${normalizeVersion(tagName)}"
        } else {
            "v${normalizeVersion(tagName)}"
        }
        val base = if (apksBaseUrl.endsWith("/")) apksBaseUrl else "$apksBaseUrl/"
        return "${base}FuelPulse-$normalizedTag.apk"
    }

    fun isSafeHttpsUrl(url: String): Boolean = url.trim().startsWith("https://", ignoreCase = true)

    fun parseGitHubRelease(
        json: String,
        apksBaseUrl: String = APKS_BRANCH_BASE_URL
    ): AppUpdateInfo? {
        val root = MiniJson.parseObject(json) ?: return null
        val isDraft = root["draft"] as? Boolean ?: false
        val isPrerelease = root["prerelease"] as? Boolean ?: false
        if (isDraft || isPrerelease) return null

        val tagName = (root["tag_name"] as? String)?.trim().orEmpty()
        if (tagName.isEmpty()) return null
        val versionName = normalizeVersion(tagName)
        if (versionName.isEmpty()) return null

        val title = (root["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            ?: "FuelPulse $tagName"
        val body = (root["body"] as? String)?.trim().orEmpty()
        val sha256 = extractSha256(body)
        val versionCode = extractVersionCode(body)

        @Suppress("UNCHECKED_CAST")
        val assets = root["assets"] as? List<Any?> ?: emptyList()
        var assetApkUrl: String? = null
        var assetSize: Long? = null
        for (item in assets) {
            val asset = item as? Map<String, Any?> ?: continue
            val name = (asset["name"] as? String).orEmpty()
            val dlUrl = (asset["browser_download_url"] as? String).orEmpty()
            if (name.endsWith(".apk", ignoreCase = true) && isSafeHttpsUrl(dlUrl)) {
                assetApkUrl = dlUrl
                assetSize = (asset["size"] as? Number)?.toLong()
                break
            }
        }

        val apkUrl = assetApkUrl ?: fallbackApkUrlForTag(tagName, apksBaseUrl)
        if (!isSafeHttpsUrl(apkUrl)) return null

        return AppUpdateInfo(
            versionName = versionName,
            versionCode = versionCode,
            tagName = tagName,
            title = title,
            releaseNotes = body,
            apkUrl = apkUrl,
            sha256 = sha256,
            fileSizeBytes = assetSize,
            isFromReleaseAsset = assetApkUrl != null
        )
    }

    fun parseUpdateManifest(json: String): AppUpdateInfo? {
        val root = MiniJson.parseObject(json) ?: return null
        val rawVersion = (root["versionName"] as? String)?.trim().orEmpty()
        val versionName = normalizeVersion(rawVersion)
        if (versionName.isEmpty()) return null

        val tagName = (root["tagName"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            ?: "v$versionName"
        val versionCode = (root["versionCode"] as? Number)?.toInt()
        val title = (root["title"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            ?: "FuelPulse $tagName"
        val notes = (root["releaseNotes"] as? String)?.trim().orEmpty()
        val apkUrl = (root["apkUrl"] as? String)?.trim()?.takeIf { isSafeHttpsUrl(it) }
            ?: fallbackApkUrlForTag(tagName)
        val rawSha = (root["sha256"] as? String)?.trim()?.lowercase()
        val sha256 = rawSha?.takeIf { it.matches(Regex("^[0-9a-f]{64}$")) }
        val fileSize = (root["fileSizeBytes"] as? Number)?.toLong()
        val isFromAsset = apkUrl.contains("/releases/download/", ignoreCase = true)

        return AppUpdateInfo(
            versionName = versionName,
            versionCode = versionCode,
            tagName = tagName,
            title = title,
            releaseNotes = notes,
            apkUrl = apkUrl,
            sha256 = sha256,
            fileSizeBytes = fileSize,
            isFromReleaseAsset = isFromAsset
        )
    }

    private val VERSION_CODE_REGEX = Regex(
        """versionCode[\s:=`*]+(\d+)""",
        RegexOption.IGNORE_CASE
    )

    private fun extractVersionCode(text: String): Int? {
        val match = VERSION_CODE_REGEX.find(text) ?: return null
        return match.groupValues[1].toIntOrNull()
    }

    fun cleanNotesForDisplay(notes: String, maxChars: Int = 600): String {
        if (notes.isBlank()) return ""
        val lines = notes.lineSequence()
            .map { it.trim() }
            .filterNot {
                it.startsWith(">") ||
                    it.startsWith("Built by **", ignoreCase = true) ||
                    it.contains("raw.githubusercontent.com", ignoreCase = true) ||
                    it.contains("SHA-256:", ignoreCase = true)
            }
            .map {
                it.replace(Regex("^#+\\s*"), "")
                    .replace("**", "")
                    .replace("`", "")
            }
            .filter { it.isNotEmpty() }
            .toList()
        val joined = lines.joinToString("\n")
        return if (joined.length > maxChars) joined.take(maxChars).trimEnd() + "…" else joined
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return "%.0f KB".format(kb)
        val mb = kb / 1024.0
        return "%.1f MB".format(mb)
    }
}

/**
 * Minimal pure-Kotlin JSON parser so update parsing works identically on Android
 * and JVM unit tests without extra dependencies or org.json test stubs.
 */
private class MiniJson(private val src: String) {
    private var i = 0

    companion object {
        fun parseObject(json: String): Map<String, Any?>? = runCatching {
            val parser = MiniJson(json)
            parser.skipWs()
            if (parser.peek() != '{') null else parser.readObject()
        }.getOrNull()
    }

    private fun peek(): Char? = if (i < src.length) src[i] else null

    private fun skipWs() {
        while (i < src.length && src[i].isWhitespace()) i++
    }

    private fun readValue(): Any? {
        skipWs()
        return when (peek()) {
            '{' -> readObject()
            '[' -> readArray()
            '"' -> readString()
            't' -> readLiteral("true", true)
            'f' -> readLiteral("false", false)
            'n' -> readLiteral("null", null)
            '-', in '0'..'9' -> readNumber()
            else -> throw IllegalArgumentException("Unexpected char at $i")
        }
    }

    private fun readObject(): Map<String, Any?> {
        val map = LinkedHashMap<String, Any?>()
        i++ // '{'
        skipWs()
        if (peek() == '}') {
            i++
            return map
        }
        while (i < src.length) {
            skipWs()
            val key = readString()
            skipWs()
            if (peek() != ':') throw IllegalArgumentException("Expected ':' at $i")
            i++
            map[key] = readValue()
            skipWs()
            when (peek()) {
                ',' -> i++
                '}' -> {
                    i++
                    return map
                }
                else -> throw IllegalArgumentException("Expected ',' or '}' at $i")
            }
        }
        throw IllegalArgumentException("Unterminated object")
    }

    private fun readArray(): List<Any?> {
        val list = ArrayList<Any?>()
        i++ // '['
        skipWs()
        if (peek() == ']') {
            i++
            return list
        }
        while (i < src.length) {
            list.add(readValue())
            skipWs()
            when (peek()) {
                ',' -> i++
                ']' -> {
                    i++
                    return list
                }
                else -> throw IllegalArgumentException("Expected ',' or ']' at $i")
            }
        }
        throw IllegalArgumentException("Unterminated array")
    }

    private fun readString(): String {
        if (peek() != '"') throw IllegalArgumentException("Expected '\"' at $i")
        i++
        val sb = StringBuilder()
        while (i < src.length) {
            val c = src[i++]
            when (c) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (i >= src.length) throw IllegalArgumentException("Unterminated escape")
                    when (val esc = src[i++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            val hex = src.substring(i, i + 4)
                            sb.append(hex.toInt(16).toChar())
                            i += 4
                        }
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(c)
            }
        }
        throw IllegalArgumentException("Unterminated string")
    }

    private fun readLiteral(expected: String, value: Any?): Any? {
        if (!src.startsWith(expected, i)) throw IllegalArgumentException("Expected $expected at $i")
        i += expected.length
        return value
    }

    private fun readNumber(): Number {
        val start = i
        if (peek() == '-') i++
        while (i < src.length && src[i].isDigit()) i++
        var isFloat = false
        if (peek() == '.') {
            isFloat = true
            i++
            while (i < src.length && src[i].isDigit()) i++
        }
        if (peek() == 'e' || peek() == 'E') {
            isFloat = true
            i++
            if (peek() == '+' || peek() == '-') i++
            while (i < src.length && src[i].isDigit()) i++
        }
        val token = src.substring(start, i)
        return if (isFloat) token.toDouble() else token.toLong()
    }
}
