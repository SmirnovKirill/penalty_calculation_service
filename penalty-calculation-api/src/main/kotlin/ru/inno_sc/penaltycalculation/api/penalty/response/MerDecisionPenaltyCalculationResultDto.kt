package ru.inno_sc.penaltycalculation.api.penalty.response

import java.time.LocalDate

data class MerDecisionPenaltyCalculationResultDto(
  val stageNumber: Int,
  val contractNumber: String,
  val stageAmount: String,
  val calculationDate: LocalDate,
  val reportingDelayPenalty: MerDecisionReportingDelayPenaltyDto,
  val stageCompletionPenalty: MerDecisionStageCompletionPenaltyDto,
  val totalDaysForCalculation: List<LocalDate>,
  val totalPenalty: String,
)

data class MerDecisionReportingDelayPenaltyDto(
  val initialSubmissionDaysForCalculation: List<LocalDate>,

  val grantReport: MerDecisionReportRevisionDto,
  val extraBudgetReport: MerDecisionReportRevisionDto,
  val technicalReport: MerDecisionReportRevisionDto,
  val totalOverdueDays: List<LocalDate>,
  val totalDaysToExclude: List<LocalDate>,
  val totalDaysForCalculation: List<LocalDate>,
  val keyRatePeriods: List<MerDecisionKeyRatePeriodDto>,
  val penalty: String,
)

data class MerDecisionReportRevisionDto(
  val cases: List<MerDecisionReportRevisionCaseDto>,
  val overdueDays: List<LocalDate>,
  val daysToExclude: List<LocalDate>,
  val daysForCalculation: List<LocalDate>,
)

data class MerDecisionReportRevisionCaseDto(
  val caseNumber: Int,
  val returnedForRevisionDate: LocalDate,
  val plannedSubmissionDate: LocalDate,
  val actualSubmissionDate: LocalDate,
  val remarksCorrected: Boolean,
  val overdueDays: List<LocalDate>,
  val daysToExclude: List<LocalDate>,
  val daysForCalculation: List<LocalDate>,
)

data class MerDecisionStageCompletionPenaltyDto(
  val overdueDays: List<LocalDate>,
  val keyRatePeriods: List<MerDecisionKeyRatePeriodDto>,
  val penalty: String,
)

data class MerDecisionKeyRatePeriodDto(
  val startDate: LocalDate,
  val endDate: LocalDate,
  val dayCount: Int,
  val keyRatePercent: String,
)
