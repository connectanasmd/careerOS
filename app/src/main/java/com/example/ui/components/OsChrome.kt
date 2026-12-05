package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CareerModule
import com.example.data.OsToastEvent
import com.example.ui.theme.BrandAmbientBloom
import com.example.ui.theme.BrandGlowCream
import com.example.ui.theme.BrandGlowDeepOrange
import com.example.ui.theme.BrandGlowOrange
import com.example.ui.theme.BrandGlowPeach
import com.example.ui.theme.BrandGlowWhite
import com.example.ui.theme.BrandInnerBloom
import com.example.ui.theme.MuseoModernoFamily
import com.example.ui.theme.OsBorder
import com.example.ui.theme.OsCyan
import com.example.ui.theme.OsEmerald
import com.example.ui.theme.OsEmeraldDim
import com.example.ui.theme.OsRose
import com.example.ui.theme.OsRoseDim
import com.example.ui.theme.OsSilver
import com.example.ui.theme.OsSurfaceSolid
import com.example.ui.theme.OsTextMuted
import com.example.ui.theme.OsTextPrimary
import com.example.ui.theme.OsTextSecondary

@Composable
fun OsCard(
    modifier: Modifier = Modifier,
    borderColor: Color = OsBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    val isHighlighted = borderColor != OsBorder
    LiquidGlassCardBox(
        isActive = isHighlighted,
        isCompleted = false,
        cornerRadius = 20.dp,
        modifier = modifier,
        content = content
    )
}

@Composable
fun OsPillBadge(
    text: String,
    accentColor: Color = OsCyan,
    backgroundColor: Color = Color(0x9926160E),
    modifier: Modifier = Modifier
) {
    val animBg by animateColorAsState(targetValue = backgroundColor.copy(alpha = 0.78f), animationSpec = tween(240), label = "pillBg")
    val animFg by animateColorAsState(targetValue = accentColor, animationSpec = tween(240), label = "pillFg")
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = animBg,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.55f),
                    accentColor.copy(alpha = 0.45f),
                    Color.White.copy(alpha = 0.25f)
                )
            )
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = animFg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun OsSectionHeader(
    module: CareerModule,
    badgeText: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "STEP ${module.ordinal + 1} OF 7",
                style = MaterialTheme.typography.labelSmall,
                color = OsCyan
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = module.title,
                style = MaterialTheme.typography.headlineMedium,
                color = OsTextPrimary,
                modifier = Modifier.semantics { heading() }
            )
        }
        if (!badgeText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(10.dp))
            AnimatedContent(
                targetState = badgeText,
                transitionSpec = {
                    (scaleIn(initialScale = 0.88f) + fadeIn(tween(180))) togetherWith
                        (scaleOut(targetScale = 0.88f) + fadeOut(tween(140)))
                },
                label = "headerBadge"
            ) { badge ->
                OsPillBadge(
                    text = badge,
                    accentColor = OsSilver,
                    backgroundColor = Color(0x8A261811)
                )
            }
        }
    }
}

@Composable
fun OsErrorBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(14.dp),
        color = OsRoseDim.copy(alpha = 0.85f),
        border = BorderStroke(1.2.dp, OsRose.copy(alpha = 0.65f))
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = OsRose,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
fun OsToastBanner(
    toast: OsToastEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically(initialOffsetY = { -it }, animationSpec = tween(320, easing = SaasEaseOutExpo)) + fadeIn(tween(220)),
        exit = slideOutVertically(targetOffsetY = { -it }, animationSpec = tween(220)) + fadeOut(tween(180)),
        modifier = modifier
    ) {
        if (toast != null) {
            var timerStarted by remember(toast.id) { mutableStateOf(false) }
            LaunchedEffect(toast.id) { timerStarted = true }
            val countdownProgress by animateFloatAsState(
                targetValue = if (timerStarted) 0f else 1f,
                animationSpec = tween(durationMillis = 4400),
                label = "toastCountdown"
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag("os_sync_toast"),
                shape = RoundedCornerShape(18.dp),
                color = OsSurfaceSolid.copy(alpha = 0.94f),
                border = BorderStroke(
                    1.4.dp,
                    Brush.linearGradient(listOf(Color.White.copy(alpha = 0.7f), OsEmerald, Color(0xFFFB923C)))
                ),
                shadowElevation = 10.dp
            ) {
                Column {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(OsEmeraldDim),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = OsEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = toast.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = OsTextPrimary
                            )
                            Text(
                                text = toast.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = OsTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("os_toast_dismiss_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss notification",
                                tint = OsTextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    SaasChainReactionRow(
                        eventId = toast.id,
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 8.dp)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth(countdownProgress)
                            .height(2.5.dp)
                            .background(OsEmerald)
                    )
                }
            }
        }
    }
}

@Composable
fun VeloCareerBrandWordmark(
    fontSize: TextUnit = 20.sp,
    modifier: Modifier = Modifier
) {
    val wordmarkGradient = remember {
        Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to BrandGlowWhite,
                0.28f to BrandGlowWhite,
                0.48f to BrandGlowCream,
                0.68f to BrandGlowPeach,
                0.86f to BrandGlowOrange,
                1.0f to BrandGlowDeepOrange
            )
        )
    }
    val baseStyle = remember(fontSize) {
        TextStyle(
            fontFamily = MuseoModernoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            letterSpacing = (-0.5).sp
        )
    }

    Box(
        modifier = modifier.testTag("brand_wordmark"),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = "VeloCareer",
            maxLines = 1,
            softWrap = false,
            style = baseStyle.copy(
                color = BrandGlowPeach.copy(alpha = 0.28f),
                shadow = Shadow(
                    color = BrandAmbientBloom,
                    offset = Offset.Zero,
                    blurRadius = 28f
                )
            ),
            modifier = Modifier.clearAndSetSemantics {}
        )
        Text(
            text = "VeloCareer",
            maxLines = 1,
            softWrap = false,
            style = baseStyle.copy(
                color = BrandGlowCream.copy(alpha = 0.45f),
                shadow = Shadow(
                    color = BrandInnerBloom,
                    offset = Offset.Zero,
                    blurRadius = 11f
                )
            ),
            modifier = Modifier.clearAndSetSemantics {}
        )
        Text(
            text = "VeloCareer",
            maxLines = 1,
            softWrap = false,
            style = baseStyle.copy(brush = wordmarkGradient)
        )
    }
}
