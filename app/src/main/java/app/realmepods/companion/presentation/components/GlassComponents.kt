package app.realmepods.companion.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.NoiseControlOff
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.realmepods.companion.presentation.theme.LocalAccentColor
import app.realmepods.companion.presentation.theme.RealmeColors
import app.realmepods.companion.protocol.AncMode

/**
 * Rounded OLED dark glass card with subtle vertical sheen & crisp top rim highlight.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1A1A20), Color(0xFF121216))
                )
            )
            .border(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    listOf(RealmeColors.RimHighlight, RealmeColors.RimBorder, Color(0x0AFFFFFF))
                ),
                shape = shape
            )
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun GlassSectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = RealmeColors.TextSecondary,
        modifier = modifier.padding(start = 16.dp, top = 18.dp, bottom = 8.dp)
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF25252D), Color(0xFF141418))
                )
            )
            .border(
                width = 0.9.dp,
                brush = Brush.verticalGradient(
                    listOf(Color(0x45FFFFFF), Color(0x14FFFFFF))
                ),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = RealmeColors.TextPrimary,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
fun GlassTopBar(
    title: String,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
            size = 42.dp
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) trailing()
    }
}

@Composable
fun GlassRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        thickness = 0.6.dp,
        color = RealmeColors.Divider
    )
}

@Composable
fun GlassLinkRow(
    title: String,
    value: String? = null,
    subtitle: String? = null,
    onClick: () -> Unit,
    showChevron: Boolean = true,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) RealmeColors.TextPrimary else RealmeColors.TextTertiary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = RealmeColors.TextSecondary
                )
            }
        }
        if (!value.isNullOrBlank()) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = RealmeColors.TextSecondary
            )
        }
        if (showChevron) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = RealmeColors.TextTertiary,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

/** iOS / OnePods-style glowing pill toggle switch. */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    val accent = LocalAccentColor.current
    val haptic = LocalHapticFeedback.current
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color(0xFF28282E)
            checked -> accent
            else -> Color(0xFF393942)
        },
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "switchThumb"
    )
    Box(
        modifier = Modifier
            .width(50.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(26.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun GlassToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) RealmeColors.TextPrimary else RealmeColors.TextTertiary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        GlassSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
fun BatteryPillBar(
    level: Int,
    modifier: Modifier = Modifier,
    height: Dp = 5.dp,
    fillColor: Color? = null
) {
    val accent = LocalAccentColor.current
    val fraction by animateFloatAsState(
        targetValue = (level.coerceIn(0, 100) / 100f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "batteryBar"
    )
    val activeColor = fillColor ?: when {
        level in 1..20 -> RealmeColors.DangerRed
        else -> accent
    }
    Box(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .background(Color(0xFF2B2B33))
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(height)
                    .clip(CircleShape)
                    .background(activeColor)
            )
        }
    }
}

/**
 * Floating OnePods-style bottom listening-mode pill bar.
 * Shows Off · Ambient · Smart · ANC (adapting automatically to the connected realme model).
 */
@Composable
fun ListeningModeBottomBar(
    currentMode: AncMode,
    hasSmartAnc: Boolean,
    enabled: Boolean,
    onSelectMode: (AncMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val onAccent = if (accent == Color(0xFFFFC915)) Color(0xFF111111) else Color.White
    val haptic = LocalHapticFeedback.current

    val items = remember(hasSmartAnc) {
        buildList {
            add(Triple(AncMode.OFF, "Off", Icons.Rounded.Block))
            add(Triple(AncMode.TRANSPARENCY, "Ambient", Icons.Rounded.Hearing))
            if (hasSmartAnc) {
                add(Triple(AncMode.ANC_SMART, "Smart", Icons.Rounded.GraphicEq))
            }
            add(Triple(AncMode.ANC, "ANC", Icons.Rounded.SurroundSound))
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(36.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xE81C1C22), Color(0xF2121216))
                    )
                )
                .border(
                    width = 0.9.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color(0x38FFFFFF), Color(0x14FFFFFF))
                    ),
                    shape = RoundedCornerShape(36.dp)
                )
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for ((mode, label, icon) in items) {
                val isSelected = when (mode) {
                    AncMode.OFF -> currentMode == AncMode.OFF
                    AncMode.TRANSPARENCY -> currentMode == AncMode.TRANSPARENCY || currentMode == AncMode.VOICE
                    AncMode.ANC_SMART -> currentMode == AncMode.ANC_SMART
                    AncMode.ANC -> currentMode == AncMode.ANC ||
                        currentMode == AncMode.ANC_DEEP ||
                        currentMode == AncMode.ANC_MEDIUM ||
                        currentMode == AncMode.ANC_LIGHT
                    else -> currentMode == mode
                }

                val circleBg by animateColorAsState(
                    targetValue = if (isSelected && enabled) accent else Color.Transparent,
                    label = "pillBg"
                )
                val iconTint by animateColorAsState(
                    targetValue = when {
                        !enabled -> RealmeColors.TextTertiary
                        isSelected -> onAccent
                        else -> RealmeColors.TextPrimary
                    },
                    label = "pillTint"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(enabled = enabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectMode(mode)
                        }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(circleBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = iconTint,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = when {
                            !enabled -> RealmeColors.TextTertiary
                            isSelected -> RealmeColors.TextPrimary
                            else -> RealmeColors.TextSecondary
                        }
                    )
                }
            }
        }
    }
}
