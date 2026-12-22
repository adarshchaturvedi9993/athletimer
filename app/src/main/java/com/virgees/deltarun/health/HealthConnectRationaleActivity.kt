package com.virgees.deltarun.health

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.virgees.deltarun.util.DeltaRunLog
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.ui.components.ReferenceAppIconBadge
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceCircularIconButton
import com.virgees.deltarun.ui.components.ReferenceEmeraldBgDark
import com.virgees.deltarun.ui.components.ReferenceEmeraldBright
import com.virgees.deltarun.ui.components.ReferenceIconBadge
import com.virgees.deltarun.ui.components.ReferenceModalCard
import com.virgees.deltarun.ui.components.ReferencePrimaryPillButton
import com.virgees.deltarun.ui.components.ReferenceRoseAccent
import com.virgees.deltarun.ui.components.ReferenceSecondaryPillButton
import com.virgees.deltarun.ui.legal.LegalDocumentType
import com.virgees.deltarun.ui.screens.LegalDocumentDialog
import com.virgees.deltarun.ui.theme.DeltaRunTheme
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.ui.theme.EmeraldReadBadge
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors

enum class HealthAccessKind {
    READ,
    WRITE
}

data class HealthPermissionExplanation(
    val permissionKey: String,
    val accessKind: HealthAccessKind,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int
)

data class HealthPermissionCategoryGroup(
    val id: String,
    val icon: ImageVector,
    @StringRes val categoryTitleRes: Int,
    @StringRes val categorySubtitleRes: Int,
    val items: List<HealthPermissionExplanation>
)

object HealthConnectDisclosureCatalog {
    val categories: List<HealthPermissionCategoryGroup> = listOf(
        HealthPermissionCategoryGroup(
            id = "workouts_routes",
            icon = Icons.Filled.Route,
            categoryTitleRes = R.string.hc_cat_workouts_title,
            categorySubtitleRes = R.string.hc_cat_workouts_desc,
            items = listOf(
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.READ_EXERCISE",
                    accessKind = HealthAccessKind.READ,
                    titleRes = R.string.hc_perm_read_exercise_title,
                    descriptionRes = R.string.hc_perm_read_exercise_desc
                ),
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.WRITE_EXERCISE",
                    accessKind = HealthAccessKind.WRITE,
                    titleRes = R.string.hc_perm_write_exercise_title,
                    descriptionRes = R.string.hc_perm_write_exercise_desc
                ),
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.WRITE_EXERCISE_ROUTE",
                    accessKind = HealthAccessKind.WRITE,
                    titleRes = R.string.hc_perm_write_exercise_route_title,
                    descriptionRes = R.string.hc_perm_write_exercise_route_desc
                )
            )
        ),
        HealthPermissionCategoryGroup(
            id = "steps_distance",
            icon = Icons.AutoMirrored.Filled.DirectionsRun,
            categoryTitleRes = R.string.hc_cat_steps_distance_title,
            categorySubtitleRes = R.string.hc_cat_steps_distance_desc,
            items = listOf(
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.READ_STEPS",
                    accessKind = HealthAccessKind.READ,
                    titleRes = R.string.hc_perm_read_steps_title,
                    descriptionRes = R.string.hc_perm_read_steps_desc
                ),
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.WRITE_STEPS",
                    accessKind = HealthAccessKind.WRITE,
                    titleRes = R.string.hc_perm_write_steps_title,
                    descriptionRes = R.string.hc_perm_write_steps_desc
                ),
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.READ_DISTANCE",
                    accessKind = HealthAccessKind.READ,
                    titleRes = R.string.hc_perm_read_distance_title,
                    descriptionRes = R.string.hc_perm_read_distance_desc
                ),
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.WRITE_DISTANCE",
                    accessKind = HealthAccessKind.WRITE,
                    titleRes = R.string.hc_perm_write_distance_title,
                    descriptionRes = R.string.hc_perm_write_distance_desc
                ),
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.READ_SPEED",
                    accessKind = HealthAccessKind.READ,
                    titleRes = R.string.hc_perm_read_speed_title,
                    descriptionRes = R.string.hc_perm_read_speed_desc
                ),
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.WRITE_SPEED",
                    accessKind = HealthAccessKind.WRITE,
                    titleRes = R.string.hc_perm_write_speed_title,
                    descriptionRes = R.string.hc_perm_write_speed_desc
                ),
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.READ_ELEVATION_GAINED",
                    accessKind = HealthAccessKind.READ,
                    titleRes = R.string.hc_perm_read_elevation_title,
                    descriptionRes = R.string.hc_perm_read_elevation_desc
                ),
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.WRITE_ELEVATION_GAINED",
                    accessKind = HealthAccessKind.WRITE,
                    titleRes = R.string.hc_perm_write_elevation_title,
                    descriptionRes = R.string.hc_perm_write_elevation_desc
                )
            )
        ),
        HealthPermissionCategoryGroup(
            id = "calories",
            icon = Icons.Filled.LocalFireDepartment,
            categoryTitleRes = R.string.hc_cat_calories_title,
            categorySubtitleRes = R.string.hc_cat_calories_desc,
            items = listOf(
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.READ_TOTAL_CALORIES_BURNED",
                    accessKind = HealthAccessKind.READ,
                    titleRes = R.string.hc_perm_read_total_calories_title,
                    descriptionRes = R.string.hc_perm_read_total_calories_desc
                ),
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.WRITE_TOTAL_CALORIES_BURNED",
                    accessKind = HealthAccessKind.WRITE,
                    titleRes = R.string.hc_perm_write_total_calories_title,
                    descriptionRes = R.string.hc_perm_write_total_calories_desc
                ),
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.READ_ACTIVE_CALORIES_BURNED",
                    accessKind = HealthAccessKind.READ,
                    titleRes = R.string.hc_perm_read_active_calories_title,
                    descriptionRes = R.string.hc_perm_read_active_calories_desc
                ),
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.WRITE_ACTIVE_CALORIES_BURNED",
                    accessKind = HealthAccessKind.WRITE,
                    titleRes = R.string.hc_perm_write_active_calories_title,
                    descriptionRes = R.string.hc_perm_write_active_calories_desc
                )
            )
        ),
        HealthPermissionCategoryGroup(
            id = "heart_vitals",
            icon = Icons.Filled.Favorite,
            categoryTitleRes = R.string.hc_cat_heart_title,
            categorySubtitleRes = R.string.hc_cat_heart_desc,
            items = listOf(
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.READ_HEART_RATE",
                    accessKind = HealthAccessKind.READ,
                    titleRes = R.string.hc_perm_read_heart_rate_title,
                    descriptionRes = R.string.hc_perm_read_heart_rate_desc
                ),
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.READ_RESTING_HEART_RATE",
                    accessKind = HealthAccessKind.READ,
                    titleRes = R.string.hc_perm_read_resting_hr_title,
                    descriptionRes = R.string.hc_perm_read_resting_hr_desc
                )
            )
        ),
        HealthPermissionCategoryGroup(
            id = "sleep",
            icon = Icons.Filled.Bedtime,
            categoryTitleRes = R.string.hc_cat_sleep_title,
            categorySubtitleRes = R.string.hc_cat_sleep_desc,
            items = listOf(
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.READ_SLEEP",
                    accessKind = HealthAccessKind.READ,
                    titleRes = R.string.hc_perm_read_sleep_title,
                    descriptionRes = R.string.hc_perm_read_sleep_desc
                )
            )
        ),
        HealthPermissionCategoryGroup(
            id = "body_hydration",
            icon = Icons.Filled.WaterDrop,
            categoryTitleRes = R.string.hc_cat_body_hydration_title,
            categorySubtitleRes = R.string.hc_cat_body_hydration_desc,
            items = listOf(
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.READ_HYDRATION",
                    accessKind = HealthAccessKind.READ,
                    titleRes = R.string.hc_perm_read_hydration_title,
                    descriptionRes = R.string.hc_perm_read_hydration_desc
                ),
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.WRITE_HYDRATION",
                    accessKind = HealthAccessKind.WRITE,
                    titleRes = R.string.hc_perm_write_hydration_title,
                    descriptionRes = R.string.hc_perm_write_hydration_desc
                ),
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.READ_WEIGHT",
                    accessKind = HealthAccessKind.READ,
                    titleRes = R.string.hc_perm_read_weight_title,
                    descriptionRes = R.string.hc_perm_read_weight_desc
                ),
                HealthPermissionExplanation(
                    permissionKey = "android.permission.health.WRITE_WEIGHT",
                    accessKind = HealthAccessKind.WRITE,
                    titleRes = R.string.hc_perm_write_weight_title,
                    descriptionRes = R.string.hc_perm_write_weight_desc
                )
            )
        )
    )
}

/**
 * Required Health Connect rationale & permission usage screen launched by Android System /
 * Health Connect when a user reviews DeltaRun's health data disclosures.
 */
class HealthConnectRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var overrideDark by rememberSaveable { mutableStateOf<Boolean?>(null) }
            DeltaRunTheme(darkTheme = overrideDark ?: androidx.compose.foundation.isSystemInDarkTheme()) {
                val colors = LocalDeltaRunColors.current
                HealthConnectRationaleScreen(
                    onToggleTheme = { overrideDark = !colors.isDark },
                    onOpenSettings = {
                        try {
                            com.virgees.deltarun.ads.suppressNextAppOpenFromContext(this)
                            startActivity(Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS"))
                        } catch (t: Throwable) {
                            DeltaRunLog.w("HealthConnectRationale", "Failed opening Health Connect settings", t)
                        }
                    },
                    onClose = { finish() }
                )
            }
        }
    }
}

@Composable
private fun HealthConnectRationaleScreen(
    onToggleTheme: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }
    val surfaceBg = if (colors.isDark) Color(0xFF14070B) else colors.background
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) com.virgees.deltarun.ui.components.ReferenceBodyMutedDark else colors.secondaryText

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("hc_rationale_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                com.virgees.deltarun.ui.components.ReferenceCircularIconButton(
                    icon = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onClose
                )
                Text(
                    text = stringResource(R.string.hc_on_device_title).uppercase(),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        color = titleColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        letterSpacing = 0.8.sp
                    ),
                    maxLines = 1
                )
            }
            ReferenceCircularIconButton(
                icon = Icons.Outlined.Contrast,
                contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                onClick = onToggleTheme
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Centered Hero Card with real circular app icon
            ReferenceModalCard(
                shape = RoundedCornerShape(26.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ReferenceAppIconBadge(size = 64.dp)
                    Text(
                        text = stringResource(R.string.hc_privacy_card_title).uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            color = titleColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            letterSpacing = 0.8.sp
                        ),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.hc_rationale_privacy_desc),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = mutedColor,
                            lineHeight = 21.sp
                        ),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val rwAccessColor = if (colors.isDark) ReferenceEmeraldBright else colors.success

            // Data Types Accessed card
            ReferenceModalCard(
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hc_privacy_data_types_header).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            color = mutedColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            fontSize = 12.sp
                        )
                    )
                    DataTypeAccessRow(
                        label = stringResource(R.string.hc_row_steps_distance),
                        accessText = stringResource(R.string.hc_access_read_write),
                        accessColor = rwAccessColor
                    )
                    DataTypeAccessRow(
                        label = stringResource(R.string.hc_row_heart_sleep),
                        accessText = stringResource(R.string.hc_access_read_only),
                        accessColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
                    )
                    DataTypeAccessRow(
                        label = stringResource(R.string.hc_row_hydration_weight),
                        accessText = stringResource(R.string.hc_access_read_write),
                        accessColor = rwAccessColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            TextButton(
                onClick = { showPrivacyPolicy = true },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("hc_rationale_privacy_policy_link")
            ) {
                Text(
                    text = stringResource(R.string.legal_read_privacy_policy),
                    color = mutedColor,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            com.virgees.deltarun.ui.components.ReferenceSecondaryPillButton(
                text = stringResource(R.string.hc_not_now_cta),
                onClick = onClose,
                modifier = Modifier
                    .weight(1f)
                    .testTag("hc_rationale_done_btn")
            )
            com.virgees.deltarun.ui.components.ReferencePrimaryPillButton(
                text = stringResource(R.string.hc_grant_access_cta),
                onClick = onOpenSettings,
                modifier = Modifier
                    .weight(1f)
                    .testTag("hc_rationale_open_settings_btn")
            )
        }
    }

    if (showPrivacyPolicy) {
        LegalDocumentDialog(
            docType = LegalDocumentType.PRIVACY_POLICY,
            onDismiss = { showPrivacyPolicy = false }
        )
    }
}

@Composable
private fun DataTypeAccessRow(
    label: String,
    accessText: String,
    accessColor: Color
) {
    val colors = LocalDeltaRunColors.current
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                color = titleColor,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 0.5.sp
            )
        )
        Text(
            text = accessText,
            style = MaterialTheme.typography.labelMedium.copy(
                color = accessColor,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 0.6.sp
            )
        )
    }
}

@Composable
private fun CategoryRationaleCard(
    category: HealthPermissionCategoryGroup
) {
    val colors = LocalDeltaRunColors.current
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                tint = if (colors.isDark) ReferenceRoseAccent else colors.accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(category.categoryTitleRes).uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = RobotoCondensedFontFamily,
                    color = titleColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.0.sp
                )
            )
        }
        Text(
            text = stringResource(category.categorySubtitleRes),
            style = MaterialTheme.typography.bodySmall.copy(color = mutedColor)
        )

        ReferenceModalCard(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hc_category_${category.id}")
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                category.items.forEachIndexed { index, item ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = colors.hairline,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                    PermissionExplanationRow(item = item)
                }
            }
        }
    }
}

@Composable
private fun PermissionExplanationRow(
    item: HealthPermissionExplanation
) {
    val colors = LocalDeltaRunColors.current
    val isRead = item.accessKind == HealthAccessKind.READ
    val badgeColor = if (isRead) {
        if (colors.isDark) ReferenceEmeraldBright else EmeraldReadBadge
    } else {
        if (colors.isDark) ReferenceRoseAccent else colors.accent
    }
    val badgeBg = if (isRead && colors.isDark) ReferenceEmeraldBgDark else badgeColor.copy(alpha = 0.14f)
    val badgeLabel = stringResource(if (isRead) R.string.hc_access_read else R.string.hc_access_write)
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(item.titleRes),
                style = MaterialTheme.typography.titleSmall.copy(
                    color = titleColor,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            Surface(
                color = badgeBg,
                shape = CircleShape,
                border = BorderStroke(0.75.dp, badgeColor.copy(alpha = 0.5f))
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.7.sp
                    ),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
        Text(
            text = stringResource(item.descriptionRes),
            style = MaterialTheme.typography.bodySmall.copy(
                color = mutedColor,
                lineHeight = 18.sp
            )
        )
    }
}

@Composable
private fun PrivacyGuaranteeCard(
    title: String,
    body: String
) {
    val colors = LocalDeltaRunColors.current
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    ReferenceModalCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            ReferenceIconBadge(size = 38.dp) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = if (colors.isDark) ReferenceRoseAccent else colors.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = titleColor,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = mutedColor,
                        lineHeight = 18.sp
                    )
                )
            }
        }
    }
}
