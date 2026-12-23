package com.metrolist.shared.db

import androidx.room3.RoomDatabase
import java.io.File

/** The desktop's driver goes through JDBC, ours through SQLitePCLRaw. */
internal fun JdbcSQLiteDriver() =
    androidx.sqlite.driver.bundled.BundledSQLiteDriver()

internal fun getDesktopDatabaseBuilder(dbFile: File): RoomDatabase.Builder<MusicDatabase> = getDatabaseBuilder(dbFile.absolutePath)
