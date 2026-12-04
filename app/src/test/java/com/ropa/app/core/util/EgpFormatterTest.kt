package com.ropa.app.core.util

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Design rules (Changelog 4:8): EGP first, Latin numerals with grouping and
 * exactly two decimals in BOTH languages.
 */
class EgpFormatterTest {

    @Test
    fun `amount keeps two decimals and thousands grouping`() {
        assertThat(EgpFormatter.amount(1299.0)).isEqualTo("1,299.00")
        assertThat(EgpFormatter.amount(0.0)).isEqualTo("0.00")
        assertThat(EgpFormatter.amount(1234567.5)).isEqualTo("1,234,567.50")
    }

    @Test
    fun `amount rounds half up to two decimals`() {
        // 0.125 is exact in binary, so HALF_UP rounding is deterministic.
        assertThat(EgpFormatter.amount(0.125)).isEqualTo("0.13")
        assertThat(EgpFormatter.amount(0.124)).isEqualTo("0.12")
        assertThat(EgpFormatter.amount(99.999)).isEqualTo("100.00")
    }

    @Test
    fun `negative amounts keep the sign`() {
        assertThat(EgpFormatter.amount(-50.0)).isEqualTo("-50.00")
    }

    @Test
    fun `english format puts the currency token first`() {
        val value = EgpFormatter.format(1299.0, currency = "EGP", arabic = false)
        assertThat(value).isEqualTo("EGP 1,299.00")
    }

    @Test
    fun `arabic format puts the currency token last`() {
        val value = EgpFormatter.format(1299.0, currency = "ج.م", arabic = true)
        assertThat(value).isEqualTo("1,299.00 ج.م")
    }

    @Test
    fun `quantity never shows decimals`() {
        assertThat(EgpFormatter.quantity(3)).isEqualTo("3")
    }
}
