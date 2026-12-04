package com.ropa.app.core.util

import android.content.res.Resources
import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import java.util.Locale

/** View visibility helpers - no business logic lives here. */
fun View.show() { visibility = View.VISIBLE }
fun View.hide() { visibility = View.GONE }

/** EGP amount on a TextView: locale-aware, latin numerals, 2 decimals. */
fun TextView.setEgp(amount: Double) {
    val arabic = Resources.getSystem().configuration.locales.get(0).language == "ar"
    val currency = context.getString(com.ropa.app.R.string.currency_egp)
    text = EgpFormatter.format(amount, currency, arabic)
}

fun String.isArabicLocale(): Boolean = Locale.getDefault().language == "ar"

/** TextWatcher helper for form fields (no logic, just change reporting). */
fun android.widget.TextView.doAfterTextChanged(on: (String) -> Unit) {
    addTextChangedListener(object : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
        override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
        override fun afterTextChanged(s: android.text.Editable?) {
            on(s?.toString().orEmpty())
        }
    })
}

/** Simple null-safe "is not empty" for form fields. */
fun String?.isBlankOrNull(): Boolean = this == null || this.isBlank()
