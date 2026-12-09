package com.example.health

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AthletimerTheme
import com.example.ui.theme.BebasNeueFontFamily
import com.example.ui.theme.LocalAthletimerColors

/**
 * Required Health Connect rationale & permission usage screen launched by Android System /
 * Health Connect when a user reviews Athletimer's health data disclosures.
 */
class HealthConnectRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AthletimerTheme {
                HealthConnectRationaleScreen(
                    onOpenSettings = {
                        try {
                            startActivity(Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS"))
                        } catch (_: Throwable) {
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
    val colors = LocalAthletimerColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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

            RationaleCard(
                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                title = stringResource(R.string.hc_rationale_workout_title),
                body = stringResource(R.string.hc_rationale_workout_desc)
            )
            RationaleCard(
                icon = Icons.Filled.Route,
                title = stringResource(R.string.hc_rationale_route_title),
                body = stringResource(R.string.hc_rationale_route_desc)
            )
            RationaleCard(
                icon = Icons.Filled.Speed,
                title = stringResource(R.string.hc_rationale_metrics_title),
                body = stringResource(R.string.hc_rationale_metrics_desc)
            )
            RationaleCard(
                icon = Icons.Filled.Favorite,
                title = stringResource(R.string.hc_rationale_wellness_title),
                body = stringResource(R.string.hc_rationale_wellness_desc)
            )
            RationaleCard(
                icon = Icons.Filled.Lock,
                title = stringResource(R.string.hc_rationale_privacy_title),
                body = stringResource(R.string.hc_rationale_privacy_desc)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = onOpenSettings,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = primaryContentColor
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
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
                    .height(48.dp)
            ) {
                Text(
                    text = stringResource(R.string.bg_perm_done),
                    color = colors.primaryText,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun RationaleCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    val colors = LocalAthletimerColors.current
    Surface(
        color = colors.cardBackground,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.divider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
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
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                )
            }
        }
    }
}
