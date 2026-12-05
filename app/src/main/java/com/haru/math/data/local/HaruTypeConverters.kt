package com.haru.math.data.local

import androidx.room.TypeConverter

/** Convierte listas simples de etiquetas a texto para SQLite sin perder orden. */
class HaruTypeConverters {

    @TypeConverter
    fun fromStringList(value: List<String>?): String =
        value.orEmpty().joinToString(SEPARATOR)

    @TypeConverter
    fun toStringList(value: String?): List<String> =
        value.orEmpty().split(SEPARATOR).filter { it.isNotBlank() }

    private companion object {
        const val SEPARATOR = "\u001F"
    }
}
