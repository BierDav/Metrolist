package com.metrolist.shared.db

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READONLY
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** [context] is the file, as on iOS. */
actual fun getDatabaseBuilder(context: Any?): RoomDatabase.Builder<MusicDatabase> {
    val path = context as? String ?: System.IO.Path.Combine(Metro.Host.DataDirectory, "metrolist.db")
    if (System.IO.File.Exists(path)) {
        val version =
            runCatching {
                BundledSQLiteDriver().open(path, SQLITE_OPEN_READONLY).use { connection ->
                    connection.prepare("PRAGMA user_version").use { if (it.step()) it.getLong(0).toInt() else null }
                }
            }.getOrNull()
        version?.let(::checkDatabaseVersion)
    }
    return Room
        .databaseBuilder<MusicDatabase>(name = path, factory = MusicDatabaseConstructor::initialize)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .addCallback(LegacyUserLyricsRecovery)
        .addCallback(SongPlayTimeRecovery)
        .addMigrations(*DATABASE_MIGRATIONS)
}

private val MONTHS =
    listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

/** English only: the other platforms take the words from ICU, which .NET doesn't offer to programs. */
internal actual fun parseYouTubeHistoryDate(
    text: String,
    now: Long,
    language: String,
): RemoteHistoryDate? {
    if (language.substringBefore('-') != "en") return null
    val zone = TimeZone.currentSystemDefault()
    val today = Instant.fromEpochMilliseconds(now).toLocalDateTime(zone).date
    val heading = text.trim().lowercase()
    val (start, end) =
        when (heading) {
            "today" -> {
                today to today
            }

            "yesterday" -> {
                today.minus(DatePeriod(days = 1)).let { it to it }
            }

            "this week", "last week" -> {
                val first = today.minus(DatePeriod(days = (today.dayOfWeek.ordinal + 1) % 7 + if (heading == "last week") 7 else 0))
                first to first.plus(DatePeriod(days = 6))
            }

            else -> {
                val month = MONTHS.indexOfFirst { it.equals(heading.substringBefore(' '), ignoreCase = true) }
                val year = heading.substringAfter(' ', "").toIntOrNull()
                if (month < 0 || year == null) return null
                val first = LocalDate(year, month + 1, 1)
                first to first.plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1))
            }
        }
    val startMs = start.atStartOfDayIn(zone).toEpochMilliseconds()
    if (startMs !in 1..now) return null

    fun label(date: LocalDate) = MONTHS[date.month.ordinal].take(3) + " " + date.day
    return RemoteHistoryDate(startMs, if (start == end) label(start) else label(start) + " – " + label(end))
}
