package ru.inno_sc.penaltycalculation.service.domain.calculation.pp392

import java.math.BigDecimal
import java.time.LocalDate

data class Pp392ReportingDelayPenalty(
  val reportPlannedSubmissionDate: LocalDate,
  val reportActualSubmissionDate: LocalDate,
  val initialSubmissionDaysForCalculation: List<LocalDate>,

  val grantReport: Pp392ReportInfo,
  val extraBudgetReport: Pp392ReportInfo,
  val technicalReport: Pp392ReportInfo,

  val totalOverdueDays: List<LocalDate>,
  val totalDaysToExclude: List<LocalDate>,
  val totalDaysForCalculation: List<LocalDate>,
  val penalty: BigDecimal,

  val totalOverdueDaysRevisionsOnly: List<LocalDate>,
  val totalDaysToExcludeRevisionsOnly: List<LocalDate>,
  val totalDaysForCalculationRevisionsOnly: List<LocalDate>,
) {
  val reportsByType = mapOf(
    Pp392ReportType.GRANT to grantReport,
    Pp392ReportType.EXTRA_BUDGET to extraBudgetReport,
    Pp392ReportType.TECHNICAL to technicalReport,
  )
}

enum class Pp392ReportType { GRANT, EXTRA_BUDGET, TECHNICAL }
