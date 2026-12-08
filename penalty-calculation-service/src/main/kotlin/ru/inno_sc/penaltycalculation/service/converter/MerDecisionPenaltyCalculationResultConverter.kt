package ru.inno_sc.penaltycalculation.service.converter

import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionPenaltyCalculationResultDto
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionReportRevisionCaseDto
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionReportRevisionDto
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionReportingDelayPenaltyDto
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionStageCompletionPenaltyDto
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionPenaltyCalculationResult
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionReportInfo
import ru.inno_sc.penaltycalculation.service.util.MoneyUtils

fun MerDecisionPenaltyCalculationResult.toDto(): MerDecisionPenaltyCalculationResultDto = MerDecisionPenaltyCalculationResultDto(
  stageNumber = stageNumber,
  contractNumber = contractNumber,
  stageAmount = MoneyUtils.formatMoney(stageAmount),
  calculationDate = calculationDate,
  keyRatePercent = "${keyRatePercent.stripTrailingZeros().toPlainString()}%",
  reportingDelayPenalty = MerDecisionReportingDelayPenaltyDto(
    initialSubmissionDaysForCalculation = reportingDelayPenalty.initialSubmissionDaysForCalculation,
    grantReport = reportingDelayPenalty.grantReport.toDto(),
    extraBudgetReport = reportingDelayPenalty.extraBudgetReport.toDto(),
    technicalReport = reportingDelayPenalty.technicalReport.toDto(),
    totalOverdueDays = reportingDelayPenalty.totalOverdueDays,
    totalDaysToExclude = reportingDelayPenalty.totalDaysToExclude,
    totalDaysForCalculation = reportingDelayPenalty.totalDaysForCalculation,
    penalty = MoneyUtils.formatMoney(reportingDelayPenalty.penalty),
  ),
  stageCompletionPenalty = MerDecisionStageCompletionPenaltyDto(
    overdueDays = stageCompletionPenalty.overdueDays,
    penalty = MoneyUtils.formatMoney(stageCompletionPenalty.penalty),
  ),
  totalDaysForCalculation = totalDaysForCalculation,
  totalPenalty = MoneyUtils.formatMoney(totalPenalty),
)

private fun MerDecisionReportInfo.toDto() = MerDecisionReportRevisionDto(
  cases = cases.map { case ->
    MerDecisionReportRevisionCaseDto(
      caseNumber = case.caseNumber,
      returnedForRevisionDate = case.returnedForRevisionDate,
      plannedSubmissionDate = case.plannedSubmissionDate,
      actualSubmissionDate = case.actualSubmissionDate,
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
