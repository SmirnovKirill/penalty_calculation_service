package ru.inno_sc.penaltycalculation.service.domain.calculation

import java.math.BigDecimal
import java.time.LocalDate

data class StageCompletionPenalty(
  val plannedCompletionDate: LocalDate,
  val actualCompletionDate: LocalDate,
  val overdueDays: List<LocalDate>,
  val penalty: BigDecimal,
)
