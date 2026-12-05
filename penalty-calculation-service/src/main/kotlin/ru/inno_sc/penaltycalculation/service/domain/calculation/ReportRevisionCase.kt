package ru.inno_sc.penaltycalculation.service.domain.calculation

import java.time.LocalDate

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
