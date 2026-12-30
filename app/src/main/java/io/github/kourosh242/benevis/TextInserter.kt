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
            // Hint text is not content.
            val existing = if (node.isShowingHintText) "" else node.text?.toString() ?: ""
            // Unknown selection (-1) means "end of text".
            val rawStart = node.textSelectionStart
            val rawEnd = node.textSelectionEnd
            val selStart = if (rawStart < 0) existing.length else rawStart
            val selEnd = if (rawEnd < 0) selStart else rawEnd
            val spliced = TextSplice.splice(existing, selStart, selEnd, text)
            val args = android.os.Bundle()
            args.putCharSequence(
                AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                spliced.text,
            )
            val ok = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
            if (ok) {
                val cursor = spliced.cursor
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
        copyToClipboard(service, text)
        EventLog.add("insert: clipboard fallback")
        return Result.COPIED_TO_CLIPBOARD
    }

    fun copyToClipboard(service: AccessibilityService, text: String) {
        val clipboard = service.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("benevis", text))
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
            val around = connection.getSurroundingText(1, 1, 0)
            val padded = if (around == null) {
                text
            } else {
                val all = around.text
                val a = minOf(around.selectionStart, around.selectionEnd).coerceIn(0, all.length)
                val z = maxOf(around.selectionStart, around.selectionEnd).coerceIn(a, all.length)
                TextSplice.pad(all.substring(0, a), all.substring(z), text)
            }
            connection.commitText(padded, 1, null)
            true
        } catch (e: Exception) {
            false
        }
    }

    /** True if the node is a password field (bubble must hide/disable). */
    fun isPassword(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        return node.isPassword || isPasswordInputType(node.inputType)
    }

    /** Input-type variations are values, not bit flags: compare the whole masked value. */
    fun isPasswordInputType(inputType: Int): Boolean {
        val variation = inputType and EditorInfo.TYPE_MASK_VARIATION
        return when (inputType and EditorInfo.TYPE_MASK_CLASS) {
            EditorInfo.TYPE_CLASS_TEXT ->
                variation == EditorInfo.TYPE_TEXT_VARIATION_PASSWORD ||
                    variation == EditorInfo.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                    variation == EditorInfo.TYPE_TEXT_VARIATION_WEB_PASSWORD
            EditorInfo.TYPE_CLASS_NUMBER -> variation == EditorInfo.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }
}
