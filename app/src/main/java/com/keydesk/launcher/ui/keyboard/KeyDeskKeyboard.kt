package com.keydesk.launcher.ui.keyboard

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.keydesk.launcher.R
import com.keydesk.launcher.data.FunctionBarPosition
import com.keydesk.launcher.data.KeyBinding
import com.keydesk.launcher.data.KeyboardAppearanceConfig
import com.keydesk.launcher.ui.i18n.str
import com.keydesk.launcher.ui.theme.KeyFontRegistry
import com.keydesk.launcher.ui.theme.ResolvedKeyPalette
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil

@Composable
fun KeyDeskKeyboard(
    config: KeyboardAppearanceConfig,
    palette: ResolvedKeyPalette,
    bindings: List<KeyBinding>,
    bufferedChar: Char?,
    bufferTimeoutMs: Long,
    escapeHoldSeconds: Int,
    longPressEnterOpensSettings: Boolean = true,
    previewMode: Boolean = false,
    onCharKey: (Char) -> Unit,
    onFunctionKey: (Int) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onOpenSettings: () -> Unit,
    onEmergencyEscape: () -> Unit,
    modifier: Modifier = Modifier,
    customFontRevision: Long = 0L,
    onIdleAlphaChanged: ((Float) -> Unit)? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    var lastInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isIdle by remember { mutableStateOf(false) }
    var escapeRemainingSec by remember { mutableIntStateOf(0) }

    val wakeUp = remember(config.hapticFeedbackEnabled) {
        {
            lastInteractionMs = System.currentTimeMillis()
            isIdle = false
        }
    }

    val performTapHaptic = remember(config.hapticFeedbackEnabled, view) {
        {
            if (config.hapticFeedbackEnabled) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
        }
    }

    val performLongHaptic = remember(config.hapticFeedbackEnabled, view) {
        {
            if (config.hapticFeedbackEnabled) {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            }
        }
    }

    LaunchedEffect(
        lastInteractionMs,
        config.idleDimmingEnabled,
        config.idleDelaySeconds,
        bufferedChar,
        previewMode
    ) {
        if (!config.idleDimmingEnabled || previewMode || bufferedChar != null) {
            isIdle = false
            return@LaunchedEffect
        }
        isIdle = false
        delay(config.idleDelaySeconds * 1000L)
        isIdle = true
    }

    val keyboardAlpha by animateFloatAsState(
        targetValue = if (config.idleDimmingEnabled && isIdle && !previewMode && bufferedChar == null) {
            config.idleAlpha
        } else {
            1f
        },
        animationSpec = tween(durationMillis = if (isIdle) 420 else 75),
        label = "keyboardIdleAlpha"
    )

    LaunchedEffect(keyboardAlpha) {
        onIdleAlphaChanged?.invoke(keyboardAlpha)
    }

    val fontFamily = remember(config.keyFontId, customFontRevision) {
        KeyFontRegistry.resolve(context, config.keyFontId, customFontRevision)
    }
    val fontScale = config.keyFontScale.coerceIn(0.70f, 1.40f)

    val fnLabelMap = remember(bindings) {
        bindings
            .filter { it.keyCode.startsWith("f", ignoreCase = true) }
            .associate { it.keyCode.lowercase() to it.customShortLabel }
    }

    Column(
        modifier = modifier
            .fillMaxWidth(config.widthFraction)
            .alpha(keyboardAlpha),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Emergency escape countdown pill
        AnimatedVisibility(
            visible = escapeRemainingSec > 0,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(120))
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.pillBgColor)
                    .border(1.dp, palette.dangerColor.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = str(R.string.escape_countdown_hint, escapeRemainingSec),
                    color = palette.dangerColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Single-char buffer indicator pill
        var lastDisplayChar by remember { mutableStateOf(' ') }
        if (bufferedChar != null) {
            lastDisplayChar = bufferedChar
        }
        AnimatedVisibility(
            visible = config.showBufferIndicator && bufferedChar != null && escapeRemainingSec == 0,
            enter = fadeIn(tween(80)),
            exit = fadeOut(tween(120))
        ) {
            BufferIndicatorPill(
                bufferedChar = lastDisplayChar,
                bufferTimeoutMs = bufferTimeoutMs,
                fontFamily = fontFamily,
                palette = palette
            )
        }

        val fnCount = config.functionKeyCount.coerceIn(1, 10)
        val keyHeight = config.keyHeightDp.dp
        val keyGap = 5.dp

        if (config.showFunctionBar && config.functionBarPosition == FunctionBarPosition.TOP) {
            FunctionHorizontalBar(
                count = fnCount,
                fnLabelMap = fnLabelMap,
                config = config,
                palette = palette,
                fontFamily = fontFamily,
                fontScale = fontScale,
                keyHeight = (config.keyHeightDp * 0.84f).coerceAtLeast(30f).dp,
                keyGap = keyGap,
                onWake = wakeUp,
                onHaptic = performTapHaptic,
                onFunctionKey = onFunctionKey
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (config.showFunctionBar && config.functionBarPosition == FunctionBarPosition.LEFT) {
                FunctionVerticalBar(
                    indices = (1..fnCount).toList(),
                    compact = false,
                    fnLabelMap = fnLabelMap,
                    config = config,
                    palette = palette,
                    fontFamily = fontFamily,
                    fontScale = fontScale,
                    rowHeight = keyHeight,
                    keyGap = keyGap,
                    onWake = wakeUp,
                    onHaptic = performTapHaptic,
                    onFunctionKey = onFunctionKey
                )
                Spacer(modifier = Modifier.width(8.dp))
            } else if (config.showFunctionBar && config.functionBarPosition == FunctionBarPosition.SPLIT_SIDES) {
                val leftCount = (fnCount + 1) / 2
                FunctionVerticalBar(
                    indices = (1..leftCount).toList(),
                    compact = true,
                    fnLabelMap = fnLabelMap,
                    config = config,
                    palette = palette,
                    fontFamily = fontFamily,
                    fontScale = fontScale,
                    rowHeight = keyHeight,
                    keyGap = keyGap,
                    onWake = wakeUp,
                    onHaptic = performTapHaptic,
                    onFunctionKey = onFunctionKey
                )
                Spacer(modifier = Modifier.width(5.dp))
            }

            // Main 4-row QWERTY + digits block
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(keyGap)
            ) {
                // Digit row 1..0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(keyGap)
                ) {
                    for (digit in KeyboardMath.DIGIT_ROW) {
                        StandardKeyCap(
                            label = digit.toString(),
                            isDigit = true,
                            config = config,
                            palette = palette,
                            fontFamily = fontFamily,
                            fontScale = fontScale,
                            height = (config.keyHeightDp * 0.90f).coerceAtLeast(32f).dp,
                            modifier = Modifier.weight(1f),
                            onWake = wakeUp,
                            onHaptic = performTapHaptic,
                            onTap = { onCharKey(digit) }
                        )
                    }
                }

                // Slightly wider breath space separating digits and letters
                Spacer(modifier = Modifier.height(2.dp))

                // Q - P
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(keyGap)
                ) {
                    for (ch in KeyboardMath.QWERTY_ROW_1) {
                        StandardKeyCap(
                            label = ch.uppercaseChar().toString(),
                            isDigit = false,
                            config = config,
                            palette = palette,
                            fontFamily = fontFamily,
                            fontScale = fontScale,
                            height = keyHeight,
                            modifier = Modifier.weight(1f),
                            onWake = wakeUp,
                            onHaptic = performTapHaptic,
                            onTap = { onCharKey(ch) }
                        )
                    }
                }

                // A - L (centered with 0.5 key side padding)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(keyGap)
                ) {
                    Spacer(modifier = Modifier.weight(0.5f))
                    for (ch in KeyboardMath.QWERTY_ROW_2) {
                        StandardKeyCap(
                            label = ch.uppercaseChar().toString(),
                            isDigit = false,
                            config = config,
                            palette = palette,
                            fontFamily = fontFamily,
                            fontScale = fontScale,
                            height = keyHeight,
                            modifier = Modifier.weight(1f),
                            onWake = wakeUp,
                            onHaptic = performTapHaptic,
                            onTap = { onCharKey(ch) }
                        )
                    }
                    Spacer(modifier = Modifier.weight(0.5f))
                }

                // Backspace + Z - M + Enter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(keyGap)
                ) {
                    BackspaceKeyCap(
                        config = config,
                        palette = palette,
                        height = keyHeight,
                        escapeHoldSeconds = escapeHoldSeconds,
                        modifier = Modifier.weight(1.45f),
                        onWake = wakeUp,
                        onTapHaptic = performTapHaptic,
                        onLongHaptic = performLongHaptic,
                        onTap = onBackspace,
                        onEscapeCountdown = { sec -> escapeRemainingSec = sec },
                        onEmergencyEscape = onEmergencyEscape
                    )

                    for (ch in KeyboardMath.QWERTY_ROW_3) {
                        StandardKeyCap(
                            label = ch.uppercaseChar().toString(),
                            isDigit = false,
                            config = config,
                            palette = palette,
                            fontFamily = fontFamily,
                            fontScale = fontScale,
                            height = keyHeight,
                            modifier = Modifier.weight(1f),
                            onWake = wakeUp,
                            onHaptic = performTapHaptic,
                            onTap = { onCharKey(ch) }
                        )
                    }

                    EnterKeyCap(
                        config = config,
                        palette = palette,
                        height = keyHeight,
                        longPressEnterOpensSettings = longPressEnterOpensSettings,
                        modifier = Modifier.weight(1.45f),
                        onWake = wakeUp,
                        onTapHaptic = performTapHaptic,
                        onLongHaptic = performLongHaptic,
                        onTap = onEnter,
                        onOpenSettings = onOpenSettings
                    )
                }
            }

            if (config.showFunctionBar && config.functionBarPosition == FunctionBarPosition.RIGHT) {
                Spacer(modifier = Modifier.width(8.dp))
                FunctionVerticalBar(
                    indices = (1..fnCount).toList(),
                    compact = false,
                    fnLabelMap = fnLabelMap,
                    config = config,
                    palette = palette,
                    fontFamily = fontFamily,
                    fontScale = fontScale,
                    rowHeight = keyHeight,
                    keyGap = keyGap,
                    onWake = wakeUp,
                    onHaptic = performTapHaptic,
                    onFunctionKey = onFunctionKey
                )
            } else if (config.showFunctionBar && config.functionBarPosition == FunctionBarPosition.SPLIT_SIDES) {
                val leftCount = (fnCount + 1) / 2
                if (fnCount > leftCount) {
                    Spacer(modifier = Modifier.width(5.dp))
                    FunctionVerticalBar(
                        indices = ((leftCount + 1)..fnCount).toList(),
                        compact = true,
                        fnLabelMap = fnLabelMap,
                        config = config,
                        palette = palette,
                        fontFamily = fontFamily,
                        fontScale = fontScale,
                        rowHeight = keyHeight,
                        keyGap = keyGap,
                        onWake = wakeUp,
                        onHaptic = performTapHaptic,
                        onFunctionKey = onFunctionKey
                    )
                }
            }
        }

        if (config.showFunctionBar && config.functionBarPosition == FunctionBarPosition.BOTTOM) {
            Spacer(modifier = Modifier.height(10.dp))
            FunctionHorizontalBar(
                count = fnCount,
                fnLabelMap = fnLabelMap,
                config = config,
                palette = palette,
                fontFamily = fontFamily,
                fontScale = fontScale,
                keyHeight = (config.keyHeightDp * 0.84f).coerceAtLeast(30f).dp,
                keyGap = keyGap,
                onWake = wakeUp,
                onHaptic = performTapHaptic,
                onFunctionKey = onFunctionKey
            )
        }
    }
}

@Composable
private fun BufferIndicatorPill(
    bufferedChar: Char,
    bufferTimeoutMs: Long,
    fontFamily: FontFamily,
    palette: ResolvedKeyPalette
) {
    var progress by remember(bufferedChar) { mutableFloatStateOf(1f) }
    LaunchedEffect(bufferedChar, bufferTimeoutMs) {
        val steps = 30
        val stepDelay = (bufferTimeoutMs / steps).coerceAtLeast(30L)
        for (i in steps downTo 0) {
            progress = i / steps.toFloat()
            delay(stepDelay)
        }
    }

    Column(
        modifier = Modifier
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.pillBgColor)
            .border(0.8.dp, palette.keyBorderColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "${bufferedChar.uppercaseChar()} _",
            color = palette.pillTextColor,
            fontSize = 15.sp,
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(palette.pillTextColor.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .background(palette.accentColor)
            )
        }
    }
}

@Composable
private fun FunctionHorizontalBar(
    count: Int,
    fnLabelMap: Map<String, String>,
    config: KeyboardAppearanceConfig,
    palette: ResolvedKeyPalette,
    fontFamily: FontFamily,
    fontScale: Float,
    keyHeight: Dp,
    keyGap: Dp,
    onWake: () -> Unit,
    onHaptic: () -> Unit,
    onFunctionKey: (Int) -> Unit
) {
    val firstRowCount = if (count <= 6) count else (count + 1) / 2
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(keyGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            for (i in 1..firstRowCount) {
                val custom = fnLabelMap["f$i"].orEmpty()
                FunctionKeyCap(
                    label = custom.ifEmpty { "F$i" },
                    config = config,
                    palette = palette,
                    fontFamily = fontFamily,
                    fontScale = fontScale,
                    height = keyHeight,
                    modifier = Modifier.weight(1f),
                    onWake = onWake,
                    onHaptic = onHaptic,
                    onTap = { onFunctionKey(i) }
                )
            }
        }
        if (count > firstRowCount) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap)
            ) {
                for (i in (firstRowCount + 1)..count) {
                    val custom = fnLabelMap["f$i"].orEmpty()
                    FunctionKeyCap(
                        label = custom.ifEmpty { "F$i" },
                        config = config,
                        palette = palette,
                        fontFamily = fontFamily,
                        fontScale = fontScale,
                        height = keyHeight,
                        modifier = Modifier.weight(1f),
                        onWake = onWake,
                        onHaptic = onHaptic,
                        onTap = { onFunctionKey(i) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FunctionVerticalBar(
    indices: List<Int>,
    compact: Boolean,
    fnLabelMap: Map<String, String>,
    config: KeyboardAppearanceConfig,
    palette: ResolvedKeyPalette,
    fontFamily: FontFamily,
    fontScale: Float,
    rowHeight: Dp,
    keyGap: Dp,
    onWake: () -> Unit,
    onHaptic: () -> Unit,
    onFunctionKey: (Int) -> Unit
) {
    val columns = if (indices.size <= 4) 1 else 2
    val rows = ceil(indices.size / columns.toFloat()).toInt().coerceAtLeast(1)
    val totalHeight = (rowHeight * 4) + (keyGap * 3) + 2.dp
    val itemHeight = ((totalHeight - keyGap * (rows - 1)) / rows).coerceAtLeast(30.dp)
    val colWidth = when {
        compact && columns == 1 -> 34.dp
        compact && columns == 2 -> 64.dp
        columns == 1 -> 42.dp
        else -> 78.dp
    }

    Column(
        modifier = Modifier.width(colWidth),
        verticalArrangement = Arrangement.spacedBy(keyGap)
    ) {
        for (r in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap)
            ) {
                for (c in 0 until columns) {
                    val pos = r * columns + c
                    if (pos < indices.size) {
                        val index = indices[pos]
                        val custom = fnLabelMap["f$index"].orEmpty()
                        FunctionKeyCap(
                            label = custom.ifEmpty { "F$index" },
                            config = config,
                            palette = palette,
                            fontFamily = fontFamily,
                            fontScale = fontScale,
                            height = itemHeight,
                            modifier = Modifier.weight(1f),
                            onWake = onWake,
                            onHaptic = onHaptic,
                            onTap = { onFunctionKey(index) }
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun FunctionKeyCap(
    label: String,
    config: KeyboardAppearanceConfig,
    palette: ResolvedKeyPalette,
    fontFamily: FontFamily,
    fontScale: Float,
    height: Dp,
    modifier: Modifier = Modifier,
    onWake: () -> Unit,
    onHaptic: () -> Unit,
    onTap: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnWake by rememberUpdatedState(onWake)
    val latestOnHaptic by rememberUpdatedState(onHaptic)
    val shape = RoundedCornerShape(config.keyCornerRadiusDp.dp)
    val borderColor = if (config.keyBorderAlpha > 0.01f) {
        palette.accentColor.copy(alpha = (config.keyBorderAlpha * 1.35f).coerceIn(0.12f, 0.85f))
    } else {
        Color.Transparent
    }
    val bgColor = if (pressed) palette.keyPressedBgColor else palette.keyBgColor

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(bgColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(0.85.dp, borderColor, shape)
                } else {
                    Modifier
                }
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    latestOnWake()
                    pressed = true
                    latestOnHaptic()
                    val up = waitForUpOrCancellation()
                    pressed = false
                    if (up != null) {
                        latestOnTap()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = palette.accentColor.copy(alpha = config.keyTextAlpha),
            fontSize = (12f * fontScale).coerceIn(9f, 18f).sp,
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            style = TextStyle(
                shadow = Shadow(
                    color = palette.fnShadowColor,
                    offset = Offset(0f, 1.5f),
                    blurRadius = 4f
                )
            )
        )
    }
}

@Composable
private fun StandardKeyCap(
    label: String,
    isDigit: Boolean,
    config: KeyboardAppearanceConfig,
    palette: ResolvedKeyPalette,
    fontFamily: FontFamily,
    fontScale: Float,
    height: Dp,
    modifier: Modifier = Modifier,
    onWake: () -> Unit,
    onHaptic: () -> Unit,
    onTap: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnWake by rememberUpdatedState(onWake)
    val latestOnHaptic by rememberUpdatedState(onHaptic)
    val shape = RoundedCornerShape(config.keyCornerRadiusDp.dp)
    val bgColor = if (pressed) palette.keyPressedBgColor else palette.keyBgColor

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(bgColor)
            .then(
                if (config.keyBorderAlpha > 0.01f) {
                    Modifier.border(0.75.dp, palette.keyBorderColor, shape)
                } else {
                    Modifier
                }
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    latestOnWake()
                    pressed = true
                    latestOnHaptic()
                    val up = waitForUpOrCancellation()
                    pressed = false
                    if (up != null) {
                        latestOnTap()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isDigit) palette.secondaryTextColor else palette.textColor,
            fontSize = ((if (isDigit) 15f else 17f) * fontScale).sp,
            fontFamily = fontFamily,
            fontWeight = if (isDigit) FontWeight.Normal else FontWeight.Medium,
            maxLines = 1,
            style = TextStyle(
                shadow = Shadow(
                    color = palette.shadowColor,
                    offset = Offset(0f, 1.5f),
                    blurRadius = 4f
                )
            )
        )
    }
}

@Composable
private fun EnterKeyCap(
    config: KeyboardAppearanceConfig,
    palette: ResolvedKeyPalette,
    height: Dp,
    longPressEnterOpensSettings: Boolean = true,
    modifier: Modifier = Modifier,
    onWake: () -> Unit,
    onTapHaptic: () -> Unit,
    onLongHaptic: () -> Unit,
    onTap: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var pressed by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnOpenSettings by rememberUpdatedState(onOpenSettings)
    val latestLongPressEnabled by rememberUpdatedState(longPressEnterOpensSettings)

    val shape = RoundedCornerShape(config.keyCornerRadiusDp.dp)
    val bgColor = if (pressed) palette.keyPressedBgColor else palette.keyBgColor

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(bgColor)
            .then(
                if (config.keyBorderAlpha > 0.01f) {
                    Modifier.border(0.75.dp, palette.keyBorderColor, shape)
                } else {
                    Modifier
                }
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onWake()
                    pressed = true
                    onTapHaptic()

                    var longFired = false
                    val holdJob: Job? = if (latestLongPressEnabled) {
                        scope.launch {
                            val totalMs = 600L
                            val delayRevealMs = 150L
                            val stepMs = 25L
                            var elapsed = 0L
                            while (elapsed < totalMs) {
                                delay(stepMs)
                                elapsed += stepMs
                                if (elapsed >= delayRevealMs) {
                                    holdProgress = ((elapsed - delayRevealMs).toFloat() / (totalMs - delayRevealMs)).coerceIn(0f, 1f)
                                }
                            }
                            longFired = true
                            holdProgress = 0f
                            onLongHaptic()
                            latestOnOpenSettings()
                        }
                    } else {
                        null
                    }

                    val up = waitForUpOrCancellation()
                    holdJob?.cancel()
                    holdProgress = 0f
                    pressed = false
                    if (up != null && !longFired) {
                        latestOnTap()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            if (holdProgress > 0f) {
                drawArc(
                    color = palette.accentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * holdProgress,
                    useCenter = false,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx())
                )
            }

            // Crisp return arrow glyph
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(w * 0.74f, h * 0.28f)
                lineTo(w * 0.74f, h * 0.58f)
                lineTo(w * 0.26f, h * 0.58f)
                moveTo(w * 0.42f, h * 0.42f)
                lineTo(w * 0.26f, h * 0.58f)
                lineTo(w * 0.42f, h * 0.74f)
            }
            drawPath(
                path = path,
                color = palette.shadowColor.copy(alpha = 0.55f),
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = path,
                color = palette.textColor,
                style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
private fun BackspaceKeyCap(
    config: KeyboardAppearanceConfig,
    palette: ResolvedKeyPalette,
    height: Dp,
    escapeHoldSeconds: Int,
    modifier: Modifier = Modifier,
    onWake: () -> Unit,
    onTapHaptic: () -> Unit,
    onLongHaptic: () -> Unit,
    onTap: () -> Unit,
    onEscapeCountdown: (Int) -> Unit,
    onEmergencyEscape: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var pressed by remember { mutableStateOf(false) }
    var escapeProgress by remember { mutableFloatStateOf(0f) }
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnEmergencyEscape by rememberUpdatedState(onEmergencyEscape)
    val latestEscapeHoldSeconds by rememberUpdatedState(escapeHoldSeconds)

    val shape = RoundedCornerShape(config.keyCornerRadiusDp.dp)
    val bgColor = if (pressed) palette.keyPressedBgColor else palette.keyBgColor

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(bgColor)
            .then(
                if (config.keyBorderAlpha > 0.01f) {
                    Modifier.border(0.75.dp, palette.keyBorderColor, shape)
                } else {
                    Modifier
                }
            )
            .pointerInput(escapeHoldSeconds) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onWake()
                    pressed = true
                    onTapHaptic()

                    var escapeFired = false
                    var passedRevealThreshold = false
                    val totalMs = latestEscapeHoldSeconds.coerceIn(5, 8) * 1000L
                    val revealDelayMs = 1000L

                    val holdJob: Job = scope.launch {
                        val stepMs = 50L
                        var elapsed = 0L
                        while (elapsed < totalMs) {
                            delay(stepMs)
                            elapsed += stepMs
                            if (elapsed >= revealDelayMs) {
                                passedRevealThreshold = true
                                escapeProgress = ((elapsed - revealDelayMs).toFloat() / (totalMs - revealDelayMs)).coerceIn(0f, 1f)
                                val remainingSec = ceil((totalMs - elapsed) / 1000.0).toInt().coerceAtLeast(1)
                                onEscapeCountdown(remainingSec)
                            }
                        }
                        escapeFired = true
                        escapeProgress = 0f
                        onEscapeCountdown(0)
                        onLongHaptic()
                        latestOnEmergencyEscape()
                    }

                    val up = waitForUpOrCancellation()
                    holdJob.cancel()
                    escapeProgress = 0f
                    onEscapeCountdown(0)
                    pressed = false
                    if (up != null && !escapeFired && !passedRevealThreshold) {
                        latestOnTap()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            if (escapeProgress > 0f) {
                drawArc(
                    color = palette.dangerColor,
                    startAngle = -90f,
                    sweepAngle = 360f * escapeProgress,
                    useCenter = false,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx())
                )
            }

            // Crisp backspace glyph
            val w = size.width
            val h = size.height
            val outline = Path().apply {
                moveTo(w * 0.34f, h * 0.28f)
                lineTo(w * 0.80f, h * 0.28f)
                lineTo(w * 0.80f, h * 0.72f)
                lineTo(w * 0.34f, h * 0.72f)
                lineTo(w * 0.16f, h * 0.50f)
                close()
            }
            val cross = Path().apply {
                moveTo(w * 0.48f, h * 0.40f)
                lineTo(w * 0.64f, h * 0.60f)
                moveTo(w * 0.64f, h * 0.40f)
                lineTo(w * 0.48f, h * 0.60f)
            }
            drawPath(
                path = outline,
                color = palette.shadowColor.copy(alpha = 0.55f),
                style = Stroke(width = 3.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = outline,
                color = palette.textColor,
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = cross,
                color = palette.textColor,
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}
