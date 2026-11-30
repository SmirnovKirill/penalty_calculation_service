package ru.inno_sc.penaltycalculation.service.util

import java.time.LocalDate

object DateUtils {
  fun getConsecutivePeriods(days: List<LocalDate>): List<Pair<LocalDate, LocalDate>> {
    if (days.isEmpty()) {
      return emptyList()
    }

    days.zipWithNext().forEach { (previous, next) ->
      require(previous.isBefore(next)) {
        "Нарушены даты"
      }
    }

    return buildList {
      var currentStart = days.first()
      var currentEnd = currentStart

      for (day in days.drop(1)) {
        if (day != currentEnd.plusDays(1)) {
          add(currentStart to currentEnd)
          currentStart = day
        }
        currentEnd = day
      }

      add(currentStart to currentEnd)
    }
  }
}
