package ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision

import java.math.BigDecimal
import java.time.LocalDate

data class MerDecisionReportingDelayPenalty(
  val reportPlannedSubmissionDate: LocalDate,
  val reportActualSubmissionDate: LocalDate,
  val initialSubmissionDaysForCalculation: List<LocalDate>,

  val grantReport: MerDecisionReportInfo,
  val extraBudgetReport: MerDecisionReportInfo,
  val technicalReport: MerDecisionReportInfo,

  val totalOverdueDays: List<LocalDate>,
  val totalDaysToExclude: List<LocalDate>,
  val totalDaysForCalculation: List<LocalDate>,
  val keyRatesByDay: Map<LocalDate, BigDecimal>,
  val penalty: BigDecimal,

  val totalOverdueDaysRevisionsOnly: List<LocalDate>,
  val totalDaysToExcludeRevisionsOnly: List<LocalDate>,
  val totalDaysForCalculationRevisionsOnly: List<LocalDate>,
) {
  val keyRatePercentSum: BigDecimal = keyRatesByDay.values.sumOf { it }

  val reportsByType = mapOf(
    MerDecisionReportType.GRANT to grantReport,
    MerDecisionReportType.EXTRA_BUDGET to extraBudgetReport,
    MerDecisionReportType.TECHNICAL to technicalReport,
  )
}

enum class MerDecisionReportType { GRANT, EXTRA_BUDGET, TECHNICAL }
