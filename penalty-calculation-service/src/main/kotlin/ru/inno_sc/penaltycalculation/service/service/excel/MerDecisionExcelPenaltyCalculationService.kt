package ru.inno_sc.penaltycalculation.service.service.excel

import java.math.BigDecimal
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import ru.inno_sc.penaltycalculation.service.config.CommonConfig.Companion.DATE_FORMATTER
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionExcelPenaltyCalculationResult
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionKeyRatePeriod
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionPenaltyCalculationResult
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionReportInfo
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionReportType
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionReportingDelayPenalty
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.toKeyRatePeriods
import ru.inno_sc.penaltycalculation.service.util.MoneyUtils
import ru.inno_sc.penaltycalculation.service.util.formatPlainDecimal

class MerDecisionExcelPenaltyCalculationService : AbstractExcelService() {
  fun generate(excelResult: MerDecisionExcelPenaltyCalculationResult): ByteArray = XSSFWorkbook().use { workbook ->
    val result = excelResult.calculationResult
    val styles = ExcelStyles(workbook)
    val summary = writeSummarySheet(workbook, result, styles)
    val reports = result.reportingDelayPenalty.reportsByType.map { (reportType, report) ->
      writeReportSheet(workbook, reportType, report, styles)
    }

    val formatting = MerDecisionExcelFormatting(styles)
    formatting.formatSummarySheet(summary)
    reports.forEach(formatting::formatReportSheet)
    writeFirstAccountingSheet(workbook, excelResult, formatting)
    writeSecondAccountingSheet(workbook, excelResult, formatting)
    writeKeyRatesSheet(workbook, result, styles, formatting)
    workbook.setActiveSheet(0)

    workbook.toByteArray()
  }

  private fun writeSummarySheet(workbook: XSSFWorkbook, result: MerDecisionPenaltyCalculationResult, styles: ExcelStyles): Sheet {
    val sheet = workbook.createSheet("Итог")
    writeSummaryHeader(sheet, result, styles)
    writeSummaryReporting(sheet, result, styles)
    writeSummaryCompletion(sheet, result, styles)
    writeSummaryTotal(sheet, result, styles)
    return sheet
  }

  private fun writeSummaryHeader(sheet: Sheet, result: MerDecisionPenaltyCalculationResult, styles: ExcelStyles) {
    sheet.writeStyledRow(styles.reportHeading, "Расчёт неустойки")
    sheet.writeRow("Договор", result.contractNumber)
    sheet.writeRow("Номер этапа", result.stageNumber.toString())
    sheet.writeRow("Дата расчёта", result.calculationDate.format(DATE_FORMATTER))
    sheet.writeRow("Сумма дебиторской задолженности", MoneyUtils.formatMoney(result.stageAmount))
    sheet.writeRow("Ключевые ставки по периодам", "См. лист «$KEY_RATES_SHEET_NAME»")
    sheet.writeRow("Плановая подача отчётности", result.reportingDelayPenalty.reportPlannedSubmissionDate.format(DATE_FORMATTER))
    sheet.writeRow("Фактическая подача отчётности", result.reportingDelayPenalty.reportActualSubmissionDate.format(DATE_FORMATTER))
    sheet.writeRow("Дата планового завершения работ", result.stageCompletionPenalty.plannedCompletionDate.format(DATE_FORMATTER))
    sheet.writeRow("Дата фактического завершения работ", result.stageCompletionPenalty.actualCompletionDate.format(DATE_FORMATTER))
  }

  private fun writeSummaryReporting(sheet: Sheet, result: MerDecisionPenaltyCalculationResult, styles: ExcelStyles) {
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
      reporting.keyRatesByDay.toKeyRatePeriods(),
      reporting.penalty,
      styles,
    )
  }

  private fun writePenaltyCalculation(
    sheet: Sheet,
    title: String,
    result: MerDecisionPenaltyCalculationResult,
    keyRatePeriods: List<MerDecisionKeyRatePeriod>,
    penalty: BigDecimal,
    styles: ExcelStyles,
  ) {
    sheet.writeRow(
      "Формула расчета",
      "Сумма дебиторской задолженности × Σ (дни периода × ставка периода / 100) × (1 / 300). " +
        "Сумма округляется математически до копейки.",
    )
    val stageAmount = MoneyUtils.formatMoney(result.stageAmount)
    val rateTerms = keyRatePeriods.joinToString(" + ") { period ->
      "${period.dayCount} × (${formatPlainDecimal(period.keyRatePercent)} / 100)"
    }.ifEmpty { "0" }
    val formattedPenalty = MoneyUtils.formatMoney(penalty)
    sheet.writeRow("Расчёт неустойки $title", "$stageAmount × ($rateTerms) × (1 / 300) = $formattedPenalty")
    sheet.writeStyledRow(styles.reportHeading, "Размер неустойки $title", formattedPenalty)
  }

  private fun writeSummaryCompletion(sheet: Sheet, result: MerDecisionPenaltyCalculationResult, styles: ExcelStyles) {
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
      completion.keyRatesByDay.toKeyRatePeriods(),
      completion.penalty,
      styles,
    )
  }

  private fun writeSummaryTotal(sheet: Sheet, result: MerDecisionPenaltyCalculationResult, styles: ExcelStyles) {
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

  private fun writeReportSheet(
    workbook: XSSFWorkbook,
    reportType: MerDecisionReportType,
    report: MerDecisionReportInfo,
    styles: ExcelStyles,
  ): Sheet {
    val name = when (reportType) {
      MerDecisionReportType.GRANT -> "Грант"
      MerDecisionReportType.EXTRA_BUDGET -> "Внебюджет"
      MerDecisionReportType.TECHNICAL -> "Тех"
    }
    val sheet = workbook.createSheet(name)
    sheet.writeStyledRow(styles.reportHeading, if (reportType == MerDecisionReportType.TECHNICAL) "Технический отчёт" else name)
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
    excelResult: MerDecisionExcelPenaltyCalculationResult,
    formatting: MerDecisionExcelFormatting,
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

  private fun writeAccountingHeader(sheet: Sheet, result: MerDecisionPenaltyCalculationResult) {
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
    reportType: MerDecisionReportType,
    excelResult: MerDecisionExcelPenaltyCalculationResult,
    sheet: Sheet,
  ): Pair<IntRange, IntRange> {
    val reportingDelayPenalty = excelResult.calculationResult.reportingDelayPenalty

    val title = when (reportType) {
      MerDecisionReportType.GRANT -> "Отчет о расходах получателя гранта, источником финансового обеспечения которых являются средства гранта"

      MerDecisionReportType.EXTRA_BUDGET ->
        "Отчет о расходах получателя гранта, источником финансового обеспечения которых являются внебюджетные средства"

      MerDecisionReportType.TECHNICAL -> "Технический отчет о выполнении работ"
    }
    val startRow = sheet.writeRow("${REPORT_NUMBERS.getValue(reportType)}. $title").rowNum
    val report = reportingDelayPenalty.reportsByType.getValue(reportType)
    writeAccountingReportTable(sheet, reportingDelayPenalty, report)
    val tableRows = startRow..sheet.lastRowNum
    val summaryRows = writeAccountingReportSummary(sheet, report, excelResult, reportType)
    return tableRows to summaryRows
  }

  private fun writeAccountingReportTable(sheet: Sheet, reportingDelayPenalty: MerDecisionReportingDelayPenalty, report: MerDecisionReportInfo) {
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
    report: MerDecisionReportInfo,
    excelResult: MerDecisionExcelPenaltyCalculationResult,
    reportType: MerDecisionReportType,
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

  private fun writeAccountingCalculation(sheet: Sheet, excelResult: MerDecisionExcelPenaltyCalculationResult): Int {
    val result = excelResult.calculationResult
    sheet.writeRow("Расчет размера неустойки")
    sheet.writeRow()
    sheet.writeRow(
      "Пункт",
      "Количество дней просрочки",
      "Сумма дебиторской задолженности",
      "Сумма ключевых ставок ЦБ за дни просрочки, %",
      "Сумма неустойки, руб.",
      "",
    )
    val reporting = result.reportingDelayPenalty
    listOf(MerDecisionReportType.GRANT, MerDecisionReportType.EXTRA_BUDGET, MerDecisionReportType.TECHNICAL).forEachIndexed { index, reportType ->
      sheet.writeRow(
        "${index + 1}.",
        excelResult.includedDaysForReport(reportType).size,
        result.stageAmount,
        excelResult.keyRatePercentSumForReport(reportType).movePointLeft(2),
        excelResult.referencePenaltyForReport(reportType),
        "",
      )
      sheet.writeRow("", "", "", "", "", "")
    }
    val totalDays = reporting.totalDaysForCalculation.size
    return sheet.writeRow(
      "ИТОГО:  ",
      totalDays,
      result.stageAmount,
      reporting.keyRatePercentSum.movePointLeft(2),
      reporting.penalty,
      "",
    ).rowNum
  }

  private fun writeAccountingTotal(sheet: Sheet, result: MerDecisionPenaltyCalculationResult) {
    val penalty = result.reportingDelayPenalty.penalty
    sheet.writeRow()
    sheet.writeRow("Итого сумма неустойки по данной бухгалтерской справке составляет", "", "", "", "", "", penalty)
    sheet.writeRow(MoneyUtils.moneyInWords(penalty))
    sheet.writeRow()
    sheet.writeRow("Бухгалтер", "", "", "", "", "")
  }

  private fun writeSecondAccountingSheet(
    workbook: XSSFWorkbook,
    excelCalculationResult: MerDecisionExcelPenaltyCalculationResult,
    formatting: MerDecisionExcelFormatting,
  ) {
    val sheet = workbook.createSheet("Бухгалтерская справка 2")
    val calculationResult = excelCalculationResult.calculationResult
    val stageCompletionPenalty = calculationResult.stageCompletionPenalty
    val overdueDayCount = stageCompletionPenalty.overdueDays.size
    val keyRateSum = stageCompletionPenalty.keyRatePercentSum.movePointLeft(2)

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
      "Сумма ключевых ставок ЦБ за дни просрочки, %",
      "Сумма неустойки, руб.",
      "",
    )
    sheet.writeRow("план", "факт", "", "", "", "", "")
    sheet.writeRow(
      stageCompletionPenalty.plannedCompletionDate,
      stageCompletionPenalty.actualCompletionDate,
      overdueDayCount,
      calculationResult.stageAmount,
      keyRateSum,
      stageCompletionPenalty.penalty,
      "",
    )
    sheet.writeRow(
      "Итого",
      "",
      overdueDayCount,
      calculationResult.stageAmount,
      keyRateSum,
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

  private fun writeKeyRatesSheet(
    workbook: XSSFWorkbook,
    result: MerDecisionPenaltyCalculationResult,
    styles: ExcelStyles,
    formatting: MerDecisionExcelFormatting,
  ) {
    val sheet = workbook.createSheet(KEY_RATES_SHEET_NAME)
    writeKeyRatePeriods(
      sheet,
      "Несвоевременное предоставление отчётности",
      result.reportingDelayPenalty.keyRatesByDay.toKeyRatePeriods(),
      styles,
    )
    sheet.writeRow()
    writeKeyRatePeriods(
      sheet,
      "Несвоевременное достижение результатов этапа",
      result.stageCompletionPenalty.keyRatesByDay.toKeyRatePeriods(),
      styles,
    )
    formatting.formatKeyRatesSheet(sheet)
  }

  private fun writeKeyRatePeriods(
    sheet: Sheet,
    title: String,
    keyRatePeriods: List<MerDecisionKeyRatePeriod>,
    styles: ExcelStyles,
  ) {
    sheet.writeStyledRow(styles.reportHeading, title)
    sheet.writeStyledRow(styles.tableHeading, "Начало периода", "Конец периода", "Дней", "Ключевая ставка, %")
    for (period in keyRatePeriods) {
      val row = sheet.writeRow(period.startDate, period.endDate, period.dayCount, period.keyRatePercent.movePointLeft(2))
      row.getCell(0).cellStyle = styles.tableDate
      row.getCell(1).cellStyle = styles.tableDate
      row.getCell(2).cellStyle = styles.table
      row.getCell(3).cellStyle = styles.percent
    }
  }

  private companion object {
    const val KEY_RATES_SHEET_NAME = "Ключевые ставки"
    val REPORT_NUMBERS = linkedMapOf(
      MerDecisionReportType.GRANT to 1,
      MerDecisionReportType.EXTRA_BUDGET to 2,
      MerDecisionReportType.TECHNICAL to 3,
    )
  }
}
