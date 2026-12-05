package ru.inno_sc.penaltycalculation.api.penalty.request

import java.time.LocalDate

data class DaysToExcludeDto(
  val days: List<LocalDate> = emptyList(),
  val dayRanges: List<DayRangeDto> = emptyList(),
)

data class DayRangeDto(
  val startDate: LocalDate,
  val endDate: LocalDate,
)
