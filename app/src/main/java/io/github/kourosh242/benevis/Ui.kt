package io.github.kourosh242.benevis

import android.content.Context
import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** Western digits to Persian ones; other characters are kept. */
fun toPersianDigits(text: String): String =
    String(CharArray(text.length) { i -> text[i].let { if (it in '0'..'9') '۰' + (it - '0') else it } })

/** [text] with the digits of the interface language. */
fun Context.localDigits(text: String): String =
    if (resources.getBoolean(R.bool.persian_ui)) toPersianDigits(text) else text

/** Follows the language of the strings, also on a phone set to neither Persian nor English. */
fun Context.uiLayoutDirection(): Int =
    if (resources.getBoolean(R.bool.persian_ui)) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR

/** One screen has one primary action; the others stay quiet. */
fun Button.emphasize(primary: Boolean) {
    setBackgroundResource(if (primary) R.drawable.bg_button_primary else R.drawable.bg_button_quiet)
    setTextColor(context.getColor(if (primary) R.color.on_accent else R.color.ink))
}

/** Shared header and system-bar padding (targetSdk 36 draws edge to edge). */
abstract class BaseActivity : AppCompatActivity() {

    /** String resource shown next to the back arrow, on screens that have the header. */
    protected open val headerTitle: Int = 0

    override fun setContentView(layoutResID: Int) {
        window.decorView.layoutDirection = uiLayoutDirection()
        super.setContentView(layoutResID)
        findViewById<View>(android.R.id.content).setOnApplyWindowInsetsListener { v, insets ->
            if (Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.ime() or
                        WindowInsets.Type.displayCutout(),
                )
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            } else {
                @Suppress("DEPRECATION")
                v.setPadding(
                    insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom,
                )
            }
            insets
        }
        findViewById<View?>(R.id.backButton)?.setOnClickListener { finish() }
        if (headerTitle != 0) findViewById<TextView?>(R.id.headerTitle)?.setText(headerTitle)
    }
}
