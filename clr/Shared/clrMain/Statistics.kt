package com.metrolist.shared.ui.statistics

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import Metro.Host

internal actual fun statisticsFirstDayOfWeek(): DayOfWeek = DayOfWeek.entries[(Host.FirstDayOfWeek + 6) % 7]

internal actual class StatisticsFormatter actual constructor(
    languageTag: String?,
) {
    private val tag = languageTag.orEmpty()

    actual fun number(value: Long): String = Host.Number(tag, value)

    actual fun date(value: LocalDate): String = value.format("D")

    actual fun weekday(value: LocalDate): String = value.format("ddd")

    actual fun month(value: LocalDate): String = value.format("MMM")

    actual fun hour(value: Int): String = Host.Hour(tag, value)

    private fun LocalDate.format(format: String) = Host.Date(tag, year, month.number, day, format)
}
