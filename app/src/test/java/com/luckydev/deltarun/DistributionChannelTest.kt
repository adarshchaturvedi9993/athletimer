package com.luckydev.deltarun

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.luckydev.deltarun.config.DistributionChannel
import com.luckydev.deltarun.di.AppContainer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DistributionChannelTest {

    @Test
    fun `build config resolves configured distribution channel cleanly`() {
        assertTrue(
            "Unexpected BuildConfig.DISTRIBUTION: ${BuildConfig.DISTRIBUTION}",
            BuildConfig.DISTRIBUTION in setOf("oppo", "play", "github")
        )
        val resolved = DistributionChannel.fromBuildConfig()
        assertEquals(BuildConfig.DISTRIBUTION, resolved.id)
        if (resolved != DistributionChannel.GITHUB) {
            assertFalse(resolved.supportsSelfUpdateCheck)
        }
    }

    @Test
    fun `maps distribution strings to enum values and rejects unknown values`() {
        assertEquals(DistributionChannel.OPPO, DistributionChannel.fromBuildConfigValue("oppo"))
        assertEquals(DistributionChannel.PLAY, DistributionChannel.fromBuildConfigValue("play"))
        assertEquals(DistributionChannel.GITHUB, DistributionChannel.fromBuildConfigValue("github"))
        assertEquals(DistributionChannel.PLAY, DistributionChannel.fromBuildConfigValue("  PLAY "))

        assertThrows(IllegalArgumentException::class.java) {
            DistributionChannel.fromBuildConfigValue("amazon")
        }
        assertThrows(IllegalArgumentException::class.java) {
            DistributionChannel.fromBuildConfigValue("")
        }
        assertThrows(IllegalArgumentException::class.java) {
            DistributionChannel.fromBuildConfigValue(null)
        }
    }

    @Test
    fun `supportsSelfUpdateCheck is true only for github`() {
        assertFalse(DistributionChannel.OPPO.supportsSelfUpdateCheck)
        assertFalse(DistributionChannel.PLAY.supportsSelfUpdateCheck)
        assertTrue(DistributionChannel.GITHUB.supportsSelfUpdateCheck)

        val selfUpdateChannels = DistributionChannel.entries.filter { it.supportsSelfUpdateCheck }
        assertEquals(listOf(DistributionChannel.GITHUB), selfUpdateChannels)
    }

    @Test
    fun `app container uses build config distribution by default and allows test injection`() {
        val app = ApplicationProvider.getApplicationContext<Application>()

        val defaultContainer = AppContainer(application = app)
        try {
            assertEquals(DistributionChannel.fromBuildConfig(), defaultContainer.distributionChannel)
            assertFalse(defaultContainer.distributionChannel.supportsSelfUpdateCheck)
        } finally {
            defaultContainer.release()
        }

        val playContainer = AppContainer(
            application = app,
            distributionChannel = DistributionChannel.PLAY
        )
        try {
            assertEquals(DistributionChannel.PLAY, playContainer.distributionChannel)
            assertFalse(playContainer.distributionChannel.supportsSelfUpdateCheck)
        } finally {
            playContainer.release()
        }

        val githubContainer = AppContainer(
            application = app,
            distributionChannel = DistributionChannel.GITHUB
        )
        try {
            assertEquals(DistributionChannel.GITHUB, githubContainer.distributionChannel)
            assertTrue(githubContainer.distributionChannel.supportsSelfUpdateCheck)
        } finally {
            githubContainer.release()
        }
    }
}
