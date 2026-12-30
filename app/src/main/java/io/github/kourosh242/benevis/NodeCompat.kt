package io.github.kourosh242.benevis

import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

/**
 * API 29-32: nodes and windows returned by the accessibility framework must be recycled,
 * or the framework's pool runs dry. Since API 33 recycle() does nothing, so it is skipped.
 */
@Suppress("DEPRECATION")
fun AccessibilityNodeInfo?.releaseCompat() {
    if (this != null && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) recycle()
}

@Suppress("DEPRECATION")
fun List<AccessibilityWindowInfo>.releaseWindowsCompat() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) forEach { it.recycle() }
}
