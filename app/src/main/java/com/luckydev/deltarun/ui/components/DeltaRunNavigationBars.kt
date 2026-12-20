package com.luckydev.deltarun.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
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
import androidx.compose.ui.graphics.Brush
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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground,
            contentColor = colors.primaryText,
            shape = CircleShape,
            border = BorderStroke(
                1.dp,
                if (colors.isDark) ReferenceModalBorderDark else colors.hairline
            ),
            shadowElevation = if (colors.isDark) 0.dp else 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
            ) {
                val tabWidth = maxWidth / tabs.size
                val tabWidthPx = with(density) { tabWidth.toPx() }
                val activeBrush = if (colors.isDark) {
                    Brush.verticalGradient(listOf(ReferencePrimaryBtnTopDark, ReferencePrimaryBtnBottomDark))
                } else {
                    Brush.verticalGradient(listOf(colors.accent, colors.maroonSurface))
                }

                // Sliding full-height crimson active pill enclosing icon + label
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
                        .clip(CircleShape)
                        .background(activeBrush)
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val isSelected = currentRoute == tab.route
                        val isOnChildRoute = isSelected && activeRoute != tab.route
                        val contentTint by animateColorAsState(
                            targetValue = when {
                                isSelected -> Color.White
                                colors.isDark -> ReferenceBodyMutedDark.copy(alpha = 0.72f)
                                else -> colors.secondaryText
                            },
                            animationSpec = if (animationsEnabled) tween(180) else snap(),
                            label = "tab_tint_${tab.route}"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.06f else 0.96f,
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
                                .clip(CircleShape)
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
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    tint = contentTint,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer(
                                            scaleX = iconScale,
                                            scaleY = iconScale
                                        )
                                )
                                Text(
                                    text = tab.label.uppercase(),
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = contentTint,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        letterSpacing = 0.6.sp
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
            containerColor = if (colors.isDark) ReferenceModalFillDark else colors.glassFillElevated,
            contentColor = colors.primaryText,
            header = {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 10.dp)
                        .testTag("rail_brand_logo")
                ) {
                    ReferenceAppIconBadge(
                        size = 38.dp,
                        modifier = Modifier.testTag("deltarun_brand_mark_image")
                    )
                }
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
                            text = tab.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 0.5.sp
                            )
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = Color.White,
                        selectedTextColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                        indicatorColor = if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent,
                        unselectedIconColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
                        unselectedTextColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
                    ),
                    modifier = Modifier.testTag(tab.testTag)
                )
            }
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(if (colors.isDark) ReferenceModalBorderDark else colors.hairline)
        )
    }
}
