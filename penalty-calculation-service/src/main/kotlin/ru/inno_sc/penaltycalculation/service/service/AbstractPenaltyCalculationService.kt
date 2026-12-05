package ru.inno_sc.penaltycalculation.service.service

import java.math.BigDecimal
import java.time.LocalDate
import ru.inno_sc.penaltycalculation.api.penalty.request.DaysToExcludeDto
import ru.inno_sc.penaltycalculation.api.penalty.request.ReportCaseDto
import ru.inno_sc.penaltycalculation.service.domain.calculation.ReportRevisionCase

abstract class AbstractPenaltyCalculationService(
  private val reportRevisionPlannedDateService: ReportRevisionPlannedDateService,
) {
  protected fun calculateReportRevisionCase(
    cases: List<ReportCaseDto>,
    daysToExclude: Set<LocalDate>,
  ): List<ReportRevisionCase> {
    val result = mutableListOf<ReportRevisionCase>()
    for ((returnedForRevisionDate, actualSubmissionDate, remarksCorrected) in cases) {
      val previous = result.lastOrNull()
      val caseNumber = when {
        previous == null -> 1
        previous.remarksCorrected -> previous.caseNumber + 1
        else -> previous.caseNumber
      }
      val plannedSubmissionDate = if (previous != null && !previous.remarksCorrected) {
        // Неисправленная попытка не завершает кейс и не даёт нового срока.
        previous.plannedSubmissionDate
      } else {
        reportRevisionPlannedDateService.getReportRevisionPlannedDate(returnedForRevisionDate, caseNumber)
      }
      val overdueDays = getCalendarOverdueDays(plannedSubmissionDate, actualSubmissionDate)
      val daysForCalculation = overdueDays.filterNot { it in daysToExclude }
      result += ReportRevisionCase(
        caseNumber = caseNumber,
        returnedForRevisionDate = returnedForRevisionDate,
        plannedSubmissionDate = plannedSubmissionDate,
        actualSubmissionDate = actualSubmissionDate,
        remarksCorrected = remarksCorrected,
        overdueDays = overdueDays,
        daysToExclude = overdueDays.filter { it in daysToExclude },
        daysForCalculation = daysForCalculation,
      )
    }
    return result
  }

  protected fun getCalendarOverdueDays(planned: LocalDate, actual: LocalDate): List<LocalDate> = if (actual.isAfter(planned)) {
    planned.plusDays(1).datesUntil(actual.plusDays(1)).toList()
  } else {
    emptyList()
  }

  protected fun getDaysToExclude(daysToExclude: DaysToExcludeDto): List<LocalDate> {
    val daysFromRanges = daysToExclude.dayRanges.flatMap { it.startDate.datesUntil(it.endDate.plusDays(1)).toList() }
    return (daysToExclude.days + daysFromRanges).distinct()
  }

  protected companion object {
    val PENALTY_DIVISOR = BigDecimal("30000")
    const val MONEY_SCALE = 2
  }
}
