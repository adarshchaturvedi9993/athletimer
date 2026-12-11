package com.luckydev.athletimer.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ui.navigation.ROUTE_HISTORY
import com.luckydev.athletimer.ui.navigation.ROUTE_HOME
import com.luckydev.athletimer.ui.navigation.ROUTE_SETTINGS
import com.luckydev.athletimer.ui.navigation.ROUTE_STATS
import com.luckydev.athletimer.ui.navigation.routeOrder
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import kotlin.math.abs
import kotlin.math.roundToInt

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val activeRotationDegrees: Float = 0f
)

@Composable
fun AthletimerBottomBar(
    currentRoute: String,
    animationsEnabled: Boolean,
    hapticEnabled: Boolean,
    onNavigate: (String) -> Unit
) {
    val colors = LocalAthletimerColors.current
    val view = LocalView.current
    val density = LocalDensity.current

    val tabs = listOf(
        BottomNavTab(
            route = ROUTE_HOME,
            label = stringResource(R.string.nav_home),
            selectedIcon = Icons.Filled.Timer,
            unselectedIcon = Icons.Outlined.Timer,
            testTag = "nav_home"
        ),
        BottomNavTab(
            route = ROUTE_STATS,
            label = stringResource(R.string.nav_stats),
            selectedIcon = Icons.Filled.BarChart,
            unselectedIcon = Icons.Outlined.BarChart,
            testTag = "nav_stats"
        ),
        BottomNavTab(
            route = ROUTE_HISTORY,
            label = stringResource(R.string.nav_history),
            selectedIcon = Icons.Filled.EmojiEvents,
            unselectedIcon = Icons.Outlined.EmojiEvents,
            testTag = "nav_history"
        ),
        BottomNavTab(
            route = ROUTE_SETTINGS,
            label = stringResource(R.string.nav_settings),
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            testTag = "nav_settings",
            activeRotationDegrees = 36f
        )
    )

    val selectedIndex = routeOrder(currentRoute).coerceIn(0, tabs.lastIndex)
    val indicatorFraction by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (animationsEnabled) {
            spring(dampingRatio = 0.72f, stiffness = 420f)
        } else {
            snap()
        },
        label = "nav_pill_fraction"
    )
    val travelStretch = if (animationsEnabled) {
        abs(indicatorFraction - selectedIndex.toFloat()).coerceIn(0f, 0.45f)
    } else {
        0f
    }

    Surface(
        color = colors.secondaryBackground,
        contentColor = colors.primaryText,
        tonalElevation = 0.dp
    ) {
        Column {
            HorizontalDivider(color = colors.divider, thickness = 1.dp)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .height(58.dp)
            ) {
                val tabWidth = maxWidth / tabs.size
                val tabWidthPx = with(density) { tabWidth.toPx() }
                val pillHorizontalInset = 4.dp

                // Gliding spring pill behind the active tab
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (indicatorFraction * tabWidthPx).roundToInt(),
                                y = 0
                            )
                        }
                        .width(tabWidth)
                        .fillMaxHeight()
                        .padding(horizontal = pillHorizontalInset, vertical = 2.dp)
                        .graphicsLayer {
                            scaleX = 1f + travelStretch * 0.30f
                            scaleY = 1f - travelStretch * 0.12f
                        }
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.accent)
                        .border(
                            border = BorderStroke(
                                1.dp,
                                colors.secondaryAccent.copy(alpha = 0.30f)
                            ),
                            shape = RoundedCornerShape(18.dp)
                        )
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val isSelected = currentRoute == tab.route
                        val activeContentColor = if (colors.isDark) colors.background else Color.White
                        val tintColor by animateColorAsState(
                            targetValue = if (isSelected) activeContentColor else colors.secondaryText,
                            animationSpec = if (animationsEnabled) tween(200) else snap(),
                            label = "tab_tint_${tab.route}"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.12f else 0.96f,
                            animationSpec = if (animationsEnabled) {
                                spring(dampingRatio = 0.6f, stiffness = 450f)
                            } else {
                                snap()
                            },
                            label = "tab_scale_${tab.route}"
                        )
                        val iconLift by animateDpAsState(
                            targetValue = if (isSelected) (-1).dp else 0.dp,
                            animationSpec = if (animationsEnabled) {
                                spring(dampingRatio = 0.65f, stiffness = 450f)
                            } else {
                                snap()
                            },
                            label = "tab_lift_${tab.route}"
                        )
                        val iconRotation by animateFloatAsState(
                            targetValue = if (isSelected) tab.activeRotationDegrees else 0f,
                            animationSpec = if (animationsEnabled) {
                                spring(dampingRatio = 0.68f, stiffness = 360f)
                            } else {
                                snap()
                            },
                            label = "tab_rot_${tab.route}"
                        )
                        val interactionSource = remember { MutableInteractionSource() }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(horizontal = pillHorizontalInset, vertical = 2.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(18.dp))
                                .semantics {
                                    selected = isSelected
                                    role = Role.Tab
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(bounded = true)
                                ) {
                                    if (!isSelected) {
                                        if (hapticEnabled) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                        onNavigate(tab.route)
                                    }
                                }
                                .testTag(tab.testTag),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    tint = tintColor,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .offset(y = iconLift)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                            rotationZ = iconRotation
                                        }
                                )
                                Text(
                                    text = tab.label,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = tintColor,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        letterSpacing = if (isSelected) 0.4.sp else 0.1.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AthletimerNavigationRail(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    val colors = LocalAthletimerColors.current
    val activeContentColor = if (colors.isDark) colors.background else Color.White
    val tabs = listOf(
        BottomNavTab(
            route = ROUTE_HOME,
            label = stringResource(R.string.nav_home),
            selectedIcon = Icons.Filled.Timer,
            unselectedIcon = Icons.Outlined.Timer,
            testTag = "rail_home"
        ),
        BottomNavTab(
            route = ROUTE_STATS,
            label = stringResource(R.string.nav_stats),
            selectedIcon = Icons.Filled.BarChart,
            unselectedIcon = Icons.Outlined.BarChart,
            testTag = "rail_stats"
        ),
        BottomNavTab(
            route = ROUTE_HISTORY,
            label = stringResource(R.string.nav_history),
            selectedIcon = Icons.Filled.EmojiEvents,
            unselectedIcon = Icons.Outlined.EmojiEvents,
            testTag = "rail_history"
        ),
        BottomNavTab(
            route = ROUTE_SETTINGS,
            label = stringResource(R.string.nav_settings),
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            testTag = "rail_settings"
        )
    )

    Row(modifier = Modifier.fillMaxHeight()) {
        NavigationRail(
            containerColor = colors.secondaryBackground,
            contentColor = colors.primaryText
        ) {
            tabs.forEach { tab ->
                val isSelected = currentRoute == tab.route
                NavigationRailItem(
                    selected = isSelected,
                    onClick = { onNavigate(tab.route) },
                    icon = {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = activeContentColor,
                        selectedTextColor = colors.primaryText,
                        indicatorColor = colors.accent,
                        unselectedIconColor = colors.secondaryText,
                        unselectedTextColor = colors.secondaryText
                    ),
                    modifier = Modifier.testTag(tab.testTag)
                )
            }
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(colors.divider)
        )
    }
}
