package ru.inno_sc.penaltycalculation.service.domain.calculation.pp392

import java.math.BigDecimal
import java.time.LocalDate

data class Pp392PenaltyCalculationResult(
  val stageNumber: Int,
  val contractNumber: String,
  val stageAmount: BigDecimal,
  val calculationDate: LocalDate,
  val keyRatePercent: BigDecimal,
  val reportingDelayPenalty: Pp392ReportingDelayPenalty,
  val stageCompletionPenalty: Pp392StageCompletionPenalty,
  val totalDaysForCalculation: List<LocalDate>,
  val totalPenalty: BigDecimal,
)
