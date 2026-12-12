package com.keydesk.launcher.domain

import com.keydesk.launcher.data.BindingTarget
import com.keydesk.launcher.data.KeyBinding
import com.keydesk.launcher.data.TriggerType
import java.util.Locale

sealed class KeyEventInput {
    data class CharKey(val char: Char) : KeyEventInput()
    data class FunctionKey(val index: Int) : KeyEventInput()
    data object Backspace : KeyEventInput()
    data object Enter : KeyEventInput()
    data object Timeout : KeyEventInput()
}

sealed class KeyDispatchResult {
    data class Buffered(val char: Char) : KeyDispatchResult()
    data class Trigger(val keyCode: String, val target: BindingTarget) : KeyDispatchResult()
    data class Unbound(val attemptedCode: String) : KeyDispatchResult()
    data object Cleared : KeyDispatchResult()
    data object NoOp : KeyDispatchResult()
}

object KeyBindingValidator {
    private val SINGLE_REGEX = Regex("^[a-z0-9]$")
    private val DOUBLE_REGEX = Regex("^[a-z0-9]{2}$")
    private val FUNCTION_REGEX = Regex("^f([1-9]|10)$")

    fun normalizeAndValidate(raw: String): String? {
        val normalized = raw.trim().lowercase(Locale.ROOT)
        return if (classify(normalized) != null) normalized else null
    }

    fun classify(keyCode: String): TriggerType? {
        val normalized = keyCode.trim().lowercase(Locale.ROOT)
        return when {
            FUNCTION_REGEX.matches(normalized) -> TriggerType.FUNCTION_KEY
            DOUBLE_REGEX.matches(normalized) -> TriggerType.DOUBLE_INSTANT
            SINGLE_REGEX.matches(normalized) -> TriggerType.SINGLE_ENTER
            else -> null
        }
    }

    fun formatDisplayBadge(keyCode: String): String {
        val normalized = keyCode.trim().lowercase(Locale.ROOT)
        return when (classify(normalized)) {
            TriggerType.FUNCTION_KEY -> normalized.uppercase(Locale.ROOT)
            TriggerType.SINGLE_ENTER -> "${normalized.uppercase(Locale.ROOT)} ↵"
            TriggerType.DOUBLE_INSTANT -> normalized.uppercase(Locale.ROOT)
            null -> normalized.uppercase(Locale.ROOT)
        }
    }
}

class KeyInputEngine(bindings: List<KeyBinding> = emptyList()) {
    private var bindingsMap: Map<String, KeyBinding> = indexBindings(bindings)
    var bufferedChar: Char? = null
        private set

    fun updateBindings(bindings: List<KeyBinding>) {
        bindingsMap = indexBindings(bindings)
    }

    fun reset() {
        bufferedChar = null
    }

    fun onEvent(input: KeyEventInput): KeyDispatchResult {
        return when (input) {
            is KeyEventInput.FunctionKey -> {
                bufferedChar = null
                if (input.index !in 1..10) {
                    return KeyDispatchResult.NoOp
                }
                val code = "f${input.index}"
                resolveCode(code)
            }

            is KeyEventInput.CharKey -> {
                val ch = input.char.lowercaseChar()
                if (ch !in 'a'..'z' && ch !in '0'..'9') {
                    return KeyDispatchResult.NoOp
                }
                val first = bufferedChar
                if (first == null) {
                    bufferedChar = ch
                    KeyDispatchResult.Buffered(ch)
                } else {
                    bufferedChar = null
                    val code = "$first$ch"
                    resolveCode(code)
                }
            }

            KeyEventInput.Enter -> {
                val first = bufferedChar ?: return KeyDispatchResult.NoOp
                bufferedChar = null
                resolveCode(first.toString())
            }

            KeyEventInput.Backspace, KeyEventInput.Timeout -> {
                if (bufferedChar == null) {
                    KeyDispatchResult.NoOp
                } else {
                    bufferedChar = null
                    KeyDispatchResult.Cleared
                }
            }
        }
    }

    private fun resolveCode(code: String): KeyDispatchResult {
        val binding = bindingsMap[code]
        return if (binding != null) {
            KeyDispatchResult.Trigger(code, binding.target)
        } else {
            KeyDispatchResult.Unbound(code)
        }
    }

    private fun indexBindings(bindings: List<KeyBinding>): Map<String, KeyBinding> {
        return bindings.associateBy { it.keyCode.trim().lowercase(Locale.ROOT) }
    }
}
