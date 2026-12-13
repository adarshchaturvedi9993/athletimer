package com.luckydev.athletimer.update

import com.luckydev.athletimer.BuildConfig

/**
 * GitHub Releases configuration for Athletimer's manual and daily update checks.
 *
 * Replace [GITHUB_OWNER] and [GITHUB_REPO] with your GitHub username/organization
 * and repository name before building a release APK.
 */
object UpdateConfig {
    // TODO: Replace with your GitHub username or organization (e.g., "adarshchaturvedi9993")
    const val GITHUB_OWNER = "TODO_GITHUB_OWNER"

    // TODO: Replace with your GitHub repository name (e.g., "athletimer")
    const val GITHUB_REPO = "TODO_GITHUB_REPO"

    const val REQUEST_TIMEOUT_MS = 10_000
    const val AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
    const val MAX_RELEASE_NOTES_LENGTH = 600

    fun isPlaceholderConfig(
        owner: String = GITHUB_OWNER,
        repo: String = GITHUB_REPO
    ): Boolean {
        val cleanOwner = owner.trim()
        val cleanRepo = repo.trim()
        return cleanOwner.isEmpty() ||
            cleanRepo.isEmpty() ||
            cleanOwner.contains("TODO", ignoreCase = true) ||
            cleanRepo.contains("TODO", ignoreCase = true) ||
            cleanOwner.contains("GITHUB_OWNER", ignoreCase = true) ||
            cleanRepo.contains("GITHUB_REPO", ignoreCase = true)
    }

    fun latestReleaseApiUrl(
        owner: String = GITHUB_OWNER,
        repo: String = GITHUB_REPO
    ): String = "https://api.github.com/repos/${owner.trim()}/${repo.trim()}/releases/latest"

    fun buildUserAgent(versionName: String = BuildConfig.VERSION_NAME): String =
        "Athletimer/$versionName (Android; +https://api.github.com)"
}
