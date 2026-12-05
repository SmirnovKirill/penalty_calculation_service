package ru.inno_sc.penaltycalculation.service.domain.calculation.pp392

import java.math.BigDecimal
import java.time.LocalDate

data class Pp392StageCompletionPenalty(
  val plannedCompletionDate: LocalDate,
  val actualCompletionDate: LocalDate,
  val overdueDays: List<LocalDate>,
  val penalty: BigDecimal,
)
