package com.ropa.app.data.local

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/** Room type converters - JSON columns stay tiny (lists only). */
class Converters {

    private val gson = Gson()

    @TypeConverter
    fun fromStringList(value: List<String>): String = gson.toJson(value)

    @TypeConverter
    fun toStringList(value: String): List<String> {
        if (value.isBlank()) return emptyList()
        return try {
            gson.fromJson(value, object : TypeToken<List<String>>() {}.type)
                ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}
