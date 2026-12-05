package ru.inno_sc.penaltycalculation.api.penalty.request

import java.math.BigDecimal
import java.time.LocalDate

data class Pp392CalculatePenaltyRequestDto(
  val formatVersion: Int,
  val stageNumber: Int,
  val contractNumber: String,
  val stageAmount: BigDecimal,
  val calculationDate: LocalDate,
  val reportPlannedSubmissionDate: LocalDate,
  val reportActualSubmissionDate: LocalDate,
  val grantReport: Pp392GrantReportDto,
  val extraBudgetReport: Pp392ExtraBudgetReportDto,
  val technicalReport: Pp392TechnicalReportDto
)

data class Pp392GrantReportDto(
  val cases: List<ReportCaseDto>,
  val reportApprovalDate: LocalDate,
  val daysToExclude: DaysToExcludeDto
)

data class Pp392ExtraBudgetReportDto(
  val cases: List<ReportCaseDto>,
  val reportApprovalDate: LocalDate,
  val daysToExclude: DaysToExcludeDto
)

data class Pp392TechnicalReportDto(
  val cases: List<ReportCaseDto>,
  val reportApprovalDate: LocalDate,
  val plannedCompletionDate: LocalDate,
  val actualCompletionDate: LocalDate,
  val daysToExclude: DaysToExcludeDto
)
