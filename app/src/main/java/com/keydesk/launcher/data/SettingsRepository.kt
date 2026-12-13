package com.keydesk.launcher.data

import android.content.Context
import com.keydesk.launcher.domain.ColorHexHelper
import com.keydesk.launcher.domain.UriLinkValidator
import com.keydesk.launcher.domain.UriValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<KeyDeskSettings> = _settings.asStateFlow()

    private fun loadSettings(): KeyDeskSettings {
        val raw = prefs.getString(KEY_SETTINGS_JSON, null) ?: return KeyDeskSettings()
        return runCatching {
            jsonSerializer.decodeFromString<KeyDeskSettings>(raw).withSafeSettingsEntry()
        }.getOrElse { KeyDeskSettings() }
    }

    @Synchronized
    fun updateSettings(transform: (KeyDeskSettings) -> KeyDeskSettings) {
        val updated = transform(_settings.value).withSafeSettingsEntry()
        _settings.value = updated
        prefs.edit().putString(KEY_SETTINGS_JSON, jsonSerializer.encodeToString(updated)).apply()
    }

    fun upsertBinding(binding: KeyBinding) {
        val normalized = binding.keyCode.trim().lowercase(Locale.ROOT)
        val cleaned = binding.copy(
            keyCode = normalized,
            customShortLabel = binding.customShortLabel.trim().take(4)
        )
        updateSettings { current ->
            val filtered = current.bindings.filterNot { it.keyCode.equals(normalized, ignoreCase = true) }
            current.copy(bindings = (filtered + cleaned).sortedBy { it.keyCode })
        }
    }

    fun removeBinding(keyCode: String) {
        val normalized = keyCode.trim().lowercase(Locale.ROOT)
        updateSettings { current ->
            current.copy(
                bindings = current.bindings.filterNot { it.keyCode.equals(normalized, ignoreCase = true) }
            )
        }
    }

    fun applyPreset(preset: KeyboardStylePreset) {
        updateSettings { current ->
            current.copy(appearance = current.appearance.withPreset(preset))
        }
    }

    fun exportToJson(): String {
        return jsonSerializer.encodeToString(_settings.value)
    }

    fun importFromJson(raw: String): Result<KeyDeskSettings> {
        return runCatching {
            val decoded = jsonSerializer.decodeFromString<KeyDeskSettings>(raw.trim())
            val sanitizedBindings = decoded.bindings.mapNotNull { binding ->
                when (val t = binding.target) {
                    is BindingTarget.UriLinkTarget -> {
                        when (val validation = UriLinkValidator.validateAndNormalize(t.uri)) {
                            is UriValidationResult.Valid -> binding.copy(
                                target = t.copy(
                                    title = t.title.trim().take(24),
                                    uri = validation.normalizedUri
                                )
                            )

                            is UriValidationResult.Invalid -> null
                        }
                    }

                    else -> binding
                }
            }
            val sanitized = decoded.copy(
                bindings = sanitizedBindings,
                escapeHoldSeconds = decoded.escapeHoldSeconds.coerceIn(5, 8),
                bufferTimeoutMs = decoded.bufferTimeoutMs.coerceIn(1500L, 8000L),
                appearance = decoded.appearance.copy(
                    keyBgAlpha = decoded.appearance.keyBgAlpha.coerceIn(0f, 0.65f),
                    keyBorderAlpha = decoded.appearance.keyBorderAlpha.coerceIn(0f, 0.75f),
                    keyTextAlpha = decoded.appearance.keyTextAlpha.coerceIn(0.15f, 1f),
                    keyCornerRadiusDp = decoded.appearance.keyCornerRadiusDp.coerceIn(0f, 22f),
                    widthFraction = decoded.appearance.widthFraction.coerceIn(0.60f, 1f),
                    keyHeightDp = decoded.appearance.keyHeightDp.coerceIn(32f, 64f),
                    offsetXFraction = decoded.appearance.offsetXFraction.coerceIn(-0.25f, 0.25f),
                    offsetYFraction = decoded.appearance.offsetYFraction.coerceIn(-0.40f, 0.40f),
                    functionKeyCount = decoded.appearance.functionKeyCount.coerceIn(1, 10),
                    idleAlpha = decoded.appearance.idleAlpha.coerceIn(0.05f, 0.80f),
                    idleDelaySeconds = decoded.appearance.idleDelaySeconds.coerceIn(2, 10),
                    customMainTextColorHex = if (decoded.appearance.customMainTextColorHex.isBlank()) {
                        ""
                    } else {
                        ColorHexHelper.normalizeHexOrNull(decoded.appearance.customMainTextColorHex) ?: ""
                    },
                    customFunctionColorHex = ColorHexHelper.normalizeHexOrNull(
                        decoded.appearance.customFunctionColorHex
                    ) ?: "#6EE7B7",
                    keyFontScale = decoded.appearance.keyFontScale.coerceIn(0.70f, 1.40f)
                ),
                desktopText = decoded.desktopText.copy(
                    fontSizeSp = decoded.desktopText.fontSizeSp.coerceIn(10f, 48f),
                    boldStrength = decoded.desktopText.boldStrength.coerceIn(0f, 3.0f),
                    textAlpha = decoded.desktopText.textAlpha.coerceIn(0.15f, 1f),
                    letterSpacingSp = decoded.desktopText.letterSpacingSp.coerceIn(0f, 10f),
                    offsetXFraction = decoded.desktopText.offsetXFraction.coerceIn(-0.45f, 0.45f),
                    offsetYFraction = decoded.desktopText.offsetYFraction.coerceIn(-0.45f, 0.45f),
                    customColorHex = if (decoded.desktopText.customColorHex.isBlank()) {
                        ""
                    } else {
                        ColorHexHelper.normalizeHexOrNull(decoded.desktopText.customColorHex) ?: ""
                    }
                ),
                customFontFileName = _settings.value.customFontFileName,
                customFontRevision = _settings.value.customFontRevision,
                audioVisualizer = decoded.audioVisualizer.copy(
                    barCount = decoded.audioVisualizer.barCount.coerceIn(12, 64),
                    widthFraction = decoded.audioVisualizer.widthFraction.coerceIn(0.30f, 1.0f),
                    heightDp = decoded.audioVisualizer.heightDp.coerceIn(36f, 220f),
                    ringInnerRadiusDp = decoded.audioVisualizer.ringInnerRadiusDp.coerceIn(24f, 120f),
                    ringBarLengthDp = decoded.audioVisualizer.ringBarLengthDp.coerceIn(12f, 100f),
                    alpha = decoded.audioVisualizer.alpha.coerceIn(0.15f, 1.0f),
                    sensitivity = decoded.audioVisualizer.sensitivity.coerceIn(0.4f, 2.5f),
                    offsetXFraction = decoded.audioVisualizer.offsetXFraction.coerceIn(-0.45f, 0.45f),
                    offsetYFraction = decoded.audioVisualizer.offsetYFraction.coerceIn(-0.45f, 0.45f),
                    customColorHex = if (decoded.audioVisualizer.customColorHex.isBlank()) {
                        ""
                    } else {
                        ColorHexHelper.normalizeHexOrNull(decoded.audioVisualizer.customColorHex) ?: ""
                    }
                )
            ).withSafeSettingsEntry()
            updateSettings { sanitized }
            sanitized
        }
    }

    companion object {
        private const val PREFS_NAME = "keydesk_prefs"
        private const val KEY_SETTINGS_JSON = "settings_json"

        val jsonSerializer: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
        }
    }
}
