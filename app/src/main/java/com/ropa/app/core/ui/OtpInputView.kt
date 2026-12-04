package com.ropa.app.core.ui

import android.content.Context
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.LayoutInflater
import android.widget.LinearLayout
import androidx.appcompat.widget.AppCompatEditText
import com.ropa.app.R

/**
 * Four-box OTP input (Figma screen 06 "OTP - رمز التحقق", node 171:1282).
 * Auto-advances, backspace steps back, digits only, notifies on change.
 */
class OtpInputView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val boxes: List<AppCompatEditText>

    var onCodeChanged: ((String) -> Unit)? = null

    val code: String
        get() = boxes.joinToString("") { it.text?.toString().orEmpty() }

    init {
        orientation = HORIZONTAL
        LayoutInflater.from(context).inflate(R.layout.view_otp_input, this, true)
        boxes = listOf(
            findViewById(R.id.box_1),
            findViewById(R.id.box_2),
            findViewById(R.id.box_3),
            findViewById(R.id.box_4),
        )
        boxes.forEachIndexed { index, box ->
            box.filters = arrayOf(InputFilter.LengthFilter(1))
            box.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    val text = s?.toString().orEmpty()
                    if (text.isNotEmpty() && index < boxes.lastIndex) {
                        boxes[index + 1].requestFocus()
                    }
                    setError(false)
                    onCodeChanged?.invoke(code)
                }
            })
            box.setOnKeyListener { _, keyCode, event ->
                val isBackspace = keyCode == KeyEvent.KEYCODE_DEL &&
                    event.action == KeyEvent.ACTION_UP
                if (isBackspace && box.text.isNullOrEmpty() && index > 0) {
                    boxes[index - 1].text?.clear()
                    boxes[index - 1].requestFocus()
                    onCodeChanged?.invoke(code)
                    true
                } else {
                    false
                }
            }
        }
    }

    fun setCode(value: String) {
        val digits = value.filter { it.isDigit() }.take(boxes.size)
        boxes.forEachIndexed { i, box ->
            val char = digits.getOrNull(i)?.toString().orEmpty()
            if (box.text?.toString() != char) {
                box.setText(char)
            }
        }
    }

    fun clear() = setCode("")

    fun setEnabledState(enabled: Boolean) {
        boxes.forEach { it.isEnabled = enabled }
    }

    /** Highlights every box with the error stroke (Figma input error state). */
    fun setError(hasError: Boolean) {
        boxes.forEach { box ->
            box.setBackgroundResource(
                if (hasError) R.drawable.bg_otp_box_error else R.drawable.bg_otp_box,
            )
        }
    }

    fun focusFirst() {
        boxes.firstOrNull()?.requestFocus()
    }
}
