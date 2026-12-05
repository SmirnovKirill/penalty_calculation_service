package ru.inno_sc.penaltycalculation.service.converter

import ru.inno_sc.penaltycalculation.api.penalty.response.Pp392PenaltyCalculationResultDto
import ru.inno_sc.penaltycalculation.api.penalty.response.Pp392ReportRevisionCaseDto
import ru.inno_sc.penaltycalculation.api.penalty.response.Pp392ReportRevisionDto
import ru.inno_sc.penaltycalculation.api.penalty.response.Pp392ReportingDelayPenaltyDto
import ru.inno_sc.penaltycalculation.api.penalty.response.Pp392StageCompletionPenaltyDto
import ru.inno_sc.penaltycalculation.service.config.CommonConfig.Companion.DATE_FORMATTER
import ru.inno_sc.penaltycalculation.service.domain.calculation.pp392.Pp392PenaltyCalculationResult
import ru.inno_sc.penaltycalculation.service.domain.calculation.pp392.Pp392ReportInfo
import ru.inno_sc.penaltycalculation.service.util.MoneyUtils

fun Pp392PenaltyCalculationResult.toDto(): Pp392PenaltyCalculationResultDto = Pp392PenaltyCalculationResultDto(
  stageNumber = stageNumber,
  contractNumber = contractNumber,
  stageAmount = MoneyUtils.formatMoney(stageAmount),
  calculationDate = calculationDate.format(DATE_FORMATTER),
  keyRatePercent = "${keyRatePercent.stripTrailingZeros().toPlainString()}%",
  reportingDelayPenalty = Pp392ReportingDelayPenaltyDto(
    initialSubmissionDaysForCalculation = reportingDelayPenalty.initialSubmissionDaysForCalculation,
    grantReport = reportingDelayPenalty.grantReport.toDto(),
    extraBudgetReport = reportingDelayPenalty.extraBudgetReport.toDto(),
    technicalReport = reportingDelayPenalty.technicalReport.toDto(),
    totalOverdueDays = reportingDelayPenalty.totalOverdueDays,
    totalDaysToExclude = reportingDelayPenalty.totalDaysToExclude,
    totalDaysForCalculation = reportingDelayPenalty.totalDaysForCalculation,
    penalty = MoneyUtils.formatMoney(reportingDelayPenalty.penalty),
  ),
  stageCompletionPenalty = Pp392StageCompletionPenaltyDto(
    overdueDays = stageCompletionPenalty.overdueDays,
    penalty = MoneyUtils.formatMoney(stageCompletionPenalty.penalty),
  ),
  totalDaysForCalculation = totalDaysForCalculation,
  totalPenalty = MoneyUtils.formatMoney(totalPenalty),
)

private fun Pp392ReportInfo.toDto() = Pp392ReportRevisionDto(
  cases = cases.map { case ->
    Pp392ReportRevisionCaseDto(
      caseNumber = case.caseNumber,
      returnedForRevisionDate = case.returnedForRevisionDate.format(DATE_FORMATTER),
      plannedSubmissionDate = case.plannedSubmissionDate.format(DATE_FORMATTER),
      actualSubmissionDate = case.actualSubmissionDate.format(DATE_FORMATTER),
      remarksCorrected = case.remarksCorrected,
      overdueDays = case.overdueDays,
      daysToExclude = case.daysToExclude,
      daysForCalculation = case.daysForCalculation,
    )
  },
  overdueDays = overdueDaysRevisionsOnly,
  daysToExclude = daysToExcludeRevisionsOnly,
  daysForCalculation = daysForCalculationRevisionsOnly,
)
