package ru.inno_sc.penaltycalculation.service.service.excel

import java.math.BigDecimal
import java.time.LocalDate
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import ru.inno_sc.penaltycalculation.service.config.CommonConfig.Companion.DATE_FORMATTER
import ru.inno_sc.penaltycalculation.service.domain.calculation.pp392.Pp392ExcelPenaltyCalculationResult
import ru.inno_sc.penaltycalculation.service.domain.calculation.pp392.Pp392PenaltyCalculationResult
import ru.inno_sc.penaltycalculation.service.domain.calculation.pp392.Pp392ReportInfo
import ru.inno_sc.penaltycalculation.service.domain.calculation.pp392.Pp392ReportType
import ru.inno_sc.penaltycalculation.service.domain.calculation.pp392.Pp392ReportingDelayPenalty
import ru.inno_sc.penaltycalculation.service.util.MoneyUtils
import ru.inno_sc.penaltycalculation.service.util.formatPlainDecimal

class Pp392ExcelPenaltyCalculationService : AbstractExcelService() {
  fun generate(excelResult: Pp392ExcelPenaltyCalculationResult): ByteArray = XSSFWorkbook().use { workbook ->
    val result = excelResult.calculationResult
    val styles = ExcelStyles(workbook)
    val summary = writeSummarySheet(workbook, result, styles)
    val reports = result.reportingDelayPenalty.reportsByType.map { (reportType, report) ->
      writeReportSheet(workbook, reportType, report, styles)
    }

    val formatting = Pp392ExcelFormatting(styles)
    formatting.formatSummarySheet(summary)
    reports.forEach(formatting::formatReportSheet)
    writeFirstAccountingSheet(workbook, excelResult, formatting)
    writeSecondAccountingSheet(workbook, excelResult, formatting)
    workbook.setActiveSheet(0)

    workbook.toByteArray()
  }

  private fun writeSummarySheet(workbook: XSSFWorkbook, result: Pp392PenaltyCalculationResult, styles: ExcelStyles): Sheet {
    val sheet = workbook.createSheet("Итог")
    writeSummaryHeader(sheet, result, styles)
    writeSummaryReporting(sheet, result, styles)
    writeSummaryCompletion(sheet, result, styles)
    writeSummaryTotal(sheet, result, styles)
    return sheet
  }

  private fun writeSummaryHeader(sheet: Sheet, result: Pp392PenaltyCalculationResult, styles: ExcelStyles) {
    sheet.writeStyledRow(styles.reportHeading, "Расчёт неустойки")
    sheet.writeRow("Договор", result.contractNumber)
    sheet.writeRow("Номер этапа", result.stageNumber.toString())
    sheet.writeRow("Дата расчёта", result.calculationDate.format(DATE_FORMATTER))
    sheet.writeRow("Сумма дебиторской задолженности", MoneyUtils.formatMoney(result.stageAmount))
    sheet.writeRow("Ключевая ставка", "${formatPlainDecimal(result.keyRatePercent)}%")
    sheet.writeRow("Плановая подача отчётности", result.reportingDelayPenalty.reportPlannedSubmissionDate.format(DATE_FORMATTER))
    sheet.writeRow("Фактическая подача отчётности", result.reportingDelayPenalty.reportActualSubmissionDate.format(DATE_FORMATTER))
    sheet.writeRow("Дата планового завершения работ", result.stageCompletionPenalty.plannedCompletionDate.format(DATE_FORMATTER))
    sheet.writeRow("Дата фактического завершения работ", result.stageCompletionPenalty.actualCompletionDate.format(DATE_FORMATTER))
  }

  private fun writeSummaryReporting(sheet: Sheet, result: Pp392PenaltyCalculationResult, styles: ExcelStyles) {
    val reporting = result.reportingDelayPenalty
    sheet.writeStyledRow(styles.reportHeading, "1. Несвоевременное предоставление отчетности")
    sheet.writeDelayDays(
      styles.reportHeading,
      reporting.initialSubmissionDaysForCalculation,
      emptyList(),
      reporting.initialSubmissionDaysForCalculation,
      "Дни просрочки первичной сдачи отчётности",
    )
    sheet.writeDelayDays(
      styles.reportHeading,
      reporting.totalOverdueDaysRevisionsOnly,
      reporting.totalDaysToExcludeRevisionsOnly,
      reporting.totalDaysForCalculationRevisionsOnly,
      "Дни просрочки доработки отчётов",
    )
    sheet.writeDelayDays(
      styles.reportHeading,
      reporting.totalOverdueDays,
      reporting.totalDaysToExclude,
      reporting.totalDaysForCalculation,
      "Общее количество дней просрочки",
    )
    writePenaltyCalculation(
      sheet,
      "за несвоевременное предоставление отчётности",
      result,
      reporting.totalDaysForCalculation.size,
      reporting.penalty,
      styles,
    )
  }

  private fun writePenaltyCalculation(
    sheet: Sheet,
    title: String,
    result: Pp392PenaltyCalculationResult,
    days: Int,
    penalty: BigDecimal,
    styles: ExcelStyles,
  ) {
    sheet.writeRow(
      "Формула расчета",
      "Сумма дебиторской задолженности × ключевая ставка ЦБ / 100 × дни просрочки / 300. " +
        "Сумма округляется математически до копейки.",
    )
    val stageAmount = MoneyUtils.formatMoney(result.stageAmount)
    val keyRatePercent = formatPlainDecimal(result.keyRatePercent)
    val formattedPenalty = MoneyUtils.formatMoney(penalty)
    sheet.writeRow("Расчёт неустойки $title", "$stageAmount × $keyRatePercent / 100 × $days / 300 = $formattedPenalty")
    sheet.writeStyledRow(styles.reportHeading, "Размер неустойки $title", formattedPenalty)
  }

  private fun writeSummaryCompletion(sheet: Sheet, result: Pp392PenaltyCalculationResult, styles: ExcelStyles) {
    val completion = result.stageCompletionPenalty
    sheet.writeStyledRow(styles.reportHeading, "2. Несвоевременное достижение результатов этапа реализации проекта")
    sheet.writeDelayDays(
      styles.reportHeading,
      completion.overdueDays,
      emptyList(),
      completion.overdueDays,
      "Дни просрочки",
    )
    writePenaltyCalculation(
      sheet,
      "за несвоевременное достижение результатов",
      result,
      completion.overdueDays.size,
      completion.penalty,
      styles,
    )
  }

  private fun writeSummaryTotal(sheet: Sheet, result: Pp392PenaltyCalculationResult, styles: ExcelStyles) {
    sheet.writeRow()
    sheet.writeStyledRow(styles.reportHeading, "3. Итог")
    sheet.writeStyledRow(styles.reportHeading, "Всего дней просрочки", result.totalDaysForCalculation.size.toString())
    sheet.writeRow("Формула", "Сумма двух неустоек, каждая округлена математически до копейки.")
    val reportingPenalty = MoneyUtils.formatMoney(result.reportingDelayPenalty.penalty)
    val completionPenalty = MoneyUtils.formatMoney(result.stageCompletionPenalty.penalty)
    val totalPenalty = MoneyUtils.formatMoney(result.totalPenalty)
    sheet.writeRow("Итоговый расчёт", "$reportingPenalty + $completionPenalty = $totalPenalty")
    sheet.writeStyledRow(styles.reportHeading, "Итого", totalPenalty)
  }

  private fun writeReportSheet(workbook: XSSFWorkbook, reportType: Pp392ReportType, report: Pp392ReportInfo, styles: ExcelStyles): Sheet {
    val name = when (reportType) {
      Pp392ReportType.GRANT -> "Грант"
      Pp392ReportType.EXTRA_BUDGET -> "Внебюджет"
      Pp392ReportType.TECHNICAL -> "Тех"
    }
    val sheet = workbook.createSheet(name)
    sheet.writeStyledRow(styles.reportHeading, if (reportType == Pp392ReportType.TECHNICAL) "Технический отчёт" else name)
    sheet.writeRow("Дата согласования", report.reportApprovalDate.format(DATE_FORMATTER))
    sheet.writeDelayDays(
      styles.reportHeading,
      report.overdueDaysRevisionsOnly,
      report.daysToExcludeRevisionsOnly,
      report.daysForCalculationRevisionsOnly,
      "Дни просрочки",
    )
    sheet.writeStyledRow(styles.reportHeading, "Кейс", "Возврат на доработку", "Плановая подача", "Фактическая подача", "Замечания", "Дни просрочки")
    report.cases.forEach { case ->
      sheet.writeRow(
        case.caseNumber.toString(),
        case.returnedForRevisionDate.format(DATE_FORMATTER),
        case.plannedSubmissionDate.format(DATE_FORMATTER),
        case.actualSubmissionDate.format(DATE_FORMATTER),
        if (case.remarksCorrected) "Исправлены" else "Возобновляется фиксация нарушения срока.",
        delayDayRows(case.overdueDays, case.daysToExclude, case.daysForCalculation, "Дни просрочки")
          .joinToString("\n") { (label, dates) -> "$label: $dates" },
      )
    }
    return sheet
  }

  private fun writeFirstAccountingSheet(
    workbook: XSSFWorkbook,
    excelResult: Pp392ExcelPenaltyCalculationResult,
    formatting: Pp392ExcelFormatting,
  ) {
    val sheet = workbook.createSheet("Бухгалтерская справка 1")

    writeAccountingHeader(sheet, excelResult.calculationResult)
    val reportRows = REPORT_NUMBERS.keys.map { reportType ->
      writeAccountingReport(reportType, excelResult, sheet)
    }

    val calculationStartRow = sheet.lastRowNum + 1
    val calculationTotalRow = writeAccountingCalculation(sheet, excelResult)
    writeAccountingTotal(sheet, excelResult.calculationResult)

    formatting.formatFirstAccountingSheet(sheet, reportRows, calculationStartRow..calculationTotalRow)
  }

  private fun writeAccountingHeader(sheet: Sheet, result: Pp392PenaltyCalculationResult) {
    sheet.writeRow("Бухгалтерская справка по расчету неустойки")
    sheet.writeRow(result.calculationDate)
    sheet.writeRow("Договор гранта: № ${result.contractNumber}")
    sheet.writeRow("Дата договора гранта:")
    sheet.writeRow("Получатель гранта:")
    sheet.writeRow("Этап финансирования: ${result.stageNumber}")
    sheet.writeRow()
    sheet.writeRow("Расчет количества дней просрочки по предоставляемой отчетности в календарных днях:")
  }

  private fun writeAccountingReport(
    reportType: Pp392ReportType,
    excelResult: Pp392ExcelPenaltyCalculationResult,
    sheet: Sheet,
  ): Pair<IntRange, IntRange> {
    val reportingDelayPenalty = excelResult.calculationResult.reportingDelayPenalty

    val title = when (reportType) {
      Pp392ReportType.GRANT -> "Отчет о расходах получателя гранта, источником финансового обеспечения которых являются средства гранта"

      Pp392ReportType.EXTRA_BUDGET ->
        "Отчет о расходах получателя гранта, источником финансового обеспечения которых являются внебюджетные средства"

      Pp392ReportType.TECHNICAL -> "Технический отчет о выполнении работ"
    }
    val startRow = sheet.writeRow("${REPORT_NUMBERS.getValue(reportType)}. $title").rowNum
    val report = reportingDelayPenalty.reportsByType.getValue(reportType)
    writeAccountingReportTable(sheet, reportingDelayPenalty, report)
    val tableRows = startRow..sheet.lastRowNum
    val summaryRows = writeAccountingReportSummary(sheet, report, excelResult, reportType)
    return tableRows to summaryRows
  }

  private fun writeAccountingReportTable(sheet: Sheet, reportingDelayPenalty: Pp392ReportingDelayPenalty, report: Pp392ReportInfo) {
    sheet.writeRow(
      "Дата завершения этапа/подачи отчетности",
      "",
      "Отработка замечаний",
      "",
      "",
      "",
      "Количество дней просрочки предоставления отчета",
      "Фактическая дата согласования отчета",
    )
    sheet.writeRow("", "", "", "", "", "", "", "")
    sheet.writeRow("план", "факт", "номер кейса", "дата возврата на доработку", "дата подачи доработанного отчета", "", "", "")
    sheet.writeRow("", "", "", "", "план", "факт", "", "")
    sheet.writeRow(
      reportingDelayPenalty.reportPlannedSubmissionDate,
      reportingDelayPenalty.reportActualSubmissionDate,
      "",
      "",
      "",
      "",
      reportingDelayPenalty.initialSubmissionDaysForCalculation.size,
      report.reportApprovalDate,
    )
    report.cases.forEach { case ->
      sheet.writeRow(
        "",
        "",
        "кейс ${case.caseNumber}",
        case.returnedForRevisionDate,
        case.plannedSubmissionDate,
        case.actualSubmissionDate,
        case.daysForCalculation.size,
        "",
      )
    }
  }

  private fun writeAccountingReportSummary(
    sheet: Sheet,
    report: Pp392ReportInfo,
    excelResult: Pp392ExcelPenaltyCalculationResult,
    reportType: Pp392ReportType,
  ): IntRange {
    sheet.writeRow()
    val days = report.totalDaysForCalculation.size
    val startRow = sheet.writeRow("Итого дней просрочки в предоставлении отчета:", "", "", "", days, daysUnit(days)).rowNum

    val includedDays = excelResult.includedDaysForReport(reportType)
    val count = includedDays.size
    val countText = "Количество дней просрочки, учитываемых в расчете неустойки: $count ${daysUnit(count)}"
    val periods = formatPeriods(includedDays)
    sheet.writeRow(if (periods.isEmpty()) "$countText." else "$countText $periods.")

    for ((previousReportType, previousDays) in excelResult.previouslyIncludedDaysByReport(reportType)) {
      val reportNumber = REPORT_NUMBERS.getValue(previousReportType)
      val previousPeriods = formatPeriods(previousDays, withCount = true)
      sheet.writeRow("$previousPeriods - эти дни учтены в пункте $reportNumber настоящей бухгалтерской справки.")
    }

    val lastRow = sheet.lastRowNum
    sheet.writeRow()
    return startRow..lastRow
  }

  private fun writeAccountingCalculation(sheet: Sheet, excelResult: Pp392ExcelPenaltyCalculationResult): Int {
    val result = excelResult.calculationResult
    sheet.writeRow("Расчет размера неустойки")
    sheet.writeRow()
    val rateHeading = "Ключевая ставка Центрального банка РФ на ${result.calculationDate.format(DATE_FORMATTER)}"
    sheet.writeRow("Пункт", "Количество дней просрочки", "Сумма дебиторской задолженности", rateHeading, "Сумма неустойки, руб.", "")
    val reporting = result.reportingDelayPenalty
    listOf(Pp392ReportType.GRANT, Pp392ReportType.EXTRA_BUDGET, Pp392ReportType.TECHNICAL).forEachIndexed { index, reportType ->
      sheet.writeRow(
        "${index + 1}.",
        excelResult.includedDaysForReport(reportType).size,
        result.stageAmount,
        excelResult.keyRateFraction,
        excelResult.referencePenaltyForReport(reportType),
        "",
      )
      sheet.writeRow("", "", "", "", "", "")
    }
    val totalDays = reporting.totalDaysForCalculation.size
    return sheet.writeRow("ИТОГО:  ", totalDays, result.stageAmount, excelResult.keyRateFraction, reporting.penalty, "").rowNum
  }

  private fun writeAccountingTotal(sheet: Sheet, result: Pp392PenaltyCalculationResult) {
    val penalty = result.reportingDelayPenalty.penalty
    sheet.writeRow()
    sheet.writeRow("Итого сумма неустойки по данной бухгалтерской справке составляет", "", "", "", "", "", penalty)
    sheet.writeRow(MoneyUtils.moneyInWords(penalty))
    sheet.writeRow()
    sheet.writeRow("Бухгалтер", "", "", "", "", "")
  }

  private fun writeSecondAccountingSheet(
    workbook: XSSFWorkbook,
    excelCalculationResult: Pp392ExcelPenaltyCalculationResult,
    formatting: Pp392ExcelFormatting,
  ) {
    val sheet = workbook.createSheet("Бухгалтерская справка 2")
    val calculationResult = excelCalculationResult.calculationResult
    val stageCompletionPenalty = calculationResult.stageCompletionPenalty
    val overdueDayCount = stageCompletionPenalty.overdueDays.size

    sheet.writeRow("Бухгалтерская справка по расчету неустойки")
    sheet.writeRow(calculationResult.calculationDate)
    sheet.writeRow("Договор гранта: № ${calculationResult.contractNumber}")
    sheet.writeRow("Дата договора гранта:")
    sheet.writeRow("Получатель гранта:")
    sheet.writeRow("Этап финансирования: ${calculationResult.stageNumber}")
    sheet.writeRow()
    sheet.writeRow("Расчет размера неустойки за недостижение результатов этапа реализации проекта")
    sheet.writeRow()
    sheet.writeRow(
      "Регламентное завершение работы",
      "",
      "Количество дней просрочки",
      "Сумма дебиторской задолженности",
      "Ключевая ставка Центрального банка РФ, %",
      "Сумма неустойки, руб.",
      "",
    )
    sheet.writeRow("план", "факт", "", "", "", "", "")
    sheet.writeRow(
      stageCompletionPenalty.plannedCompletionDate,
      stageCompletionPenalty.actualCompletionDate,
      overdueDayCount,
      calculationResult.stageAmount,
      excelCalculationResult.keyRateFraction,
      stageCompletionPenalty.penalty,
      "",
    )
    sheet.writeRow(
      "Итого",
      "",
      overdueDayCount,
      calculationResult.stageAmount,
      excelCalculationResult.keyRateFraction,
      stageCompletionPenalty.penalty,
      ""
    )

    sheet.writeRow()
    sheet.writeRow("Итого сумма неустойки по данной бухгалтерской справке составляет", "", "", "", "", "", stageCompletionPenalty.penalty)
    sheet.writeRow(MoneyUtils.moneyInWords(stageCompletionPenalty.penalty))
    sheet.writeRow()
    sheet.writeRow("Главный бухгалтер-директор департамента", "", "", "", "", "")

    formatting.formatSecondAccountingSheet(sheet)
  }

  private companion object {
    val REPORT_NUMBERS = linkedMapOf(
      Pp392ReportType.GRANT to 1,
      Pp392ReportType.EXTRA_BUDGET to 2,
      Pp392ReportType.TECHNICAL to 3,
    )
  }
}
