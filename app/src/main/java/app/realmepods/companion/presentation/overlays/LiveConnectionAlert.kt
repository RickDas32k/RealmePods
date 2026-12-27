package app.realmepods.companion.presentation.overlays

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.realmepods.companion.data.BudsUiState
import app.realmepods.companion.presentation.components.BatteryPillBar
import app.realmepods.companion.presentation.components.ChargingCaseArt
import app.realmepods.companion.presentation.components.LeftEarbudArt
import app.realmepods.companion.presentation.components.RightEarbudArt
import app.realmepods.companion.presentation.theme.LocalAccentColor
import app.realmepods.companion.presentation.theme.RealmeColors
import app.realmepods.companion.protocol.AncMode

/**
 * Floating OnePods-style Live Connection Alert capsule.
 * Compact pill expands on tap to show 3 glowing battery bars and inline ANC buttons;
 * swipe up to collapse or dismiss.
 */
@Composable
fun LiveConnectionAlert(
    visible: Boolean,
    expanded: Boolean,
    state: BudsUiState,
    onToggleExpanded: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSelectAncMode: (AncMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val onAccent = if (accent == Color(0xFFFFC915)) Color(0xFF111111) else Color.White

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { -it },
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        ) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(expanded) {
                    detectVerticalDragGestures { _, dragAmount ->
                        if (dragAmount < -14f) {
                            if (expanded) onToggleExpanded(false) else onDismiss()
                        } else if (dragAmount > 14f && !expanded) {
                            onToggleExpanded(true)
                        }
                    }
                },
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = expanded,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "alertExpand"
            ) { isExpanded ->
                if (!isExpanded) {
                    // Compact notch capsule
                    Row(
                        modifier = Modifier
                            .shadow(16.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Color(0xF5111115))
                            .border(0.9.dp, Color(0x2EFFFFFF), CircleShape)
                            .clickable { onToggleExpanded(true) }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LeftEarbudArt(modifier = Modifier.size(20.dp))
                        RightEarbudArt(modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = state.deviceName,
                            color = RealmeColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.width(10.dp))
                        val pct = if (state.leftBattery.isKnown) "${state.leftBattery.level}%" else "—"
                        Text(
                            text = pct,
                            color = accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    // Expanded glass alert card (OnePods popup.png parity)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(24.dp, RoundedCornerShape(28.dp))
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xF51A1A20), Color(0xFA0E0E12))
                                )
                            )
                            .border(
                                1.dp,
                                Brush.verticalGradient(listOf(Color(0x3DFFFFFF), Color(0x14FFFFFF))),
                                RoundedCornerShape(28.dp)
                            )
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF282B34)),
                                contentAlignment = Alignment.Center
                            ) {
                                Row {
                                    LeftEarbudArt(modifier = Modifier.size(22.dp))
                                    RightEarbudArt(modifier = Modifier.size(22.dp))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.deviceName,
                                    color = RealmeColors.TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (state.isConnectedOrDemo) "Connected · ${state.listeningHeadline}" else "Preview mode",
                                    color = RealmeColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = RealmeColors.TextSecondary, modifier = Modifier.size(18.dp))
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // 3 Glowing Battery Bars
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MiniBatteryBar("Left", state.leftBattery.level, state.leftBattery.charging, Modifier.weight(1f))
                            MiniBatteryBar("Right", state.rightBattery.level, state.rightBattery.charging, Modifier.weight(1f))
                            MiniBatteryBar("Case", state.caseBattery.level, state.caseBattery.charging, Modifier.weight(1f))
                        }

                        if (state.modelProfile.hasAnc) {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                val quickModes = buildList {
                                    add(AncMode.OFF to Icons.Rounded.Block)
                                    add(AncMode.TRANSPARENCY to Icons.Rounded.Hearing)
                                    if (state.modelProfile.hasSmartAnc) add(AncMode.ANC_SMART to Icons.Rounded.GraphicEq)
                                    add(AncMode.ANC to Icons.Rounded.SurroundSound)
                                }
                                quickModes.forEach { (mode, icon) ->
                                    val selected = when (mode) {
                                        AncMode.ANC -> state.currentAncMode.isAncLevel || state.currentAncMode == AncMode.ANC
                                        else -> state.currentAncMode == mode
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) accent else Color(0xFF26262F))
                                            .clickable { onSelectAncMode(mode) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = mode.label,
                                            tint = if (selected) onAccent else RealmeColors.TextPrimary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniBatteryBar(
    label: String,
    level: Int,
    charging: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 11.sp, color = RealmeColors.TextSecondary, modifier = Modifier.weight(1f))
            if (charging) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = RealmeColors.ChargingAmber, modifier = Modifier.size(12.dp))
            }
            Text(
                text = if (level in 1..100) "$level%" else "—",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = RealmeColors.TextPrimary
            )
        }
        Spacer(Modifier.height(4.dp))
        BatteryPillBar(level = level, height = 5.dp, modifier = Modifier.fillMaxWidth())
    }
}

/**
 * Optional iOS / OnePods-style bottom modal card shown when earbuds connect.
 */
@Composable
fun BottomSheetConnectionPopup(
    visible: Boolean,
    state: BudsUiState,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x88000000))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color(0xFF18181E))
                    .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(32.dp))
                    .clickable(enabled = false) {}
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = state.deviceName,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = RealmeColors.TextSecondary)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LeftEarbudArt(modifier = Modifier.size(72.dp))
                        Text(if (state.leftBattery.isKnown) "${state.leftBattery.level}%" else "—", color = RealmeColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text("Left", style = MaterialTheme.typography.labelSmall)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        RightEarbudArt(modifier = Modifier.size(72.dp))
                        Text(if (state.rightBattery.isKnown) "${state.rightBattery.level}%" else "—", color = RealmeColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text("Right", style = MaterialTheme.typography.labelSmall)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ChargingCaseArt(modifier = Modifier.size(72.dp), caseLevel = state.caseBattery.level, charging = state.caseBattery.charging)
                        Text(if (state.caseBattery.isKnown) "${state.caseBattery.level}%" else "—", color = RealmeColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text("Case", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
