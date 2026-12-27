package io.github.dhiraj_j_s.minimalsf.extended

import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.CountDownTimer
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.Window
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * A warning that looks like MinimalSF's own dialogs (its MinimalDialog.confirm: same frame, sizes and
 * colours, dark theme). The [go] button only works after 5 seconds, so there's time to read it.
 */
class WarningDialog(context: Context, title: String, message: String, private val go: String,
                    private val onGo: () -> Unit) : Dialog(context) {

    private val goButton = button(go) { dismiss(); onGo() }
    private val timer = object : CountDownTimer(5_000, 1_000) {
        override fun onTick(left: Long) { goButton.text = "$go (${(left + 999) / 1000})" }
        override fun onFinish() { goButton.text = go; goButton.setTextColor(OPTION); goButton.isEnabled = true }
    }

    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply { setColor(Color.BLACK); setStroke(dp(1), Color.parseColor("#FF444444")) }
            setPadding(dp(1), dp(1), dp(1), dp(1)) // keeps ripples inside the border
            addView(text(title, 14f, Color.WHITE).apply { setPadding(dp(20), dp(16), dp(20), dp(12)) })
            addView(divider(), MATCH_PARENT, dp(1))
            // Scrolls when it's taller than half the screen, so it can't push the buttons off
            addView(object : ScrollView(context) {
                override fun onMeasure(w: Int, h: Int) =
                    super.onMeasure(w, MeasureSpec.makeMeasureSpec(resources.displayMetrics.heightPixels / 2, MeasureSpec.AT_MOST))
            }.apply {
                addView(text(message, 13f, MainActivity.TEXT).apply {
                    setPadding(dp(20), dp(16), dp(20), dp(16)); setLineSpacing(dp(4).toFloat(), 1f)
                })
            })
            addView(divider(), MATCH_PARENT, dp(1))
            addView(LinearLayout(context).apply {
                addView(button("cancel") { cancel() }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
                addView(divider(), dp(1), MATCH_PARENT)
                addView(goButton, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            })
        })
        window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(dp(300).coerceAtMost((context.resources.displayMetrics.widthPixels * 0.9f).toInt()), WRAP_CONTENT)
            setWindowAnimations(android.R.style.Animation_Dialog)
            setDimAmount(0.75f)
        }
        goButton.isEnabled = false
        goButton.setTextColor(MainActivity.GREY)
    }

    override fun onStart() { super.onStart(); timer.start() }
    override fun onStop() { timer.cancel(); super.onStop() }

    private fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), context.resources.displayMetrics).toInt()
    private fun divider() = View(context).apply { setBackgroundColor(MainActivity.DIVIDER) }
    private fun text(s: String, sp: Float, color: Int) = TextView(context).apply {
        text = s; textSize = sp; setTextColor(color); typeface = MainActivity.MONO
    }

    private fun button(label: String, onClick: () -> Unit) = text(label, 12f, OPTION).apply {
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(14), dp(8), dp(14))
        background = RippleDrawable(ColorStateList.valueOf(Color.parseColor("#33FFFFFF")), null, ColorDrawable(Color.WHITE))
        isFocusable = true
        filterTouchesWhenObscured = true // no tapjacking
        setOnClickListener { onClick() }
    }

    private companion object { val OPTION = Color.parseColor("#FFDDDDDD") }
}
