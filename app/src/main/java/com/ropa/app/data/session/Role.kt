package com.ropa.app.data.session

/**
 * Roles route the user to one of three navigation graphs (brief requirement).
 * The role always comes from the backend (JWT claim / profiles table) -
 * never from anything the client UI invents.
 */
enum class Role(val key: String) {
    USER("user"),
    ADMIN("admin"),
    SUPER_ADMIN("super_admin");

    companion object {
        fun fromKey(value: String?): Role = entries.firstOrNull {
            it.key.equals(value, ignoreCase = true)
        } ?: USER
    }
}
