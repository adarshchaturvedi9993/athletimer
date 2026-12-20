package com.luckydev.deltarun.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.luckydev.deltarun.R
import com.luckydev.deltarun.config.DistributionChannel
import com.luckydev.deltarun.config.LocalDistributionChannel
import com.luckydev.deltarun.diagnostics.FeedbackComposer
import com.luckydev.deltarun.ui.components.DeltaRunAtmosphericCanvas
import com.luckydev.deltarun.ui.components.DeltaRunMark
import com.luckydev.deltarun.ui.components.GlassCard
import com.luckydev.deltarun.ui.legal.LegalCatalog
import com.luckydev.deltarun.ui.legal.LegalConfig
import com.luckydev.deltarun.ui.legal.LegalDocumentType
import com.luckydev.deltarun.ui.legal.OpenSourceAttribution
import com.luckydev.deltarun.ui.screens.settings.openExternalLink
import com.luckydev.deltarun.ui.theme.SoraFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import com.luckydev.deltarun.ui.components.ReferenceBodyMutedDark
import com.luckydev.deltarun.ui.components.ReferenceCircularIconButton
import com.luckydev.deltarun.ui.components.ReferenceInsetBorderDark
import com.luckydev.deltarun.ui.components.ReferenceInsetFillDark
import com.luckydev.deltarun.ui.components.ReferenceModalBorderDark
import com.luckydev.deltarun.ui.components.ReferenceModalFillDark
import com.luckydev.deltarun.ui.components.ReferencePrimaryBtnBorderDark
import com.luckydev.deltarun.ui.components.ReferencePrimaryBtnBottomDark
import com.luckydev.deltarun.ui.components.ReferencePrimaryBtnTopDark
import com.luckydev.deltarun.ui.theme.RobotoCondensedFontFamily
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun LegalDocumentScreen(
    docType: LegalDocumentType,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    distributionChannel: DistributionChannel = LocalDistributionChannel.current,
    onToggleTheme: (() -> Unit)? = null
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val spec = LegalCatalog.documentFor(docType, distributionChannel)
    val openErrorMessage = stringResource(R.string.connect_open_error)
    val contactEmail = stringResource(R.string.legal_contact_email)
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val sectionOffsets = remember { mutableStateMapOf<Int, Int>() }
    var activeChipIndex by remember { mutableIntStateOf(0) }

    val cardBg = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val cardBorder = if (colors.isDark) ReferenceModalBorderDark else colors.hairline
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText

    val jumpChips = remember(spec) {
        if (spec.sections.isNotEmpty()) {
            spec.sections.mapIndexed { idx, section ->
                idx to section.headingRes
            }
        } else {
            spec.attributions.mapIndexed { idx, attribution ->
                idx to attribution.nameRes
            }
        }
    }

    BackHandler(onBack = onBack)

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("legal_screen_${docType.name.lowercase()}"),
        contentAlignment = Alignment.TopCenter
    ) {
        DeltaRunAtmosphericCanvas()
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header: Circular Back + Bold Uppercase Title + Circular Theme Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ReferenceCircularIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.legal_back_desc),
                    onClick = onBack,
                    visualSize = 42.dp,
                    modifier = Modifier.testTag("legal_back_button")
                )
                Text(
                    text = stringResource(spec.titleRes).uppercase(Locale.US),
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        letterSpacing = 0.8.sp,
                        color = titleColor
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onToggleTheme != null) {
                    ReferenceCircularIconButton(
                        icon = Icons.Outlined.Contrast,
                        contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                        onClick = onToggleTheme,
                        visualSize = 42.dp
                    )
                }
            }

            // Subtitle + Last Updated pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(spec.subtitleRes),
                    style = MaterialTheme.typography.bodySmall.copy(color = mutedColor),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                Surface(
                    color = if (colors.isDark) ReferenceInsetFillDark else colors.accent.copy(alpha = 0.14f),
                    shape = CircleShape,
                    border = BorderStroke(
                        1.dp,
                        if (colors.isDark) ReferenceModalBorderDark else colors.accent.copy(alpha = 0.45f)
                    )
                ) {
                    Text(
                        text = stringResource(R.string.legal_last_updated_format, LegalConfig.LEGAL_LAST_UPDATED),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = mutedColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // JUMP TO SECTION label + horizontal pill chips
            if (jumpChips.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.legal_jump_to_section),
                        style = TextStyle(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            letterSpacing = 0.8.sp,
                            color = mutedColor
                        ),
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        jumpChips.forEach { (idx, headingRes) ->
                            val rawHeading = stringResource(headingRes).uppercase(Locale.US)
                            val shortLabel = if (rawHeading.length > 20) {
                                rawHeading.take(18).trimEnd() + "…"
                            } else {
                                rawHeading
                            }
                            val isSelected = activeChipIndex == idx
                            val chipBrush = if (isSelected) {
                                if (colors.isDark) {
                                    Brush.verticalGradient(listOf(ReferencePrimaryBtnTopDark, ReferencePrimaryBtnBottomDark))
                                } else {
                                    Brush.verticalGradient(listOf(colors.accent, colors.maroonSurface))
                                }
                            } else {
                                Brush.verticalGradient(listOf(cardBg, cardBg))
                            }
                            val chipBorder = if (isSelected) {
                                if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent
                            } else {
                                cardBorder
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, chipBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(chipBrush)
                                    .clickable {
                                        activeChipIndex = idx
                                        val targetY = sectionOffsets[idx] ?: 0
                                        scope.launch {
                                            scrollState.animateScrollTo((targetY - 24).coerceAtLeast(0))
                                        }
                                    }
                            ) {
                                Text(
                                    text = shortLabel,
                                    style = TextStyle(
                                        fontFamily = RobotoCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.6.sp,
                                        color = if (isSelected) Color.White else titleColor
                                    ),
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            spec.sections.forEachIndexed { idx, section ->
                val bodyText = if (section.formatContactEmail) {
                    stringResource(section.bodyRes, contactEmail)
                } else {
                    stringResource(section.bodyRes)
                }
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            sectionOffsets[idx] = coords.positionInParent().y.toInt()
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(section.headingRes).uppercase(Locale.US),
                            style = TextStyle(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                letterSpacing = 0.7.sp,
                                color = titleColor
                            )
                        )
                        Text(
                            text = bodyText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = mutedColor,
                                lineHeight = 21.sp
                            )
                        )
                        if (section.formatContactEmail) {
                            val privacySubject = stringResource(R.string.legal_privacy_email_subject)
                            val clipboardLabel = stringResource(R.string.feedback_clipboard_label)
                            val fallbackCopiedMsg = stringResource(R.string.feedback_no_email_app_copied)
                            val emailCopiedMsg = stringResource(R.string.legal_contact_copied_toast)
                            Surface(
                                color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Email,
                                        contentDescription = null,
                                        tint = if (colors.isDark) Color(0xFFF6ECE8) else colors.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = contactEmail,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = titleColor,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText(clipboardLabel, contactEmail))
                                            Toast.makeText(context, emailCopiedMsg, Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("legal_contact_copy_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = stringResource(R.string.legal_contact_copy_cta),
                                            tint = mutedColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            FeedbackComposer.sendFeedbackEmailOrCopy(
                                                context = context,
                                                recipientEmail = contactEmail,
                                                subject = privacySubject,
                                                body = "",
                                                clipboardLabel = clipboardLabel,
                                                copiedFallbackMessage = fallbackCopiedMsg
                                            )
                                        },
                                        shape = CircleShape,
                                        border = BorderStroke(
                                            1.dp,
                                            if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent.copy(alpha = 0.65f)
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("legal_contact_email_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.legal_contact_email_cta),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = if (colors.isDark) Color(0xFFF6ECE8) else colors.accent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            spec.attributions.forEachIndexed { idx, attribution ->
                OpenSourceAttributionCard(
                    attribution = attribution,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    titleColor = titleColor,
                    mutedColor = mutedColor,
                    onOpenLink = {
                        openExternalLink(
                            context = context,
                            url = attribution.url,
                            fallbackError = openErrorMessage
                        )
                    },
                    modifier = Modifier.onGloballyPositioned { coords ->
                        if (spec.sections.isEmpty()) {
                            sectionOffsets[idx] = coords.positionInParent().y.toInt()
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(72.dp))
        }

        // Floating bottom-right crimson ↑ TOP pill button
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent),
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(
                    if (colors.isDark) {
                        Brush.verticalGradient(listOf(ReferencePrimaryBtnTopDark, ReferencePrimaryBtnBottomDark))
                    } else {
                        Brush.verticalGradient(listOf(colors.accent, colors.maroonSurface))
                    }
                )
                .clickable {
                    activeChipIndex = 0
                    scope.launch { scrollState.animateScrollTo(0) }
                }
                .testTag("legal_scroll_top_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowUpward,
                    contentDescription = stringResource(R.string.scroll_to_top_desc),
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.action_top),
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 0.8.sp,
                        color = Color.White
                    )
                )
            }
        }
    }
}

@Composable
private fun OpenSourceAttributionCard(
    attribution: OpenSourceAttribution,
    cardBg: Color,
    cardBorder: Color,
    titleColor: Color,
    mutedColor: Color,
    onOpenLink: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = cardBg,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenLink)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(attribution.nameRes).uppercase(Locale.US),
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        letterSpacing = 0.7.sp,
                        color = titleColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = stringResource(attribution.nameRes),
                    tint = mutedColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = stringResource(attribution.licenseRes).uppercase(Locale.US),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = mutedColor,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                )
            )
            Text(
                text = attribution.url,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = mutedColor.copy(alpha = 0.9f),
                    textDecoration = TextDecoration.Underline
                )
            )
        }
    }
}

@Composable
fun LegalDocumentDialog(
    docType: LegalDocumentType,
    onDismiss: () -> Unit,
    distributionChannel: DistributionChannel = LocalDistributionChannel.current
) {
    val colors = LocalDeltaRunColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            LegalDocumentScreen(
                docType = docType,
                onBack = onDismiss,
                distributionChannel = distributionChannel
            )
        }
    }
}

@Composable
fun LegalOnboardingScreen(
    onContinue: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White

    BackHandler(enabled = true) {
        // Explicit acknowledgement required on first launch / legal version update
    }

    val agreementText = buildAnnotatedString {
        append(stringResource(R.string.legal_onboarding_prefix))
        append(" ")
        withLink(
            LinkAnnotation.Clickable(
                tag = "terms",
                styles = TextLinkStyles(
                    style = SpanStyle(
                        color = colors.accent,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline
                    )
                )
            ) {
                onOpenTerms()
            }
        ) {
            append(stringResource(R.string.legal_terms_title))
        }
        append(" ")
        append(stringResource(R.string.legal_onboarding_and))
        append(" ")
        withLink(
            LinkAnnotation.Clickable(
                tag = "privacy",
                styles = TextLinkStyles(
                    style = SpanStyle(
                        color = colors.accent,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline
                    )
                )
            ) {
                onOpenPrivacy()
            }
        ) {
            append(stringResource(R.string.legal_privacy_title))
        }
        append(".")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("legal_onboarding_screen"),
        contentAlignment = Alignment.Center
    ) {
        DeltaRunAtmosphericCanvas()
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            DeltaRunMark(
                accentColor = colors.accent,
                secondaryColor = colors.secondaryAccent,
                sweepDegrees = 280f,
                modifier = Modifier.size(84.dp)
            )

            Text(
                text = stringResource(R.string.legal_onboarding_title),
                style = TextStyle(
                    fontFamily = SoraFontFamily,
                    fontSize = 36.sp,
                    letterSpacing = 2.sp,
                    color = colors.primaryText
                ),
                textAlign = TextAlign.Center
            )

            GlassCard(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OnboardingCapabilityRow(
                        icon = Icons.Filled.Timer,
                        title = stringResource(R.string.legal_onboarding_feature_timing_title),
                        description = stringResource(R.string.legal_onboarding_feature_timing_desc)
                    )
                    OnboardingCapabilityRow(
                        icon = Icons.Filled.Route,
                        title = stringResource(R.string.legal_onboarding_feature_gps_title),
                        description = stringResource(R.string.legal_onboarding_feature_gps_desc)
                    )
                    OnboardingCapabilityRow(
                        icon = Icons.Filled.Lock,
                        title = stringResource(R.string.legal_onboarding_feature_private_title),
                        description = stringResource(R.string.legal_onboarding_feature_private_desc)
                    )
                }
            }

            GlassCard(
                shape = RoundedCornerShape(20.dp),
                elevated = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(28.dp)
                    )

                    Text(
                        text = agreementText,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = colors.primaryText,
                            lineHeight = 24.sp
                        ),
                        textAlign = TextAlign.Center
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenTerms,
                            border = BorderStroke(1.dp, colors.divider),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("legal_onboarding_terms_link")
                        ) {
                            Text(
                                text = stringResource(R.string.legal_terms_title),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = colors.accent,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenPrivacy,
                            border = BorderStroke(1.dp, colors.divider),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("legal_onboarding_privacy_link")
                        ) {
                            Text(
                                text = stringResource(R.string.legal_privacy_title),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = colors.accent,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = stringResource(
                            R.string.legal_last_updated_format,
                            LegalConfig.LEGAL_LAST_UPDATED
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText)
                    )
                }
            }

            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = primaryContentColor
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("legal_onboarding_continue_button")
            ) {
                Text(
                    text = stringResource(R.string.bg_perm_done),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun OnboardingCapabilityRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    val colors = LocalDeltaRunColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = colors.accent.copy(alpha = 0.12f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = colors.primaryText,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colors.secondaryText,
                    lineHeight = 17.sp
                )
            )
        }
    }
}
