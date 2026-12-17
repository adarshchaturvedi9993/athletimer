package com.luckydev.deltarun.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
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
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ui.navigation.ROUTE_HISTORY
import com.luckydev.deltarun.ui.navigation.ROUTE_HOME
import com.luckydev.deltarun.ui.navigation.ROUTE_SETTINGS
import com.luckydev.deltarun.ui.navigation.ROUTE_STATS
import com.luckydev.deltarun.ui.navigation.routeOrder
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import kotlin.math.roundToInt

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun DeltaRunBottomBar(
    currentRoute: String,
    animationsEnabled: Boolean,
    hapticEnabled: Boolean,
    onNavigate: (String) -> Unit,
    activeRoute: String = currentRoute
) {
    val colors = LocalDeltaRunColors.current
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
            testTag = "nav_settings"
        )
    )

    val selectedIndex = routeOrder(currentRoute).coerceIn(0, tabs.lastIndex)
    val indicatorFraction by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (animationsEnabled) {
            spring(dampingRatio = 0.86f, stiffness = 500f)
        } else {
            snap()
        },
        label = "nav_pill_fraction"
    )

    Surface(
        color = colors.glassFillElevated,
        contentColor = colors.primaryText,
        shadowElevation = if (colors.isDark) 0.dp else 8.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(
                        colors.glassSheen,
                        androidx.compose.ui.graphics.Color.Transparent
                    )
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            colors = listOf(
                                colors.glassRimBottom,
                                colors.glassRimTop,
                                colors.glassRimBottom
                            )
                        )
                    )
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .height(60.dp)
            ) {
                val tabWidth = maxWidth / tabs.size
                val tabWidthPx = with(density) { tabWidth.toPx() }
                val capsuleWidth = 58.dp
                val capsuleWidthPx = with(density) { capsuleWidth.toPx() }
                val capsuleOffsetX = ((tabWidthPx - capsuleWidthPx) / 2f).coerceAtLeast(0f)

                // Luminous liquid-glass active capsule that glides smoothly behind the active icon
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (indicatorFraction * tabWidthPx + capsuleOffsetX).roundToInt(),
                                y = with(density) { 4.dp.roundToPx() }
                            )
                        }
                        .width(capsuleWidth)
                        .height(31.dp)
                        .clip(CircleShape)
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(
                                    colors.accent,
                                    if (colors.isDark) colors.accent.copy(alpha = 0.86f) else colors.brandAccent
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val isSelected = currentRoute == tab.route
                        val isOnChildRoute = isSelected && activeRoute != tab.route
                        val iconTint by animateColorAsState(
                            targetValue = if (isSelected) colors.onAccent else colors.secondaryText,
                            animationSpec = if (animationsEnabled) tween(180) else snap(),
                            label = "tab_icon_tint_${tab.route}"
                        )
                        val labelTint by animateColorAsState(
                            targetValue = if (isSelected) colors.primaryText else colors.secondaryText,
                            animationSpec = if (animationsEnabled) tween(180) else snap(),
                            label = "tab_label_tint_${tab.route}"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.08f else 0.96f,
                            animationSpec = if (animationsEnabled) {
                                spring(dampingRatio = 0.72f, stiffness = 550f)
                            } else {
                                snap()
                            },
                            label = "tab_icon_scale_${tab.route}"
                        )
                        val interactionSource = remember { MutableInteractionSource() }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .semantics {
                                    selected = isSelected
                                    role = Role.Tab
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(bounded = true)
                                ) {
                                    if (!isSelected || isOnChildRoute) {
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
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(56.dp)
                                        .height(30.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        tint = iconTint,
                                        modifier = Modifier
                                            .size(21.dp)
                                            .graphicsLayer(
                                                scaleX = iconScale,
                                                scaleY = iconScale
                                            )
                                    )
                                }
                                Text(
                                    text = tab.label,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = labelTint,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        letterSpacing = 0.2.sp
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
fun DeltaRunNavigationRail(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    activeRoute: String = currentRoute,
    hapticEnabled: Boolean = false
) {
    val colors = LocalDeltaRunColors.current
    val view = LocalView.current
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
            containerColor = colors.glassFillElevated,
            contentColor = colors.primaryText,
            header = {
                DeltaRunMark(
                    accentColor = colors.accent,
                    secondaryColor = colors.secondaryAccent,
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 10.dp)
                        .size(38.dp)
                        .testTag("rail_brand_logo")
                )
            }
        ) {
            tabs.forEach { tab ->
                val isSelected = currentRoute == tab.route
                val isOnChildRoute = isSelected && activeRoute != tab.route
                NavigationRailItem(
                    selected = isSelected,
                    onClick = {
                        if (!isSelected || isOnChildRoute) {
                            if (hapticEnabled) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            onNavigate(tab.route)
                        }
                    },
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
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                letterSpacing = 0.2.sp
                            )
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = colors.onAccent,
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
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            colors.glassRimTop,
                            colors.glassRimBottom
                        )
                    )
                )
        )
    }
}
