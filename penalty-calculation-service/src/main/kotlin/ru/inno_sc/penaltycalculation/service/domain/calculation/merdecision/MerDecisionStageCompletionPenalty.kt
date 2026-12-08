package ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision

import java.math.BigDecimal
import java.time.LocalDate

data class MerDecisionStageCompletionPenalty(
  val plannedCompletionDate: LocalDate,
  val actualCompletionDate: LocalDate,
  val overdueDays: List<LocalDate>,
  val keyRatesByDay: Map<LocalDate, BigDecimal>,
  val penalty: BigDecimal,
) {
  val keyRatePercentSum: BigDecimal = keyRatesByDay.values.sumOf { it }
}
