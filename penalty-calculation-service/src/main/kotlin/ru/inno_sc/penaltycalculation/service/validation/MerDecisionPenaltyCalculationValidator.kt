package ru.inno_sc.penaltycalculation.service.validation

import java.time.LocalDate
import ru.inno_sc.penaltycalculation.api.penalty.request.MerDecisionCalculatePenaltyRequestDto
import ru.inno_sc.penaltycalculation.api.penalty.request.ReportCaseDto

class MerDecisionPenaltyCalculationValidator : AbstractPenaltyCalculationValidator() {
  fun validate(request: MerDecisionCalculatePenaltyRequestDto, today: LocalDate) {
    validateDate(request.calculationDate, "Дата расчёта", today)
    require(request.contractNumber.matches(Regex("Г-00(0[1-9]|[1-7][0-9]|80)"))) {
      "Укажите номер договора от Г-0001 до Г-0080."
    }
    require(request.stageAmount.signum() >= 0) { "Сумма дебиторской задолженности не может быть отрицательной." }
    require(request.stageNumber in 1..MAX_STAGE_NUMBER) { "Номер этапа должен быть от 1 до 10." }
    validateDate(request.reportPlannedSubmissionDate, "Плановая дата подачи отчётности", request.calculationDate)
    validateDate(request.reportActualSubmissionDate, "Фактическая дата подачи отчётности", request.calculationDate)

    val technical = request.technicalReport
    validateReport(
      "Грант",
      request.grantReport.cases,
      request.grantReport.reportApprovalDate,
      request.reportActualSubmissionDate,
      request.calculationDate,
    )
    validateReport(
      "Внебюджет",
      request.extraBudgetReport.cases,
      request.extraBudgetReport.reportApprovalDate,
      request.reportActualSubmissionDate,
      request.calculationDate,
    )

    validateReport("Тех", technical.cases, technical.reportApprovalDate, request.reportActualSubmissionDate, request.calculationDate)
    validateDate(technical.plannedCompletionDate, "Плановая дата завершения работ", request.calculationDate)
    validateDate(technical.actualCompletionDate, "Фактическая дата завершения работ", request.calculationDate)
    validateDaysToExclude(
      "Грант",
      request.grantReport.daysToExclude,
      request.reportPlannedSubmissionDate,
      request.calculationDate,
    )
    validateDaysToExclude(
      "Внебюджет",
      request.extraBudgetReport.daysToExclude,
      request.reportPlannedSubmissionDate,
      request.calculationDate,
    )
    validateDaysToExclude(
      "Тех",
      request.technicalReport.daysToExclude,
      request.reportPlannedSubmissionDate,
      request.calculationDate,
    )
  }

  private fun validateReport(
    name: String,
    cases: List<ReportCaseDto>,
    reportApprovalDate: LocalDate,
    submitted: LocalDate,
    calculationDate: LocalDate,
  ) {
    validateReportCases(name, cases, submitted, calculationDate)
    validateDate(reportApprovalDate, "$name: дата согласования отчёта", calculationDate)
    require(!reportApprovalDate.isBefore(cases.last().actualSubmissionDate)) {
      "$name: согласование не может предшествовать последней подаче отчёта."
    }
  }

  private companion object {
    const val MAX_STAGE_NUMBER = 10
  }
}
