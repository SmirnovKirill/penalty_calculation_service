package ru.inno_sc.penaltycalculation.api.penalty.response

import java.time.LocalDate

data class Pp392PenaltyCalculationResultDto(
  val stageNumber: Int,
  val contractNumber: String,
  val stageAmount: String,
  val calculationDate: LocalDate,
  val keyRatePercent: String,
  val reportingDelayPenalty: Pp392ReportingDelayPenaltyDto,
  val stageCompletionPenalty: Pp392StageCompletionPenaltyDto,
  val totalDaysForCalculation: List<LocalDate>,
  val totalPenalty: String,
)

data class Pp392ReportingDelayPenaltyDto(
  val initialSubmissionDaysForCalculation: List<LocalDate>,

  val grantReport: Pp392ReportRevisionDto,
  val extraBudgetReport: Pp392ReportRevisionDto,
  val technicalReport: Pp392ReportRevisionDto,
  val totalOverdueDays: List<LocalDate>,
  val totalDaysToExclude: List<LocalDate>,
  val totalDaysForCalculation: List<LocalDate>,
  val penalty: String,
)

data class Pp392ReportRevisionDto(
  val cases: List<Pp392ReportRevisionCaseDto>,
  val overdueDays: List<LocalDate>,
  val daysToExclude: List<LocalDate>,
  val daysForCalculation: List<LocalDate>,
)

data class Pp392ReportRevisionCaseDto(
  val caseNumber: Int,
  val returnedForRevisionDate: LocalDate,
  val plannedSubmissionDate: LocalDate,
  val actualSubmissionDate: LocalDate,
  val remarksCorrected: Boolean,
  val overdueDays: List<LocalDate>,
  val daysToExclude: List<LocalDate>,
  val daysForCalculation: List<LocalDate>,
)

data class Pp392StageCompletionPenaltyDto(
  val overdueDays: List<LocalDate>,
  val penalty: String,
)
