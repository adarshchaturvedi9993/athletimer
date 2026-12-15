package com.luckydev.deltarun.config

import androidx.compose.runtime.staticCompositionLocalOf
import com.luckydev.deltarun.BuildConfig

enum class DistributionChannel(val id: String) {
    OPPO("oppo"),
    PLAY("play"),
    GITHUB("github");

    val supportsSelfUpdateCheck: Boolean
        get() = this == GITHUB

    companion object {
        fun fromBuildConfigValue(value: String?): DistributionChannel =
            when (value?.trim()?.lowercase()) {
                OPPO.id -> OPPO
                PLAY.id -> PLAY
                GITHUB.id -> GITHUB
                else -> throw IllegalArgumentException(
                    "Invalid distribution channel '$value'. Allowed values are: oppo, play, github."
                )
            }

        fun fromBuildConfig(): DistributionChannel =
            fromBuildConfigValue(BuildConfig.DISTRIBUTION)
    }
}

val LocalDistributionChannel = staticCompositionLocalOf<DistributionChannel> {
    DistributionChannel.fromBuildConfig()
}
