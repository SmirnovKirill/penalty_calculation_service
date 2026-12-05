package ru.inno_sc.penaltycalculation.service.service.excel

import org.apache.poi.ss.usermodel.BorderStyle
import org.apache.poi.ss.usermodel.CellStyle
import org.apache.poi.ss.usermodel.HorizontalAlignment
import org.apache.poi.ss.usermodel.VerticalAlignment
import org.apache.poi.xssf.usermodel.XSSFWorkbook

internal class ExcelStyles(private val workbook: XSSFWorkbook) {
  val reportText: CellStyle = workbook.createCellStyle().apply {
    wrapText = true
    verticalAlignment = VerticalAlignment.TOP
  }
  val reportHeading: CellStyle = workbook.createCellStyle().apply {
    cloneStyleFrom(reportText)
    setFont(workbook.createFont().apply { bold = true })
  }

  private val boldFont = workbook.createFont().apply { bold = true }
  val text = style()
  val heading = style(bold = true).apply { wrapText = false }
  val singleLineText = copy(text).apply { wrapText = false }
  val title = style(bold = true).apply { alignment = HorizontalAlignment.CENTER }
  val documentDate = copy(singleLineText, DATE_FORMAT).apply { alignment = HorizontalAlignment.RIGHT }
  val table = style(BorderStyle.THIN)
  val tableHeading = style(BorderStyle.THIN, bold = true)
  val tableDate = copy(table, DATE_FORMAT)
  val money = moneyStyle(table)
  val percent = copy(table, PERCENT_FORMAT)
  val totalMoney = moneyStyle(tableHeading)
  val totalPercent = copy(tableHeading, PERCENT_FORMAT)
  val moneyWithoutBorder = moneyStyle(heading)
  val reportName = copy(text).apply { borderBottom = BorderStyle.THIN }
  val totalText = copy(tableHeading).apply { alignment = HorizontalAlignment.LEFT }

  private fun style(border: BorderStyle = BorderStyle.NONE, bold: Boolean = false): CellStyle = workbook.createCellStyle().apply {
    if (bold) setFont(boldFont)
    verticalAlignment = VerticalAlignment.CENTER
    alignment = if (border == BorderStyle.NONE) HorizontalAlignment.LEFT else HorizontalAlignment.CENTER
    wrapText = true
    borderLeft = border
    borderRight = border
    borderTop = border
    borderBottom = border
  }

  private fun copy(base: CellStyle, format: String = base.dataFormatString): CellStyle = workbook.createCellStyle().apply {
    cloneStyleFrom(base)
    dataFormat = workbook.createDataFormat().getFormat(format)
  }

  private fun moneyStyle(base: CellStyle): CellStyle = copy(base, MONEY_FORMAT).apply {
    alignment = HorizontalAlignment.RIGHT
    wrapText = false
    shrinkToFit = true
  }

  private companion object {
    const val DATE_FORMAT = "dd.mm.yyyy"
    const val PERCENT_FORMAT = "0.00%"
    const val MONEY_FORMAT = "#,##0.00;-#,##0.00"
  }
}
