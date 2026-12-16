package com.luckydev.deltarun.health

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.luckydev.deltarun.util.DeltaRunLog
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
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
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ui.legal.LegalDocumentType
import com.luckydev.deltarun.ui.screens.LegalDocumentDialog
import com.luckydev.deltarun.ui.theme.DeltaRunTheme
import com.luckydev.deltarun.ui.theme.BebasNeueFontFamily
import com.luckydev.deltarun.ui.theme.EmeraldReadBadge
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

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
            DeltaRunTheme {
                HealthConnectRationaleScreen(
                    onOpenSettings = {
                        try {
                            com.luckydev.deltarun.ads.suppressNextAppOpenFromContext(this)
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
    onOpenSettings: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("hc_rationale_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = stringResource(R.string.hc_rationale_title),
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 28.sp,
                        letterSpacing = 1.4.sp,
                        color = colors.primaryText
                    )
                )
            }

            Text(
                text = stringResource(R.string.hc_rationale_subtitle),
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
            )

            HealthConnectDisclosureCatalog.categories.forEach { category ->
                CategoryRationaleCard(category = category)
            }

            PrivacyGuaranteeCard(
                title = stringResource(R.string.hc_rationale_privacy_title),
                body = stringResource(R.string.hc_rationale_privacy_desc)
            )

            TextButton(
                onClick = { showPrivacyPolicy = true },
                modifier = Modifier
                    .align(Alignment.Start)
                    .minimumInteractiveComponentSize()
                    .testTag("hc_rationale_privacy_policy_link")
            ) {
                Text(
                    text = stringResource(R.string.legal_read_privacy_policy),
                    color = colors.accent,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onOpenSettings,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = primaryContentColor
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("hc_rationale_open_settings_btn")
            ) {
                Text(
                    text = stringResource(R.string.hc_open_settings_cta),
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onClose,
                border = BorderStroke(1.dp, colors.divider),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("hc_rationale_done_btn")
            ) {
                Text(
                    text = stringResource(R.string.bg_perm_done),
                    color = colors.primaryText,
                    fontWeight = FontWeight.SemiBold
                )
            }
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
private fun CategoryRationaleCard(
    category: HealthPermissionCategoryGroup
) {
    val colors = LocalDeltaRunColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(category.categoryTitleRes),
                style = MaterialTheme.typography.labelLarge.copy(
                    color = colors.secondaryAccent,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
            )
        }
        Text(
            text = stringResource(category.categorySubtitleRes),
            style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
        )

        Surface(
            color = colors.cardBackground,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, colors.divider),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hc_category_${category.id}")
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                category.items.forEachIndexed { index, item ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = colors.divider,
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
    val badgeColor = if (isRead) EmeraldReadBadge else colors.accent
    val badgeLabel = stringResource(if (isRead) R.string.hc_access_read else R.string.hc_access_write)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(item.titleRes),
                style = MaterialTheme.typography.titleSmall.copy(
                    color = colors.primaryText,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            Surface(
                color = badgeColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.7.sp
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        Text(
            text = stringResource(item.descriptionRes),
            style = MaterialTheme.typography.bodySmall.copy(
                color = colors.secondaryText,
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
    Surface(
        color = colors.cardBackground,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.divider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(22.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = colors.secondaryText,
                        lineHeight = 18.sp
                    )
                )
            }
        }
    }
}
