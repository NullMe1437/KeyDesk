package com.keydesk.launcher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.keydesk.launcher.R
import com.keydesk.launcher.data.FunctionColorMode
import com.keydesk.launcher.data.KeyFontId
import com.keydesk.launcher.data.KeyboardAppearanceConfig
import com.keydesk.launcher.domain.ColorHexHelper
import com.keydesk.launcher.ui.i18n.str
import com.keydesk.launcher.ui.theme.KeyFontRegistry

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeyboardColorControls(
    config: KeyboardAppearanceConfig,
    onUpdate: ((KeyboardAppearanceConfig) -> KeyboardAppearanceConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    var mainHexInput by remember(config.customMainTextColorHex) {
        mutableStateOf(config.customMainTextColorHex)
    }
    var fnHexInput by remember(config.customFunctionColorHex) {
        mutableStateOf(config.customFunctionColorHex)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = str(R.string.color_main_title),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = config.customMainTextColorHex.isBlank(),
                onClick = { onUpdate { it.copy(customMainTextColorHex = "") } },
                label = { Text(str(R.string.color_auto_tone), fontSize = 12.sp) }
            )
        }

        ColorSwatchRow(
            selectedHex = config.customMainTextColorHex,
            onSelectHex = { hex ->
                onUpdate { it.copy(customMainTextColorHex = hex) }
            }
        )

        HexInputRow(
            value = mainHexInput,
            placeholder = str(R.string.color_custom_hex_placeholder),
            onValueChange = { mainHexInput = it },
            onApply = { normalized ->
                onUpdate { it.copy(customMainTextColorHex = normalized) }
            }
        )

        Text(
            text = str(R.string.color_fn_title),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 4.dp)
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = config.functionColorMode == FunctionColorMode.FOLLOW_MAIN,
                onClick = {
                    onUpdate { it.copy(functionColorMode = FunctionColorMode.FOLLOW_MAIN) }
                },
                label = { Text(str(R.string.color_follow_main), fontSize = 12.sp) }
            )
            FilterChip(
                selected = config.functionColorMode == FunctionColorMode.AUTO_ACCENT,
                onClick = {
                    onUpdate { it.copy(functionColorMode = FunctionColorMode.AUTO_ACCENT) }
                },
                label = { Text(str(R.string.color_auto_accent), fontSize = 12.sp) }
            )
            FilterChip(
                selected = config.functionColorMode == FunctionColorMode.CUSTOM,
                onClick = {
                    onUpdate { it.copy(functionColorMode = FunctionColorMode.CUSTOM) }
                },
                label = { Text(str(R.string.color_custom), fontSize = 12.sp) }
            )
        }

        if (config.functionColorMode == FunctionColorMode.CUSTOM) {
            ColorSwatchRow(
                selectedHex = config.customFunctionColorHex,
                onSelectHex = { hex ->
                    onUpdate {
                        it.copy(
                            functionColorMode = FunctionColorMode.CUSTOM,
                            customFunctionColorHex = hex
                        )
                    }
                }
            )
            HexInputRow(
                value = fnHexInput,
                placeholder = str(R.string.color_fn_hex_placeholder),
                onValueChange = { fnHexInput = it },
                onApply = { normalized ->
                    onUpdate {
                        it.copy(
                            functionColorMode = FunctionColorMode.CUSTOM,
                            customFunctionColorHex = normalized
                        )
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FontFamilyPicker(
    selected: KeyFontId,
    onSelect: (KeyFontId) -> Unit,
    modifier: Modifier = Modifier,
    customFontFileName: String = "",
    customFontRevision: Long = 0L
) {
    val context = LocalContext.current
    val customFamily = remember(customFontFileName, customFontRevision) {
        if (customFontFileName.isNotBlank()) {
            KeyFontRegistry.loadCustomFontFamily(context, customFontRevision)
        } else {
            null
        }
    }

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (customFamily != null) {
            FontOptionTile(
                label = str(R.string.font_custom_local),
                previewSample = "汉字 Ab",
                family = customFamily,
                isSelected = selected == KeyFontId.CUSTOM_LOCAL,
                onClick = { onSelect(KeyFontId.CUSTOM_LOCAL) }
            )
        }

        KeyFontRegistry.options.forEach { option ->
            FontOptionTile(
                label = str(option.labelRes),
                previewSample = option.previewSample,
                family = option.family,
                isSelected = option.id == selected,
                onClick = { onSelect(option.id) }
            )
        }
    }
}

@Composable
private fun FontOptionTile(
    label: String,
    previewSample: String,
    family: FontFamily,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    }
    val bgColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(if (isSelected) 1.5.dp else 0.8.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = previewSample,
            fontFamily = family,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColorSwatchRow(
    selectedHex: String,
    onSelectHex: (String) -> Unit
) {
    val normalizedSelected = ColorHexHelper.normalizeHexOrNull(selectedHex)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ColorHexHelper.KEY_COLOR_SWATCHES.forEach { swatch ->
            val argb = ColorHexHelper.parseArgbOrNull(swatch.hex) ?: return@forEach
            val swatchColor = Color(argb)
            val isSelected = normalizedSelected == swatch.hex
            val checkTint = if (swatchColor.luminance() > 0.55f) Color(0xFF0F172A) else Color.White

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        },
                        shape = CircleShape
                    )
                    .clickable { onSelectHex(swatch.hex) },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = str(swatchLabelRes(swatch.hex)),
                        tint = checkTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private fun swatchLabelRes(hex: String): Int {
    return when (hex) {
        "#F8FAFC" -> R.string.swatch_pure_white
        "#FEF3C7" -> R.string.swatch_warm_white
        "#CBD5E1" -> R.string.swatch_light_gray
        "#0F172A" -> R.string.swatch_deep_ink
        "#7DD3FC" -> R.string.swatch_ice_blue
        "#6EE7B7" -> R.string.swatch_mint
        "#F9A8D4" -> R.string.swatch_sakura
        "#FCD34D" -> R.string.swatch_amber
        "#C4B5FD" -> R.string.swatch_lavender
        "#FDA4AF" -> R.string.swatch_coral
        else -> R.string.swatch_pure_white
    }
}

@Composable
internal fun HexInputRow(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    onApply: (String) -> Unit
) {
    val normalized = ColorHexHelper.normalizeHexOrNull(value)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { input ->
                if (input.length <= 7) onValueChange(input)
            },
            placeholder = { Text(placeholder, fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        TextButton(
            enabled = normalized != null,
            onClick = {
                if (normalized != null) onApply(normalized)
            }
        ) {
            Text(str(R.string.common_apply))
        }
    }
}
