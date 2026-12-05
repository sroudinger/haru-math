package com.haru.math.data.local

import androidx.room.migration.Migration

/**
 * Migraciones explícitas de Haru. Nunca se usa `fallbackToDestructiveMigration()`:
 * los datos de un niño no se borran silenciosamente al cambiar el esquema.
 *
 * El esquema publicado inicial es la versión 1, así que todavía no existe ninguna
 * migración. Cuando el esquema cambie, se añade aquí el `Migration(n, n+1)`
 * correspondiente y se registra en [ALL]; Room validará el esquema resultante.
 */
object HaruMigrations {

    val ALL: Array<Migration> = emptyArray()
}
