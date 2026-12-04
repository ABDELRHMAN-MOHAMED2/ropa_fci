package com.ropa.app.core.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/**
 * EGP money formatting. Design rules (Changelog 4:8):
 *  - prices are EGP-first,
 *  - numerals stay Latin ("1,299.00") in both languages,
 *  - two decimals.
 *
 * EN sample: "EGP 1,299.00"
 * AR sample: "1,299.00 ج.م"  (currency symbol comes from resources at call site)
 */
object EgpFormatter {

    private val baseLocale = Locale.ENGLISH // latin digits + grouping

    /** "1,299.00" */
    fun amount(value: Double): String {
        val bd = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP)
        val fmt = NumberFormat.getNumberInstance(baseLocale) as java.text.DecimalFormat
        fmt.applyPattern("#,##0.00")
        return fmt.format(bd)
    }

    /** "EGP 1,299.00" / "1,299.00 ج.م" - caller passes the localized currency token. */
    fun format(value: Double, currency: String, arabic: Boolean): String {
        val number = amount(value)
        return if (arabic) "$number $currency" else "$currency $number"
    }

    /** Quantity without decimals: "3" */
    fun quantity(value: Int): String = value.toString()
}
