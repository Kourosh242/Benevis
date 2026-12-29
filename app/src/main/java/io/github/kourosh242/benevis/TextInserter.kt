package io.github.kourosh242.benevis

import android.accessibilityservice.AccessibilityService
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.EditorInfo

/**
 * Inserts recognized text into the focused field.
 *
 * Strategy (in order):
 *  1. API 33+: flagInputMethodEditor + commitText via the input method's
 *     InputConnection. commitText returns nothing, so we never fall through
 *     to another method afterwards (that would double-insert).
 *  2. API 29-32 / no input connection: ACTION_SET_TEXT that preserves the
 *     existing text, replaces the selection at the cursor and restores the
 *     cursor. Hint text is not treated as content.
 *  3. Clipboard fallback with a clear Persian message.
 */
object TextInserter {

    enum class Result { INSERTED, COPIED_TO_CLIPBOARD, FAILED }

    fun insert(
        service: AccessibilityService,
        node: AccessibilityNodeInfo?,
        text: String,
    ): Result {
        if (text.isEmpty()) return Result.FAILED

        // 1) API 33+ input-method path.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (commitViaInputMethod(service, text)) {
                EventLog.add("insert: commitText (API33+)")
                return Result.INSERTED
            }
        }

        // 2) ACTION_SET_TEXT path.
        if (node != null && node.isEditable) {
            val existing = node.text?.toString() ?: ""
            val selStart = node.textSelectionStart.coerceIn(0, existing.length)
            val selEnd = node.textSelectionEnd.coerceIn(selStart, existing.length)
            val newText = existing.substring(0, selStart) + text + existing.substring(selEnd)
            val args = android.os.Bundle()
            args.putCharSequence(
                AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                newText,
            )
            val ok = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
            if (ok) {
                val cursor = selStart + text.length
                val selArgs = android.os.Bundle()
                selArgs.putInt(
                    AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT,
                    cursor,
                )
                selArgs.putInt(
                    AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT,
                    cursor,
                )
                node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, selArgs)
                EventLog.add("insert: ACTION_SET_TEXT")
                return Result.INSERTED
            }
        }

        // 3) Clipboard fallback.
        val clipboard = service.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("benevis", text))
        EventLog.add("insert: clipboard fallback")
        return Result.COPIED_TO_CLIPBOARD
    }

    /**
     * API 33+: commits through the input method's accessibility connection.
     * commitText returns void, so a true result here means the text was sent;
     * the caller must not fall back to another method afterwards.
     */
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun commitViaInputMethod(service: AccessibilityService, text: String): Boolean {
        return try {
            val inputMethod = service.getInputMethod() ?: return false
            val connection = inputMethod.currentInputConnection ?: return false
            connection.commitText(text, 1, null)
            true
        } catch (e: Exception) {
            false
        }
    }

    /** True if the node is a password field (bubble must hide/disable). */
    fun isPassword(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        val inputType = node.inputType
        val masked = (inputType and EditorInfo.TYPE_MASK_CLASS) == EditorInfo.TYPE_CLASS_TEXT &&
            (inputType and EditorInfo.TYPE_TEXT_VARIATION_PASSWORD) != 0
        val visiblePassword = (inputType and EditorInfo.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD) != 0
        return node.isPassword || masked || visiblePassword
    }
}
