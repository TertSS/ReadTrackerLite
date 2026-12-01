package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.LocalSmoothPhysics

/**
 * Compact icon button inside a subtle rounded box with >=48dp interactive hit target.
 */
@Composable
fun BoxedIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    testTag: String? = null,
) {
    val design = LocalAppDesign.current
    if (design.isNoAi) {
        EditorialIconButton(
            icon = icon,
            contentDescription = contentDescription,
            onClick = onClick,
            modifier = modifier,
            tint = tint,
            testTag = testTag,
        )
        return
    }
    val smoothPhysics = LocalSmoothPhysics.current
    val shape = RoundedCornerShape(design.smallRadius + 2.dp)
    val iconColor = tint ?: design.accent
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .let { if (testTag != null) it.testTag(testTag) else it },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .springPressScale(
                    interactionSource = interactionSource,
                    enabled = smoothPhysics,
                    pressedScale = 0.90f,
                )
                .clip(shape)
                .background(design.boxButtonColor)
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    role = Role.Button,
                    onClick = onClick,
                ),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconColor,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Shared top app bar supporting left/right actions, optional centered alignment,
 * and independent scaling for the Library header title.
 */
@Composable
fun AppHeaderBar(
    title: String,
    centered: Boolean,
    modifier: Modifier = Modifier,
    isLibraryHeader: Boolean = false,
    titleScale: Float = 1.0f,
    leading: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val design = LocalAppDesign.current
    if (design.isNoAi) {
        EditorialScreenTopBar(
            title = title,
            centered = centered,
            modifier = modifier,
            leading = leading,
            actions = actions,
        )
        return
    }
    val effectiveScale = if (isLibraryHeader) titleScale else 1.0f
    val barHeight = (48f * (1f + ((effectiveScale - 1f).coerceAtLeast(0f) * 0.45f))).dp
    val baseTitleSize = if (isLibraryHeader) 24f else 20f
    val titleSize = (baseTitleSize * effectiveScale).sp
    val titleWeight = if (isLibraryHeader) FontWeight.Black else FontWeight.ExtraBold

    Surface(
        color = design.backgroundColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(barHeight)
                .padding(
                    start = if (leading != null) 10.dp else 16.dp,
                    end = if (actions != null) 10.dp else 16.dp,
                ),
        ) {
            if (centered) {
                if (leading != null) {
                    Box(modifier = Modifier.align(Alignment.CenterStart)) {
                        leading()
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = titleSize,
                        lineHeight = (baseTitleSize * effectiveScale * 1.15f).sp,
                        fontWeight = titleWeight,
                        letterSpacing = (-0.4).sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = design.foregroundColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = if (isLibraryHeader) 84.dp else 48.dp),
                )
                if (actions != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((-4).dp),
                        modifier = Modifier.align(Alignment.CenterEnd),
                        content = actions,
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                        .align(Alignment.CenterStart),
                ) {
                    if (leading != null) {
                        leading()
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = titleSize,
                            lineHeight = (baseTitleSize * effectiveScale * 1.15f).sp,
                            fontWeight = titleWeight,
                            letterSpacing = (-0.4).sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        color = design.foregroundColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (actions != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((-4).dp),
                            content = actions,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Shared styled container respecting cardRadius and AMOLED subtle hairline border.
 */
@Composable
fun StyledCardContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val design = LocalAppDesign.current
    if (design.isNoAi) {
        EditorialHairlineCard(modifier = modifier, content = content)
        return
    }
    val shape = RoundedCornerShape(design.cardRadius)
    val base = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(design.cardColor)
    val bordered = if (design.borderWidth > 0.dp) {
        base.border(design.borderWidth, design.dividerColor, shape)
    } else {
        base
    }
    Box(modifier = bordered) {
        content()
    }
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 8.dp,
) {
    val design = LocalAppDesign.current
    if (design.isNoAi) {
        EditorialSectionLabel(
            text = text,
            modifier = modifier,
            bottomPadding = bottomPadding,
        )
        return
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            letterSpacing = 0.2.sp,
        ),
        color = design.mutedTextColor,
        modifier = modifier.padding(bottom = bottomPadding),
    )
}
