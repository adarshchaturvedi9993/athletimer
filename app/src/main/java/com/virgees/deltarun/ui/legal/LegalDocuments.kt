package com.virgees.deltarun.ui.legal

import androidx.annotation.StringRes
import com.virgees.deltarun.R
import com.virgees.deltarun.config.DistributionChannel

object LegalConfig {
    const val LEGAL_VERSION = 1
    const val LEGAL_LAST_UPDATED = "December 11, 2026"
    const val LEGAL_CONTACT_EMAIL = "info@deltarunapp.com"
    const val OFFICIAL_WEBSITE_DISPLAY = "deltarunapp.com"
    const val OFFICIAL_WEBSITE_URL = "https://deltarunapp.com"
    const val INSTAGRAM_HANDLE = "@deltarunapp"
    const val INSTAGRAM_URL = "https://www.instagram.com/deltarunapp/"
    const val X_HANDLE = "@deltarunapp"
    const val X_URL = "https://x.com/deltarunapp"

    fun shouldShowLegalConsent(
        acceptedVersion: Int,
        currentVersion: Int = LEGAL_VERSION
    ): Boolean = acceptedVersion < currentVersion
}

enum class LegalDocumentType(val route: String) {
    PRIVACY_POLICY("legal_privacy_policy"),
    TERMS_OF_USE("legal_terms_of_use"),
    HEALTH_DISCLAIMER("legal_health_disclaimer"),
    OPEN_SOURCE_LICENSES("legal_open_source_licenses");

    companion object {
        fun isLegalRoute(route: String?): Boolean = entries.any { it.route == route }
    }
}

data class LegalSectionBlock(
    @StringRes val headingRes: Int,
    @StringRes val bodyRes: Int,
    val formatContactEmail: Boolean = false
)

data class OpenSourceAttribution(
    @StringRes val nameRes: Int,
    @StringRes val licenseRes: Int,
    val url: String
)

data class LegalDocumentSpec(
    val type: LegalDocumentType,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val sections: List<LegalSectionBlock> = emptyList(),
    val attributions: List<OpenSourceAttribution> = emptyList()
)

object LegalCatalog {

    val privacyPolicy: LegalDocumentSpec
        get() = privacyPolicy()

    fun privacyPolicy(
        channel: DistributionChannel = DistributionChannel.fromBuildConfig()
    ): LegalDocumentSpec {
        val includeUpdateChecks = channel.supportsSelfUpdateCheck
        return LegalDocumentSpec(
            type = LegalDocumentType.PRIVACY_POLICY,
            titleRes = R.string.legal_privacy_title,
            subtitleRes = R.string.legal_privacy_subtitle,
            sections = listOf(
                LegalSectionBlock(
                    headingRes = R.string.legal_privacy_sec_data_heading,
                    bodyRes = R.string.legal_privacy_sec_data_body
                ),
                LegalSectionBlock(
                    headingRes = R.string.legal_privacy_sec_storage_heading,
                    bodyRes = R.string.legal_privacy_sec_storage_body
                ),
                LegalSectionBlock(
                    headingRes = R.string.legal_privacy_sec_permissions_heading,
                    bodyRes = if (includeUpdateChecks) {
                        R.string.legal_privacy_sec_permissions_body_github
                    } else {
                        R.string.legal_privacy_sec_permissions_body
                    }
                ),
                LegalSectionBlock(
                    headingRes = R.string.legal_privacy_sec_admob_heading,
                    bodyRes = R.string.legal_privacy_sec_admob_body
                ),
                LegalSectionBlock(
                    headingRes = R.string.legal_privacy_sec_maps_heading,
                    bodyRes = R.string.legal_privacy_sec_maps_body
                ),
                LegalSectionBlock(
                    headingRes = if (includeUpdateChecks) {
                        R.string.legal_privacy_sec_updates_heading
                    } else {
                        R.string.legal_privacy_sec_crash_reports_heading
                    },
                    bodyRes = if (includeUpdateChecks) {
                        R.string.legal_privacy_sec_updates_body
                    } else {
                        R.string.legal_privacy_sec_crash_reports_body
                    }
                ),
                LegalSectionBlock(
                    headingRes = R.string.legal_privacy_sec_delete_heading,
                    bodyRes = R.string.legal_privacy_sec_delete_body
                ),
                LegalSectionBlock(
                    headingRes = R.string.legal_privacy_sec_children_heading,
                    bodyRes = R.string.legal_privacy_sec_children_body
                ),
                LegalSectionBlock(
                    headingRes = R.string.legal_privacy_sec_contact_heading,
                    bodyRes = R.string.legal_privacy_sec_contact_body,
                    formatContactEmail = true
                )
            )
        )
    }

    val termsOfUse = LegalDocumentSpec(
        type = LegalDocumentType.TERMS_OF_USE,
        titleRes = R.string.legal_terms_title,
        subtitleRes = R.string.legal_terms_subtitle,
        sections = listOf(
            LegalSectionBlock(
                headingRes = R.string.legal_terms_sec_use_heading,
                bodyRes = R.string.legal_terms_sec_use_body
            ),
            LegalSectionBlock(
                headingRes = R.string.legal_terms_sec_warranty_heading,
                bodyRes = R.string.legal_terms_sec_warranty_body
            ),
            LegalSectionBlock(
                headingRes = R.string.legal_terms_sec_accuracy_heading,
                bodyRes = R.string.legal_terms_sec_accuracy_body
            ),
            LegalSectionBlock(
                headingRes = R.string.legal_terms_sec_liability_heading,
                bodyRes = R.string.legal_terms_sec_liability_body
            ),
            LegalSectionBlock(
                headingRes = R.string.legal_terms_sec_third_party_heading,
                bodyRes = R.string.legal_terms_sec_third_party_body
            )
        )
    )

    val healthDisclaimer = LegalDocumentSpec(
        type = LegalDocumentType.HEALTH_DISCLAIMER,
        titleRes = R.string.legal_health_title,
        subtitleRes = R.string.legal_health_subtitle,
        sections = listOf(
            LegalSectionBlock(
                headingRes = R.string.legal_health_sec_medical_heading,
                bodyRes = R.string.legal_health_sec_medical_body
            ),
            LegalSectionBlock(
                headingRes = R.string.legal_health_sec_doctor_heading,
                bodyRes = R.string.legal_health_sec_doctor_body
            ),
            LegalSectionBlock(
                headingRes = R.string.legal_health_sec_safety_heading,
                bodyRes = R.string.legal_health_sec_safety_body
            ),
            LegalSectionBlock(
                headingRes = R.string.legal_health_sec_responsible_heading,
                bodyRes = R.string.legal_health_sec_responsible_body
            )
        )
    )

    val openSourceLicenses = LegalDocumentSpec(
        type = LegalDocumentType.OPEN_SOURCE_LICENSES,
        titleRes = R.string.legal_licenses_title,
        subtitleRes = R.string.legal_licenses_subtitle,
        attributions = listOf(
            OpenSourceAttribution(
                nameRes = R.string.oss_maplibre_name,
                licenseRes = R.string.oss_maplibre_license,
                url = "https://github.com/maplibre/maplibre-native"
            ),
            OpenSourceAttribution(
                nameRes = R.string.oss_openfreemap_name,
                licenseRes = R.string.oss_openfreemap_license,
                url = "https://openfreemap.org"
            ),
            OpenSourceAttribution(
                nameRes = R.string.oss_openmaptiles_name,
                licenseRes = R.string.oss_openmaptiles_license,
                url = "https://openmaptiles.org"
            ),
            OpenSourceAttribution(
                nameRes = R.string.oss_osm_name,
                licenseRes = R.string.oss_osm_license,
                url = "https://www.openstreetmap.org/copyright"
            ),
            OpenSourceAttribution(
                nameRes = R.string.oss_androidx_compose_name,
                licenseRes = R.string.oss_apache_2_license,
                url = "https://developer.android.com/jetpack/compose"
            ),
            OpenSourceAttribution(
                nameRes = R.string.oss_kotlin_kotlinx_name,
                licenseRes = R.string.oss_apache_2_license,
                url = "https://github.com/JetBrains/kotlin"
            ),
            OpenSourceAttribution(
                nameRes = R.string.oss_room_name,
                licenseRes = R.string.oss_apache_2_license,
                url = "https://developer.android.com/jetpack/androidx/releases/room"
            ),
            OpenSourceAttribution(
                nameRes = R.string.oss_androidx_jetpack_name,
                licenseRes = R.string.oss_apache_2_license,
                url = "https://developer.android.com/jetpack/androidx/explorer"
            ),
            OpenSourceAttribution(
                nameRes = R.string.oss_play_services_location_name,
                licenseRes = R.string.oss_google_android_sdk_license,
                url = "https://developers.google.com/android/guides/overview"
            ),
            OpenSourceAttribution(
                nameRes = R.string.oss_admob_ump_name,
                licenseRes = R.string.oss_google_android_sdk_license,
                url = "https://developers.google.com/admob/android/sdk"
            ),
            OpenSourceAttribution(
                nameRes = R.string.oss_health_connect_name,
                licenseRes = R.string.oss_apache_2_license,
                url = "https://developer.android.com/health-and-fitness/guides/health-connect"
            ),
            OpenSourceAttribution(
                nameRes = R.string.oss_test_libs_name,
                licenseRes = R.string.oss_test_libs_license,
                url = "https://github.com/robolectric/robolectric"
            )
        )
    )

    val allDocuments: List<LegalDocumentSpec>
        get() = documentsFor()

    fun documentsFor(
        channel: DistributionChannel = DistributionChannel.fromBuildConfig()
    ): List<LegalDocumentSpec> = listOf(
        privacyPolicy(channel),
        termsOfUse,
        healthDisclaimer,
        openSourceLicenses
    )

    fun documentFor(
        type: LegalDocumentType,
        channel: DistributionChannel = DistributionChannel.fromBuildConfig()
    ): LegalDocumentSpec = when (type) {
        LegalDocumentType.PRIVACY_POLICY -> privacyPolicy(channel)
        LegalDocumentType.TERMS_OF_USE -> termsOfUse
        LegalDocumentType.HEALTH_DISCLAIMER -> healthDisclaimer
        LegalDocumentType.OPEN_SOURCE_LICENSES -> openSourceLicenses
    }
}
