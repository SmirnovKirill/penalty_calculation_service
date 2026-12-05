package ru.inno_sc.penaltycalculation.api.penalty.request

import java.math.BigDecimal
import java.time.LocalDate

data class MerDecisionCalculatePenaltyRequestDto(
  val formatVersion: Int,
  val stageNumber: Int,
  val contractNumber: String,
  val stageAmount: BigDecimal,
  val calculationDate: LocalDate,
  val reportPlannedSubmissionDate: LocalDate,
  val reportActualSubmissionDate: LocalDate,
  val grantReport: MerDecisionGrantReportDto,
  val extraBudgetReport: MerDecisionExtraBudgetReportDto,
  val technicalReport: MerDecisionTechnicalReportDto
)

data class MerDecisionGrantReportDto(
  val cases: List<ReportCaseDto>,
  val reportApprovalDate: LocalDate,
  val daysToExclude: DaysToExcludeDto
)

data class MerDecisionExtraBudgetReportDto(
  val cases: List<ReportCaseDto>,
  val reportApprovalDate: LocalDate,
  val daysToExclude: DaysToExcludeDto
)

data class MerDecisionTechnicalReportDto(
  val cases: List<ReportCaseDto>,
  val reportApprovalDate: LocalDate,
  val plannedCompletionDate: LocalDate,
  val actualCompletionDate: LocalDate,
  val daysToExclude: DaysToExcludeDto
)
