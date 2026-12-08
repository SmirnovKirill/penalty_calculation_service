package ru.inno_sc.penaltycalculation.service.validation

import java.time.LocalDate
import ru.inno_sc.penaltycalculation.api.penalty.request.MerDecisionCalculatePenaltyRequestDto
import ru.inno_sc.penaltycalculation.api.penalty.request.ReportCaseDto
import ru.inno_sc.penaltycalculation.service.config.CommonConfig.Companion.MAX_SUPPORTED_YEAR
import ru.inno_sc.penaltycalculation.service.service.WorkdayService

class MerDecisionPenaltyCalculationValidator(private val workdayService: WorkdayService) : AbstractPenaltyCalculationValidator() {
  fun validate(request: MerDecisionCalculatePenaltyRequestDto, today: LocalDate) {
    validateDate(request.calculationDate, "Дата расчёта", today)
    val contractYear = Regex("70-(20[0-9]{2})-[0-9]{6}").matchEntire(request.contractNumber)?.groupValues?.get(1)?.toInt()
    require(contractYear != null && contractYear in MIN_CONTRACT_YEAR..MAX_SUPPORTED_YEAR) {
      "Укажите номер договора в формате 70-20XX-XXXXXX, где год от $MIN_CONTRACT_YEAR до $MAX_SUPPORTED_YEAR."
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
    require(!reportApprovalDate.isBefore(workdayService.addWorkdays(submitted, MIN_REPORT_APPROVAL_WORKDAYS))) {
      "$name: дата согласования отчёта должна быть не раньше чем через 10 рабочих дней после фактической подачи отчётности."
    }
  }

  private companion object {
    const val MIN_CONTRACT_YEAR = 2025
    const val MAX_STAGE_NUMBER = 10
    const val MIN_REPORT_APPROVAL_WORKDAYS = 10
  }
}
