package ru.inno_sc.penaltycalculation.service.domain.calculation

import java.time.LocalDate

data class ReportInfo(
  val reportApprovalDate: LocalDate,
  val cases: List<ReportRevisionCase>,
  val totalOverdueDays: List<LocalDate>,
  val totalDaysToExclude: List<LocalDate>,
  val totalDaysForCalculation: List<LocalDate>,

  val overdueDaysRevisionsOnly: List<LocalDate>,
  val daysToExcludeRevisionsOnly: List<LocalDate>,
  val daysForCalculationRevisionsOnly: List<LocalDate>,
)

data class ReportRevisionCase(
  val caseNumber: Int,
  val returnedForRevisionDate: LocalDate,
  val plannedSubmissionDate: LocalDate,
  val actualSubmissionDate: LocalDate,
  val remarksCorrected: Boolean,
  val overdueDays: List<LocalDate>,
  val daysToExclude: List<LocalDate>,
  val daysForCalculation: List<LocalDate>
)
