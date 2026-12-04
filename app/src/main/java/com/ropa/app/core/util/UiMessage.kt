package com.ropa.app.core.util

import androidx.annotation.StringRes
import com.ropa.app.R

/**
 * A message that can be resolved to Arabic or English at render time.
 * Kept as a resource id + format args so no business logic ever builds
 * user-facing strings by hand.
 */
sealed interface UiMessage {

    /** Resolves the message using the current process context. */
    fun format(): String

    /** Resource-backed message (AR + EN parity guaranteed by resources). */
    data class Res(
        @StringRes val resId: Int,
        val args: List<Any> = emptyList(),
    ) : UiMessage {
        override fun format(): String {
            val ctx = AppContextHolder.get() ?: return ""
            val template = ctx.getString(resId) ?: return ""
            if (args.isEmpty()) return template
            return try {
                String.format(template, *args.toTypedArray())
            } catch (e: java.util.MissingFormatArgumentException) {
                template
            }
        }
    }

    /** Message that only exists at runtime (server hint, demo code, ...). */
    data class Raw(val text: String) : UiMessage {
        override fun format(): String = text
    }

    companion object {
        fun res(@StringRes resId: Int, vararg args: Any): UiMessage =
            Res(resId, args.toList())

        fun raw(text: String): UiMessage = Raw(text)
    }
}

/**
 * Tiny holder so [UiMessage] can resolve resources outside the UI layer
 * (repositories must never hold a Context). Set once from RopaApp.
 */
object AppContextHolder {
    @Volatile
    private var context: android.content.Context? = null

    fun set(context: android.content.Context) {
        this.context = context.applicationContext
    }

    fun get(): android.content.Context? = context
}
