package ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision

import java.math.BigDecimal
import java.time.LocalDate

data class MerDecisionPenaltyCalculationResult(
  val stageNumber: Int,
  val contractNumber: String,
  val stageAmount: BigDecimal,
  val calculationDate: LocalDate,
  val keyRatePercent: BigDecimal,
  val reportingDelayPenalty: MerDecisionReportingDelayPenalty,
  val stageCompletionPenalty: MerDecisionStageCompletionPenalty,
  val totalDaysForCalculation: List<LocalDate>,
  val totalPenalty: BigDecimal,
)
