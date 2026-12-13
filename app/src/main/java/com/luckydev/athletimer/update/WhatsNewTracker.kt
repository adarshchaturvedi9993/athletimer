package com.luckydev.athletimer.update

import android.content.Context
import com.luckydev.athletimer.BuildConfig
import com.luckydev.athletimer.R

data class WhatsNewDecision(
    val shouldShowDialog: Boolean,
    val versionCodeToPersist: Int?,
    val minVersionCodeExclusive: Int? = null
)

data class WhatsNewChangelogEntry(
    val versionCode: Int,
    val versionName: String,
    val highlights: List<String>
)

object WhatsNewTracker {

    fun evaluateOnLaunch(
        lastSeenVersionCode: Int,
        currentVersionCode: Int = BuildConfig.VERSION_CODE,
        hasPriorInstallEvidence: Boolean = false
    ): WhatsNewDecision {
        if (currentVersionCode <= 0) {
            return WhatsNewDecision(shouldShowDialog = false, versionCodeToPersist = null)
        }
        return when {
            lastSeenVersionCode <= 0 -> {
                WhatsNewDecision(
                    shouldShowDialog = hasPriorInstallEvidence,
                    versionCodeToPersist = currentVersionCode,
                    minVersionCodeExclusive = if (hasPriorInstallEvidence) {
                        (currentVersionCode - 1).coerceAtLeast(0)
                    } else {
                        null
                    }
                )
            }
            lastSeenVersionCode < currentVersionCode -> {
                WhatsNewDecision(
                    shouldShowDialog = true,
                    versionCodeToPersist = currentVersionCode,
                    minVersionCodeExclusive = lastSeenVersionCode
                )
            }
            else -> {
                WhatsNewDecision(shouldShowDialog = false, versionCodeToPersist = null)
            }
        }
    }

    fun loadChangelog(context: Context): List<WhatsNewChangelogEntry> {
        val rawText = runCatching {
            context.resources.openRawResource(R.raw.changelog).bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
        }.getOrNull().orEmpty()
        return parseChangelog(rawText)
    }

    fun parseChangelog(rawText: String): List<WhatsNewChangelogEntry> {
        if (rawText.isBlank()) return emptyList()
        val entries = mutableListOf<WhatsNewChangelogEntry>()
        var currentCode: Int? = null
        var currentName: String? = null
        var currentBullets = mutableListOf<String>()

        fun flushCurrent() {
            val code = currentCode
            val name = currentName
            if (code != null && !name.isNullOrBlank() && currentBullets.isNotEmpty()) {
                entries += WhatsNewChangelogEntry(
                    versionCode = code,
                    versionName = name,
                    highlights = currentBullets.toList()
                )
            }
            currentCode = null
            currentName = null
            currentBullets = mutableListOf()
        }

        rawText.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            when {
                line.isEmpty() -> Unit
                line.startsWith("##") -> {
                    flushCurrent()
                    val headerBody = line.removePrefix("##").trim()
                    val parts = headerBody.split("|", limit = 2)
                    if (parts.size == 2) {
                        val parsedCode = parts[0].trim().toIntOrNull()
                        val parsedName = parts[1].trim().removePrefix("v").removePrefix("V")
                        if (parsedCode != null && parsedName.isNotEmpty()) {
                            currentCode = parsedCode
                            currentName = parsedName
                        }
                    }
                }
                currentCode != null -> {
                    val bullet = line.removePrefix("-").removePrefix("*").removePrefix("•").trim()
                    if (bullet.isNotEmpty()) {
                        currentBullets += bullet
                    }
                }
            }
        }
        flushCurrent()
        return entries
    }

    fun entriesNewerThan(
        entries: List<WhatsNewChangelogEntry>,
        lastSeenVersionCode: Int,
        currentVersionCode: Int = BuildConfig.VERSION_CODE
    ): List<WhatsNewChangelogEntry> {
        val newer = entries.filter { entry ->
            entry.versionCode > lastSeenVersionCode && entry.versionCode <= currentVersionCode
        }
        if (newer.isNotEmpty()) return newer
        return entries.filter { it.versionCode == currentVersionCode }.ifEmpty { entries.take(1) }
    }
}
