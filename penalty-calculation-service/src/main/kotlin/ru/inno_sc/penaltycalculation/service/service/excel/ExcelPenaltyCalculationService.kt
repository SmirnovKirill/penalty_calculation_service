package ru.inno_sc.penaltycalculation.service.service.excel

import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import org.apache.poi.ss.usermodel.Row
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import ru.inno_sc.penaltycalculation.service.config.CommonConfig.Companion.DATE_FORMATTER
import ru.inno_sc.penaltycalculation.service.domain.calculation.ExcelPenaltyCalculationResult
import ru.inno_sc.penaltycalculation.service.domain.calculation.PenaltyCalculationResult
import ru.inno_sc.penaltycalculation.service.domain.calculation.ReportInfo
import ru.inno_sc.penaltycalculation.service.domain.calculation.ReportType
import ru.inno_sc.penaltycalculation.service.domain.calculation.ReportingDelayPenalty
import ru.inno_sc.penaltycalculation.service.util.DateUtils
import ru.inno_sc.penaltycalculation.service.util.MoneyUtils

class ExcelPenaltyCalculationService {
  private companion object {
    const val MAX_EXCEL_PRECISION = 15
    val REPORT_NUMBERS = linkedMapOf(ReportType.GRANT to 1, ReportType.EXTRA_BUDGET to 2, ReportType.TECHNICAL to 3)
  }

  fun generate(excelResult: ExcelPenaltyCalculationResult): ByteArray = XSSFWorkbook().use { workbook ->
    val result = excelResult.calculationResult
    val reportStyles = ExcelReportStyles(workbook)
    val summary = writeSummarySheet(workbook, result, reportStyles)
    val reports = result.reportingDelayPenalty.reportsByType.map { (reportType, report) ->
      writeReportSheet(workbook, reportType, report, reportStyles)
    }

    reportStyles.formatSummarySheet(summary)
    reports.forEach(reportStyles::formatReportSheet)
    val accountingStyles = ExcelAccountingStyles(workbook)
    writeFirstAccountingSheet(workbook, excelResult, accountingStyles)
    writeSecondAccountingSheet(workbook, excelResult, accountingStyles)
    workbook.setActiveSheet(0)

    ByteArrayOutputStream().use { output ->
      workbook.write(output)
      output.toByteArray()
    }
  }

  private fun writeSummarySheet(workbook: XSSFWorkbook, result: PenaltyCalculationResult, styles: ExcelReportStyles): Sheet {
    val sheet = workbook.createSheet("Итог")
    writeSummaryHeader(sheet, result, styles)
    writeSummaryReporting(sheet, result, styles)
    writeSummaryCompletion(sheet, result, styles)
    writeSummaryTotal(sheet, result, styles)
    return sheet
  }

  private fun writeSummaryHeader(sheet: Sheet, result: PenaltyCalculationResult, styles: ExcelReportStyles) {
    sheet.writeHeading(styles, "Расчёт неустойки")
    sheet.writeRow("Договор", result.contractNumber)
    sheet.writeRow("Номер этапа", result.stageNumber.toString())
    sheet.writeRow("Дата расчёта", result.calculationDate.format(DATE_FORMATTER))
    sheet.writeRow("Сумма дебиторской задолженности", MoneyUtils.formatMoney(result.stageAmount))
    sheet.writeRow("Ключевая ставка", "${result.keyRatePercent.stripTrailingZeros().toPlainString()}%")
    sheet.writeRow("Плановая подача отчётности", result.reportingDelayPenalty.reportPlannedSubmissionDate.format(DATE_FORMATTER))
    sheet.writeRow("Фактическая подача отчётности", result.reportingDelayPenalty.reportActualSubmissionDate.format(DATE_FORMATTER))
    sheet.writeRow("Дата планового завершения работ", result.stageCompletionPenalty.plannedCompletionDate.format(DATE_FORMATTER))
    sheet.writeRow("Дата фактического завершения работ", result.stageCompletionPenalty.actualCompletionDate.format(DATE_FORMATTER))
  }

  private fun Sheet.writeHeading(styles: ExcelReportStyles, vararg values: String) {
    styles.formatHeading(writeRow(*values))
  }

  private fun Sheet.writeRow(vararg values: Any): Row = createRow(physicalNumberOfRows).also { row ->
    values.forEachIndexed { index, value ->
      val cell = row.createCell(index)
      when (value) {
        is String -> cell.setCellValue(value)

        is LocalDate -> cell.setCellValue(value)

        is Int -> cell.setCellValue(value.toDouble())

        // Excel хранит не более 15 значащих цифр. Большие числа записываем текстом.
        is BigDecimal -> if (value.stripTrailingZeros().precision() <= MAX_EXCEL_PRECISION) {
          cell.setCellValue(value.toDouble())
        } else {
          cell.setCellValue(value.toPlainString())
        }

        else -> error("Неподдерживаемый тип значения Excel: ${value::class.simpleName}")
      }
    }
  }

  private fun writeSummaryReporting(sheet: Sheet, result: PenaltyCalculationResult, styles: ExcelReportStyles) {
    val reporting = result.reportingDelayPenalty
    sheet.writeHeading(styles, "1. Несвоевременное предоставление отчетности")
    sheet.writeDelayDays(
      styles,
      reporting.initialSubmissionDaysForCalculation,
      emptyList(),
      reporting.initialSubmissionDaysForCalculation,
      "Дни просрочки первичной сдачи отчётности",
    )
    sheet.writeDelayDays(
      styles,
      reporting.totalOverdueDaysRevisionsOnly,
      reporting.totalDaysToExcludeRevisionsOnly,
      reporting.totalDaysForCalculationRevisionsOnly,
      "Дни просрочки доработки отчётов",
    )
    sheet.writeDelayDays(
      styles,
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

  private fun Sheet.writeDelayDays(
    styles: ExcelReportStyles,
    overdueDays: List<LocalDate>,
    daysToExclude: List<LocalDate>,
    daysForCalculation: List<LocalDate>,
    label: String,
  ) {
    delayDayRows(overdueDays, daysToExclude, daysForCalculation, label).forEach { (rowLabel, dates) ->
      val row = writeRow(rowLabel, dates)
      styles.formatHeadingCell(row.getCell(0))
    }
  }

  private fun delayDayRows(
    overdueDays: List<LocalDate>,
    daysToExclude: List<LocalDate>,
    daysForCalculation: List<LocalDate>,
    label: String
  ): List<Pair<String, String>> = buildList {
    if (daysToExclude.isNotEmpty()) {
      add("Исходные дни просрочки (${overdueDays.size})" to formatPeriods(overdueDays))
      add("Исключены из расчёта (${daysToExclude.size})" to formatPeriods(daysToExclude))
    }
    add("$label (${daysForCalculation.size})" to formatPeriods(daysForCalculation).ifEmpty { "нет" })
  }

  private fun formatPeriods(days: List<LocalDate>, withCount: Boolean = false): String =
    DateUtils.getConsecutivePeriods(days).joinToString(", ") { (start, end) ->
      formatPeriod(start, end, withCount)
    }

  private fun formatPeriod(start: LocalDate, end: LocalDate, withCount: Boolean): String {
    val startText = start.format(DATE_FORMATTER)
    val dates = if (start == end) startText else "$startText-${end.format(DATE_FORMATTER)}"
    if (!withCount) return dates

    val count = ChronoUnit.DAYS.between(start, end).toInt() + 1
    return "$dates - $count ${daysUnit(count)}"
  }

  private fun writePenaltyCalculation(
    sheet: Sheet,
    title: String,
    result: PenaltyCalculationResult,
    days: Int,
    penalty: BigDecimal,
    styles: ExcelReportStyles,
  ) {
    sheet.writeRow(
      "Формула расчета",
      "Сумма этапа × ключевая ставка ЦБ / 100 × дни просрочки / 300. Сумма округляется математически до копейки.",
    )
    val stageAmount = MoneyUtils.formatMoney(result.stageAmount)
    val keyRatePercent = result.keyRatePercent.stripTrailingZeros().toPlainString()
    val formattedPenalty = MoneyUtils.formatMoney(penalty)
    sheet.writeRow("Расчёт неустойки $title", "$stageAmount × $keyRatePercent / 100 × $days / 300 = $formattedPenalty")
    sheet.writeHeading(styles, "Размер неустойки $title", formattedPenalty)
  }

  private fun writeSummaryCompletion(sheet: Sheet, result: PenaltyCalculationResult, styles: ExcelReportStyles) {
    val completion = result.stageCompletionPenalty
    sheet.writeHeading(styles, "2. Несвоевременное достижение результатов этапа реализации проекта")
    sheet.writeDelayDays(
      styles,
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

  private fun writeSummaryTotal(sheet: Sheet, result: PenaltyCalculationResult, styles: ExcelReportStyles) {
    sheet.writeRow()
    sheet.writeHeading(styles, "3. Итог")
    sheet.writeHeading(styles, "Всего дней просрочки", result.totalDaysForCalculation.size.toString())
    sheet.writeRow("Формула", "Сумма двух неустоек, каждая округлена математически до копейки.")
    val reportingPenalty = MoneyUtils.formatMoney(result.reportingDelayPenalty.penalty)
    val completionPenalty = MoneyUtils.formatMoney(result.stageCompletionPenalty.penalty)
    val totalPenalty = MoneyUtils.formatMoney(result.totalPenalty)
    sheet.writeRow("Итоговый расчёт", "$reportingPenalty + $completionPenalty = $totalPenalty")
    sheet.writeHeading(styles, "Итого", totalPenalty)
  }

  private fun writeReportSheet(workbook: XSSFWorkbook, reportType: ReportType, report: ReportInfo, styles: ExcelReportStyles): Sheet {
    val name = when (reportType) {
      ReportType.GRANT -> "Грант"
      ReportType.EXTRA_BUDGET -> "Внебюджет"
      ReportType.TECHNICAL -> "Тех"
    }
    val sheet = workbook.createSheet(name)
    sheet.writeHeading(styles, if (reportType == ReportType.TECHNICAL) "Технический отчёт" else name)
    sheet.writeRow("Дата согласования", report.reportApprovalDate.format(DATE_FORMATTER))
    sheet.writeDelayDays(
      styles,
      report.overdueDaysRevisionsOnly,
      report.daysToExcludeRevisionsOnly,
      report.daysForCalculationRevisionsOnly,
      "Дни просрочки",
    )
    sheet.writeHeading(styles, "Кейс", "Возврат на доработку", "Плановая подача", "Фактическая подача", "Замечания", "Дни просрочки")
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

  private fun writeFirstAccountingSheet(workbook: XSSFWorkbook, excelResult: ExcelPenaltyCalculationResult, styles: ExcelAccountingStyles,) {
    val sheet = workbook.createSheet("Бухгалтерская справка 1")

    writeAccountingHeader(sheet, excelResult.calculationResult)
    val reportRows = REPORT_NUMBERS.keys.map { reportType ->
      writeAccountingReport(reportType, excelResult, sheet)
    }

    val calculationStartRow = sheet.lastRowNum + 1
    val calculationTotalRow = writeAccountingCalculation(sheet, excelResult)
    writeAccountingTotal(sheet, excelResult.calculationResult)

    styles.formatFirstSheet(sheet, reportRows, calculationStartRow..calculationTotalRow)
  }

  private fun writeAccountingHeader(sheet: Sheet, result: PenaltyCalculationResult) {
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
    reportType: ReportType,
    excelResult: ExcelPenaltyCalculationResult,
    sheet: Sheet,
  ): Pair<IntRange, IntRange> {
    val reportingDelayPenalty = excelResult.calculationResult.reportingDelayPenalty

    val title = when (reportType) {
      ReportType.GRANT -> "Отчет о расходах получателя гранта, источником финансового обеспечения которых являются средства гранта"

      ReportType.EXTRA_BUDGET ->
        "Отчет о расходах получателя гранта, источником финансового обеспечения которых являются внебюджетные средства"

      ReportType.TECHNICAL -> "Технический отчет о выполнении работ"
    }
    val startRow = sheet.writeRow("${REPORT_NUMBERS.getValue(reportType)}. $title").rowNum
    val report = reportingDelayPenalty.reportsByType.getValue(reportType)
    writeAccountingReportTable(sheet, reportingDelayPenalty, report)
    val tableRows = startRow..sheet.lastRowNum
    val summaryRows = writeAccountingReportSummary(sheet, report, excelResult, reportType)
    return tableRows to summaryRows
  }

  private fun writeAccountingReportTable(sheet: Sheet, reportingDelayPenalty: ReportingDelayPenalty, report: ReportInfo) {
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
    report: ReportInfo,
    excelResult: ExcelPenaltyCalculationResult,
    reportType: ReportType,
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

  @Suppress("MagicNumber")
  private fun daysUnit(number: Int): String = when {
    number % 100 in 11..14 -> "дней"
    number % 10 == 1 -> "день"
    number % 10 in 2..4 -> "дня"
    else -> "дней"
  }

  private fun writeAccountingCalculation(sheet: Sheet, excelResult: ExcelPenaltyCalculationResult): Int {
    val result = excelResult.calculationResult
    sheet.writeRow("Расчет размера неустойки")
    sheet.writeRow()
    val rateHeading = "Ключевая ставка Центрального банка РФ на ${result.calculationDate.format(DATE_FORMATTER)}"
    sheet.writeRow("Пункт", "Количество дней просрочки", "Сумма этапа", rateHeading, "Сумма неустойки, руб.", "")
    val reporting = result.reportingDelayPenalty
    listOf(ReportType.GRANT, ReportType.EXTRA_BUDGET, ReportType.TECHNICAL).forEachIndexed { index, reportType ->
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

  private fun writeAccountingTotal(sheet: Sheet, result: PenaltyCalculationResult) {
    val penalty = result.reportingDelayPenalty.penalty
    sheet.writeRow()
    sheet.writeRow("Итого сумма неустойки по данной бухгалтерской справке составляет", "", "", "", "", "", penalty)
    sheet.writeRow(MoneyUtils.moneyInWords(penalty))
    sheet.writeRow()
    sheet.writeRow("Бухгалтер", "", "", "", "", "")
  }

  private fun writeSecondAccountingSheet(
    workbook: XSSFWorkbook,
    excelCalculationResult: ExcelPenaltyCalculationResult,
    styles: ExcelAccountingStyles,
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
      "Сумма ДЗ",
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

    styles.formatSecondSheet(sheet)
  }
}
