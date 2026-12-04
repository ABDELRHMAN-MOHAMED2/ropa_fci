package com.ropa.app.core.util

/**
 * Shared money rules for the cart, checkout and orders so every screen
 * shows exactly the same numbers (free shipping over EGP 1,500 - design
 * copy in policy_body_shipping).
 */
object Pricing {

    const val FREE_SHIPPING_THRESHOLD = 1_500.0
    const val SHIPPING_FEE = 50.0

    /** EGP 0 at/above the threshold, otherwise the flat EGP 50 fee. */
    fun shipping(subtotal: Double): Double =
        if (subtotal >= FREE_SHIPPING_THRESHOLD) 0.0 else SHIPPING_FEE

    fun total(subtotal: Double): Double = subtotal + shipping(subtotal)
}
