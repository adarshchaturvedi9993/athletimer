package com.luckydev.athletimer.update

/**
 * Semantic Version parser and numeric comparator supporting:
 * - optional leading 'v' or 'V' (e.g., "v2.1.0", "2.10.0")
 * - arbitrary-length numeric core components (e.g., "2.1", "2.1.0", "2.10.0.1")
 * - optional pre-release identifiers (e.g., "-alpha.1", "-beta", "-rc1")
 * - optional build metadata ("+build.42", ignored per SemVer 2.0.0)
 */
data class SemanticVersion(
    val coreParts: List<Int>,
    val preReleaseParts: List<String> = emptyList(),
    val raw: String = ""
) : Comparable<SemanticVersion> {

    val isPreRelease: Boolean
        get() = preReleaseParts.isNotEmpty()

    override fun compareTo(other: SemanticVersion): Int {
        val maxLen = maxOf(coreParts.size, other.coreParts.size)
        for (i in 0 until maxLen) {
            val left = coreParts.getOrElse(i) { 0 }
            val right = other.coreParts.getOrElse(i) { 0 }
            if (left != right) return left.compareTo(right)
        }

        // Stable release > pre-release on equal core version
        if (preReleaseParts.isEmpty() && other.preReleaseParts.isEmpty()) return 0
        if (preReleaseParts.isEmpty()) return 1
        if (other.preReleaseParts.isEmpty()) return -1

        val preLen = minOf(preReleaseParts.size, other.preReleaseParts.size)
        for (i in 0 until preLen) {
            val left = preReleaseParts[i]
            val right = other.preReleaseParts[i]
            val leftNum = left.toIntOrNull()
            val rightNum = right.toIntOrNull()
            val cmp = when {
                leftNum != null && rightNum != null -> leftNum.compareTo(rightNum)
                leftNum != null -> -1 // Numeric identifiers always have lower precedence
                rightNum != null -> 1
                else -> left.compareTo(right, ignoreCase = true)
            }
            if (cmp != 0) return cmp
        }
        return preReleaseParts.size.compareTo(other.preReleaseParts.size)
    }

    fun normalizedLabel(): String {
        val base = coreParts.joinToString(".")
        return if (preReleaseParts.isEmpty()) {
            base
        } else {
            "$base-${preReleaseParts.joinToString(".")}"
        }
    }

    companion object {
        fun parse(versionString: String?): SemanticVersion? {
            if (versionString.isNullOrBlank()) return null
            var cleaned = versionString.trim()
            if (cleaned.startsWith("v", ignoreCase = true)) {
                cleaned = cleaned.substring(1).trimStart()
            }
            if (cleaned.isEmpty()) return null

            // Strip build metadata (+...)
            val withoutBuild = cleaned.substringBefore('+').trim()
            if (withoutBuild.isEmpty()) return null

            val hyphenIdx = withoutBuild.indexOf('-')
            val coreStr = if (hyphenIdx >= 0) withoutBuild.substring(0, hyphenIdx) else withoutBuild
            val preStr = if (hyphenIdx >= 0) withoutBuild.substring(hyphenIdx + 1) else ""

            if (coreStr.isBlank()) return null
            val coreTokens = coreStr.split('.')
            val parsedCore = ArrayList<Int>(coreTokens.size)
            for (token in coreTokens) {
                val trimmed = token.trim()
                if (trimmed.isEmpty() || !trimmed.all { it.isDigit() }) return null
                val number = trimmed.toIntOrNull() ?: return null
                parsedCore.add(number)
            }
            if (parsedCore.isEmpty()) return null

            val preParts = if (preStr.isBlank()) {
                emptyList()
            } else {
                val split = preStr.split('.').map { it.trim() }.filter { it.isNotEmpty() }
                if (split.isEmpty()) return null
                split
            }

            return SemanticVersion(
                coreParts = parsedCore,
                preReleaseParts = preParts,
                raw = versionString.trim()
            )
        }

        fun isNewer(candidateTag: String?, currentVersion: String?): Boolean {
            val candidate = parse(candidateTag) ?: return false
            val current = parse(currentVersion) ?: return false
            return candidate > current
        }
    }
}
