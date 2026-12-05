package ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision

import java.time.LocalDate
import ru.inno_sc.penaltycalculation.service.domain.calculation.ReportRevisionCase

data class MerDecisionReportInfo(
  val reportApprovalDate: LocalDate,
  val cases: List<ReportRevisionCase>,
  val totalOverdueDays: List<LocalDate>,
  val totalDaysToExclude: List<LocalDate>,
  val totalDaysForCalculation: List<LocalDate>,

  val overdueDaysRevisionsOnly: List<LocalDate>,
  val daysToExcludeRevisionsOnly: List<LocalDate>,
  val daysForCalculationRevisionsOnly: List<LocalDate>,
)
