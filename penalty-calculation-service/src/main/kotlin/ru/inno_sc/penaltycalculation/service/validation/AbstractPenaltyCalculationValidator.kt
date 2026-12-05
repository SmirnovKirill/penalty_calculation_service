package ru.inno_sc.penaltycalculation.service.validation

import java.time.LocalDate
import ru.inno_sc.penaltycalculation.api.penalty.request.DaysToExcludeDto
import ru.inno_sc.penaltycalculation.api.penalty.request.ReportCaseDto
import ru.inno_sc.penaltycalculation.service.config.CommonConfig.Companion.DATE_FORMATTER
import ru.inno_sc.penaltycalculation.service.config.CommonConfig.Companion.MAX_SUPPORTED_DATE
import ru.inno_sc.penaltycalculation.service.config.CommonConfig.Companion.MIN_SUPPORTED_DATE

abstract class AbstractPenaltyCalculationValidator {
  protected fun validateDate(date: LocalDate, label: String, calculationDate: LocalDate) {
    require(!date.isBefore(MIN_SUPPORTED_DATE)) {
      "$label: дата не может быть раньше ${MIN_SUPPORTED_DATE.format(DATE_FORMATTER)}."
    }
    require(!date.isAfter(MAX_SUPPORTED_DATE)) {
      "$label: дата не может быть позже ${MAX_SUPPORTED_DATE.format(DATE_FORMATTER)}."
    }
    require(!date.isAfter(calculationDate)) { "$label: дата не может быть в будущем." }
  }

  protected fun validateReportCases(
    name: String,
    cases: List<ReportCaseDto>,
    submitted: LocalDate,
    calculationDate: LocalDate,
  ) {
    require(cases.isNotEmpty()) { "$name: добавьте хотя бы один кейс." }
    var previous = submitted
    cases.forEachIndexed { index, case ->
      val label = "$name, строка ${index + 1}"
      validateDate(case.returnedForRevisionDate, "$label: дата возврата на доработку", calculationDate)
      validateDate(case.actualSubmissionDate, "$label: дата подачи доработанного отчёта", calculationDate)

      require(!case.returnedForRevisionDate.isBefore(previous)) {
        "$label: возврат на доработку не может предшествовать предыдущей подаче."
      }
      require(!case.actualSubmissionDate.isBefore(case.returnedForRevisionDate)) {
        "$label: подача доработанного отчета не может предшествовать возврату на доработку."
      }
      previous = case.actualSubmissionDate
    }
    require(cases.last().remarksCorrected) {
      "$name: замечания последнего кейса не исправлены. Добавьте повторную доработку."
    }
  }

  protected fun validateDaysToExclude(
    reportName: String,
    exclusions: DaysToExcludeDto,
    reportPlannedSubmissionDate: LocalDate,
    calculationDate: LocalDate,
  ) {
    exclusions.days.forEachIndexed { index, date ->
      val label = "$reportName: исключаемая дата ${index + 1}"
      validateDate(date, label, calculationDate)
      require(!date.isBefore(reportPlannedSubmissionDate)) {
        "$label: дата не может предшествовать плановой дате подачи отчётности."
      }
    }
    exclusions.dayRanges.forEachIndexed { index, range ->
      val label = "$reportName: исключаемый период ${index + 1}"
      validateDate(range.startDate, "$label: начало", calculationDate)
      validateDate(range.endDate, "$label: конец", calculationDate)
      require(!range.startDate.isAfter(range.endDate)) { "$label: начало периода не может быть позже окончания." }
      require(!range.startDate.isBefore(reportPlannedSubmissionDate)) {
        "$label: начало периода не может предшествовать плановой дате подачи отчётности."
      }
    }
  }
}
