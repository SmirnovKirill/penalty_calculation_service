package ru.inno_sc.penaltycalculation.service.domain.calculation

import java.math.BigDecimal
import java.time.LocalDate

data class ReportingDelayPenalty(
  val reportPlannedSubmissionDate: LocalDate,
  val reportActualSubmissionDate: LocalDate,
  val initialSubmissionDaysForCalculation: List<LocalDate>,

  val grantReport: ReportInfo,
  val extraBudgetReport: ReportInfo,
  val technicalReport: ReportInfo,

  val totalOverdueDays: List<LocalDate>,
  val totalDaysToExclude: List<LocalDate>,
  val totalDaysForCalculation: List<LocalDate>,
  val penalty: BigDecimal,

  val totalOverdueDaysRevisionsOnly: List<LocalDate>,
  val totalDaysToExcludeRevisionsOnly: List<LocalDate>,
  val totalDaysForCalculationRevisionsOnly: List<LocalDate>,
) {
  val reportsByType = mapOf(
    ReportType.GRANT to grantReport,
    ReportType.EXTRA_BUDGET to extraBudgetReport,
    ReportType.TECHNICAL to technicalReport,
  )
}

enum class ReportType { GRANT, EXTRA_BUDGET, TECHNICAL }
