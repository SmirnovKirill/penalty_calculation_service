package ru.inno_sc.penaltycalculation.service.domain.calculation

import java.math.BigDecimal
import java.time.LocalDate

data class PenaltyCalculationResult(
  val stageNumber: Int,
  val contractNumber: String,
  val stageAmount: BigDecimal,
  val calculationDate: LocalDate,
  val keyRatePercent: BigDecimal,
  val reportingDelayPenalty: ReportingDelayPenalty,
  val stageCompletionPenalty: StageCompletionPenalty,
  val totalDaysForCalculation: List<LocalDate>,
  val totalPenalty: BigDecimal,
)
