package ru.inno_sc.penaltycalculation.service.converter

import java.math.BigDecimal
import java.time.LocalDate
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionKeyRatePeriodDto
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionPenaltyCalculationResultDto
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionReportRevisionCaseDto
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionReportRevisionDto
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionReportingDelayPenaltyDto
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionStageCompletionPenaltyDto
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionPenaltyCalculationResult
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionReportInfo
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.toKeyRatePeriods
import ru.inno_sc.penaltycalculation.service.util.MoneyUtils
import ru.inno_sc.penaltycalculation.service.util.formatPlainDecimal

fun MerDecisionPenaltyCalculationResult.toDto(): MerDecisionPenaltyCalculationResultDto = MerDecisionPenaltyCalculationResultDto(
  stageNumber = stageNumber,
  contractNumber = contractNumber,
  stageAmount = MoneyUtils.formatMoney(stageAmount),
  calculationDate = calculationDate,
  reportingDelayPenalty = MerDecisionReportingDelayPenaltyDto(
    initialSubmissionDaysForCalculation = reportingDelayPenalty.initialSubmissionDaysForCalculation,
    grantReport = reportingDelayPenalty.grantReport.toDto(),
    extraBudgetReport = reportingDelayPenalty.extraBudgetReport.toDto(),
    technicalReport = reportingDelayPenalty.technicalReport.toDto(),
    totalOverdueDays = reportingDelayPenalty.totalOverdueDays,
    totalDaysToExclude = reportingDelayPenalty.totalDaysToExclude,
    totalDaysForCalculation = reportingDelayPenalty.totalDaysForCalculation,
    keyRatePeriods = reportingDelayPenalty.keyRatesByDay.toKeyRatePeriodDtos(),
    penalty = MoneyUtils.formatMoney(reportingDelayPenalty.penalty),
  ),
  stageCompletionPenalty = MerDecisionStageCompletionPenaltyDto(
    overdueDays = stageCompletionPenalty.overdueDays,
    keyRatePeriods = stageCompletionPenalty.keyRatesByDay.toKeyRatePeriodDtos(),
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

private fun Map<LocalDate, BigDecimal>.toKeyRatePeriodDtos(): List<MerDecisionKeyRatePeriodDto> = toKeyRatePeriods().map { period ->
  MerDecisionKeyRatePeriodDto(period.startDate, period.endDate, period.dayCount, formatPlainDecimal(period.keyRatePercent))
}
