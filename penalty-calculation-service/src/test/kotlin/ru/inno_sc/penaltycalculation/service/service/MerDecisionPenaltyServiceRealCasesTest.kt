package ru.inno_sc.penaltycalculation.service.service

import java.math.BigDecimal
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.convention.TestBean
import ru.inno_sc.penaltycalculation.api.penalty.request.MerDecisionCalculatePenaltyRequestDto
import ru.inno_sc.penaltycalculation.service.AbstractTest.Companion.date
import ru.inno_sc.penaltycalculation.service.Application
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ObjectNode

@SpringBootTest(classes = [Application::class])
class MerDecisionPenaltyServiceRealCasesTest {
  @TestBean(methodName = "fixedClock", enforceOverride = true)
  private lateinit var clock: Clock

  @Autowired
  private lateinit var service: MerDecisionPenaltyCalculationService

  @Autowired
  private lateinit var mapper: JsonMapper

  @Test
  fun `ROGA I KORYTA`() {
    val request = readRequest("Г-0029_№3_29.10.2026.json")
    val result = service.calculate(request)

    assertEquals(3, result.stageNumber)
    assertEquals("70-2026-000029", result.contractNumber)
    assertEquals(BigDecimal("50000000"), result.stageAmount)
    assertEquals(date("29.10.2026"), result.calculationDate)

    // 1. Неустойка по задержке отчётности
    // 1.1 Первая сдача
    assertEquals(listOf(date("24.12.2025"), date("25.12.2025")), result.reportingDelayPenalty.initialSubmissionDaysForCalculation)
    assertEquals(2, result.reportingDelayPenalty.initialSubmissionDaysForCalculation.size)

    // Доработка отчётов
    // 1.2 Грант
    assertEquals(listOf(date("12.03.2026"), date("18.03.2026")), result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly)
    assertEquals(2, result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.grantReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.grantReport.daysForCalculationRevisionsOnly
    )
    assertEquals(2, result.reportingDelayPenalty.grantReport.daysForCalculationRevisionsOnly.size)

    // 1.3 Внебюджет
    assertEquals(
      listOf(date("12.03.2026"), date("18.03.2026"), date("19.03.2026")),
      result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly,
    )
    assertEquals(3, result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.extraBudgetReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.extraBudgetReport.daysForCalculationRevisionsOnly
    )
    assertEquals(3, result.reportingDelayPenalty.extraBudgetReport.daysForCalculationRevisionsOnly.size)

    // 1.4 Технический отчёт
    assertEquals(
      dateRange("30.01.2026", "16.02.2026") + listOf(date("12.03.2026")),
      result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly
    )
    assertEquals(19, result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.technicalReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.technicalReport.daysForCalculationRevisionsOnly
    )
    assertEquals(19, result.reportingDelayPenalty.technicalReport.daysForCalculationRevisionsOnly.size)

    // 1.5 Итого
    assertEquals(
      dateRange("24.12.2025", "25.12.2025") +
        dateRange("30.01.2026", "16.02.2026") +
        listOf(date("12.03.2026")) +
        dateRange("18.03.2026", "19.03.2026"),
      result.reportingDelayPenalty.totalOverdueDays
    )
    assertEquals(23, result.reportingDelayPenalty.totalOverdueDays.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.totalDaysToExclude)
    assertEquals(
      result.reportingDelayPenalty.totalOverdueDays,
      result.reportingDelayPenalty.totalDaysForCalculation
    )
    assertEquals(23, result.reportingDelayPenalty.totalDaysForCalculation.size)
    assertEquals(BigDecimal("366.00"), result.reportingDelayPenalty.keyRatePercentSum)
    assertEquals(BigDecimal("610000.00"), result.reportingDelayPenalty.penalty)

    // 2. Неустойка по просрочке выполнения работ этапа
    assertEquals(
      dateRange("23.12.2025", "10.01.2026"),
      result.stageCompletionPenalty.overdueDays
    )
    assertEquals(BigDecimal("506666.67"), result.stageCompletionPenalty.penalty)
    assertEquals(19, result.stageCompletionPenalty.overdueDays.size)

    // Итог
    assertEquals(42, result.totalDaysForCalculation.size)
    assertEquals(BigDecimal("1116666.67"), result.totalPenalty)
  }

  @Test
  fun `INTRA`() {
    val request = readRequest("Г-0014_№3_02.12.2025.json")
    val result = service.calculate(request)

    assertEquals(3, result.stageNumber)
    assertEquals("70-2025-000014", result.contractNumber)
    assertEquals(BigDecimal("37793453.05"), result.stageAmount)
    assertEquals(date("02.12.2025"), result.calculationDate)

    // 1. Неустойка по задержке отчётности
    // 1.1 Первая сдача
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.initialSubmissionDaysForCalculation)
    assertEquals(0, result.reportingDelayPenalty.initialSubmissionDaysForCalculation.size)

    // Доработка отчётов
    // 1.2 Грант
    assertEquals(
      dateRange("28.10.2025", "30.10.2025") + dateRange("06.11.2025", "18.11.2025"),
      result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly
    )
    assertEquals(16, result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.grantReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.grantReport.daysForCalculationRevisionsOnly
    )
    assertEquals(16, result.reportingDelayPenalty.grantReport.daysForCalculationRevisionsOnly.size)

    // 1.3 Внебюджет
    assertEquals(
      dateRange("28.10.2025", "30.10.2025") + dateRange("06.11.2025", "18.11.2025"),
      result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly
    )
    assertEquals(16, result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.extraBudgetReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.extraBudgetReport.daysForCalculationRevisionsOnly
    )
    assertEquals(16, result.reportingDelayPenalty.extraBudgetReport.daysForCalculationRevisionsOnly.size)

    // 1.4 Технический отчёт
    assertEquals(
      dateRange("21.10.2025", "18.11.2025"),
      result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly
    )
    assertEquals(29, result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.technicalReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.technicalReport.daysForCalculationRevisionsOnly
    )
    assertEquals(29, result.reportingDelayPenalty.technicalReport.daysForCalculationRevisionsOnly.size)

    // 1.5 Итого
    assertEquals(
      dateRange("21.10.2025", "18.11.2025"),
      result.reportingDelayPenalty.totalOverdueDays
    )
    assertEquals(29, result.reportingDelayPenalty.totalOverdueDays.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.totalDaysToExclude)
    assertEquals(
      result.reportingDelayPenalty.totalOverdueDays,
      result.reportingDelayPenalty.totalDaysForCalculation
    )
    assertEquals(29, result.reportingDelayPenalty.totalDaysForCalculation.size)
    assertEquals(BigDecimal("481.50"), result.reportingDelayPenalty.keyRatePercentSum)
    assertEquals(BigDecimal("606584.92"), result.reportingDelayPenalty.penalty)

    // 2. Неустойка по просрочке выполнения работ этапа
    assertEquals(
      dateRange("26.09.2025", "13.10.2025"),
      result.stageCompletionPenalty.overdueDays
    )
    assertEquals(BigDecimal("385493.22"), result.stageCompletionPenalty.penalty)
    assertEquals(18, result.stageCompletionPenalty.overdueDays.size)

    // Итог
    assertEquals(47, result.totalDaysForCalculation.size)
    assertEquals(BigDecimal("992078.14"), result.totalPenalty)
  }

  @Test
  fun `RUMO`() {
    val request = readRequest("Г-0042_№1_10.03.2025.json")
    val result = service.calculate(request)

    assertEquals(1, result.stageNumber)
    assertEquals("70-2025-000042", result.contractNumber)
    assertEquals(BigDecimal("145000000"), result.stageAmount)
    assertEquals(date("10.03.2025"), result.calculationDate)

    // 1. Неустойка по задержке отчётности
    // 1.1 Первая сдача
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.initialSubmissionDaysForCalculation)
    assertEquals(0, result.reportingDelayPenalty.initialSubmissionDaysForCalculation.size)

    // Доработка отчётов
    // 1.2 Грант
    assertEquals(
      dateRange("09.10.2024", "10.10.2024") + listOf(date("16.01.2025")) + dateRange("12.02.2025", "21.02.2025"),
      result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly
    )
    assertEquals(13, result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly.size)
    assertEquals(
      dateRange("12.02.2025", "21.02.2025"),
      result.reportingDelayPenalty.grantReport.daysToExcludeRevisionsOnly
    )
    assertEquals(10, result.reportingDelayPenalty.grantReport.daysToExcludeRevisionsOnly.size)
    assertEquals(
      listOf(date("09.10.2024"), date("10.10.2024"), date("16.01.2025")),
      result.reportingDelayPenalty.grantReport.daysForCalculationRevisionsOnly
    )
    assertEquals(3, result.reportingDelayPenalty.grantReport.daysForCalculationRevisionsOnly.size)

    // 1.3 Внебюджет
    assertEquals(
      listOf(date("09.10.2024")) + dateRange("12.02.2025", "21.02.2025"),
      result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly
    )
    assertEquals(11, result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.extraBudgetReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.extraBudgetReport.daysForCalculationRevisionsOnly
    )
    assertEquals(11, result.reportingDelayPenalty.extraBudgetReport.daysForCalculationRevisionsOnly.size)

    // 1.4 Технический отчёт
    assertEquals(listOf(date("10.10.2024")), result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly)
    assertEquals(1, result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.technicalReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.technicalReport.daysForCalculationRevisionsOnly
    )
    assertEquals(1, result.reportingDelayPenalty.technicalReport.daysForCalculationRevisionsOnly.size)

    // 1.5 Итого
    assertEquals(
      dateRange("09.10.2024", "10.10.2024") + listOf(date("16.01.2025")) + dateRange("12.02.2025", "21.02.2025"),
      result.reportingDelayPenalty.totalOverdueDays
    )
    assertEquals(13, result.reportingDelayPenalty.totalOverdueDays.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.totalDaysToExclude)
    assertEquals(
      result.reportingDelayPenalty.totalOverdueDays,
      result.reportingDelayPenalty.totalDaysForCalculation
    )
    assertEquals(13, result.reportingDelayPenalty.totalDaysForCalculation.size)
    assertEquals(BigDecimal("269.00"), result.reportingDelayPenalty.keyRatePercentSum)
    assertEquals(BigDecimal("1300166.67"), result.reportingDelayPenalty.penalty)

    // 2. Неустойка по просрочке выполнения работ этапа
    assertEquals(emptyList<LocalDate>(), result.stageCompletionPenalty.overdueDays)
    assertEquals(BigDecimal("0.00"), result.stageCompletionPenalty.penalty)
    assertEquals(0, result.stageCompletionPenalty.overdueDays.size)

    // Итог
    assertEquals(13, result.totalDaysForCalculation.size)
    assertEquals(BigDecimal("1300166.67"), result.totalPenalty)
  }

  @Test
  fun `AVRORA`() {
    val request = readRequest("Г-0070_№1_28.08.2026.json")
    val result = service.calculate(request)

    assertEquals(1, result.stageNumber)
    assertEquals("70-2026-000070", result.contractNumber)
    assertEquals(BigDecimal("187500000"), result.stageAmount)
    assertEquals(date("28.08.2026"), result.calculationDate)

    // 1. Неустойка по задержке отчётности
    // 1.1 Первая сдача
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.initialSubmissionDaysForCalculation)
    assertEquals(0, result.reportingDelayPenalty.initialSubmissionDaysForCalculation.size)

    // Доработка отчётов
    // 1.2 Грант
    assertEquals(
      dateRange("27.05.2026", "29.05.2026"),
      result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly
    )
    assertEquals(3, result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.grantReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.grantReport.daysForCalculationRevisionsOnly
    )
    assertEquals(3, result.reportingDelayPenalty.grantReport.daysForCalculationRevisionsOnly.size)

    // 1.3 Внебюджет
    assertEquals(listOf(date("29.05.2026")), result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly)
    assertEquals(1, result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.extraBudgetReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.extraBudgetReport.daysForCalculationRevisionsOnly
    )
    assertEquals(1, result.reportingDelayPenalty.extraBudgetReport.daysForCalculationRevisionsOnly.size)

    // 1.4 Технический отчёт
    assertEquals(
      dateRange("04.07.2026", "06.07.2026"),
      result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly
    )
    assertEquals(3, result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.technicalReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.technicalReport.daysForCalculationRevisionsOnly
    )
    assertEquals(3, result.reportingDelayPenalty.technicalReport.daysForCalculationRevisionsOnly.size)

    // 1.5 Итого
    assertEquals(
      dateRange("27.05.2026", "29.05.2026") + dateRange("04.07.2026", "06.07.2026"),
      result.reportingDelayPenalty.totalOverdueDays
    )
    assertEquals(6, result.reportingDelayPenalty.totalOverdueDays.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.totalDaysToExclude)
    assertEquals(
      result.reportingDelayPenalty.totalOverdueDays,
      result.reportingDelayPenalty.totalDaysForCalculation
    )
    assertEquals(6, result.reportingDelayPenalty.totalDaysForCalculation.size)
    assertEquals(BigDecimal("86.25"), result.reportingDelayPenalty.keyRatePercentSum)
    assertEquals(BigDecimal("539062.50"), result.reportingDelayPenalty.penalty)

    // 2. Неустойка по просрочке выполнения работ этапа
    assertEquals(emptyList<LocalDate>(), result.stageCompletionPenalty.overdueDays)
    assertEquals(BigDecimal("0.00"), result.stageCompletionPenalty.penalty)
    assertEquals(0, result.stageCompletionPenalty.overdueDays.size)

    // Итог
    assertEquals(6, result.totalDaysForCalculation.size)
    assertEquals(BigDecimal("539062.50"), result.totalPenalty)
  }

  @Test
  fun `ZTI`() {
    val request = readRequest("Г-0062_№2_25.06.2026.json")
    val result = service.calculate(request)

    assertEquals(2, result.stageNumber)
    assertEquals("70-2026-000062", result.contractNumber)
    assertEquals(BigDecimal("44255000"), result.stageAmount)
    assertEquals(date("25.06.2026"), result.calculationDate)

    // 1. Неустойка по задержке отчётности
    // 1.1 Первая сдача
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.initialSubmissionDaysForCalculation)
    assertEquals(0, result.reportingDelayPenalty.initialSubmissionDaysForCalculation.size)

    // Доработка отчётов
    // 1.2 Грант
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly)
    assertEquals(0, result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.grantReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.grantReport.daysForCalculationRevisionsOnly
    )
    assertEquals(0, result.reportingDelayPenalty.grantReport.daysForCalculationRevisionsOnly.size)

    // 1.3 Внебюджет
    assertEquals(
      dateRange("20.06.2026", "22.06.2026"),
      result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly
    )
    assertEquals(3, result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.extraBudgetReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.extraBudgetReport.daysForCalculationRevisionsOnly
    )
    assertEquals(3, result.reportingDelayPenalty.extraBudgetReport.daysForCalculationRevisionsOnly.size)

    // 1.4 Технический отчёт
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly)
    assertEquals(0, result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.technicalReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.technicalReport.daysForCalculationRevisionsOnly
    )
    assertEquals(0, result.reportingDelayPenalty.technicalReport.daysForCalculationRevisionsOnly.size)

    // 1.5 Итого
    assertEquals(
      dateRange("20.06.2026", "22.06.2026"),
      result.reportingDelayPenalty.totalOverdueDays
    )
    assertEquals(3, result.reportingDelayPenalty.totalOverdueDays.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.totalDaysToExclude)
    assertEquals(
      result.reportingDelayPenalty.totalOverdueDays,
      result.reportingDelayPenalty.totalDaysForCalculation
    )
    assertEquals(3, result.reportingDelayPenalty.totalDaysForCalculation.size)
    assertEquals(BigDecimal("43.25"), result.reportingDelayPenalty.keyRatePercentSum)
    assertEquals(BigDecimal("63800.96"), result.reportingDelayPenalty.penalty)

    // 2. Неустойка по просрочке выполнения работ этапа
    assertEquals(
      dateRange("16.03.2026", "25.03.2026"),
      result.stageCompletionPenalty.overdueDays
    )
    assertEquals(BigDecimal("226438.08"), result.stageCompletionPenalty.penalty)
    assertEquals(10, result.stageCompletionPenalty.overdueDays.size)

    // Итог
    assertEquals(13, result.totalDaysForCalculation.size)
    assertEquals(BigDecimal("290239.04"), result.totalPenalty)
  }

  @Test
  fun `ZSL SOYUZ`() {
    val request = readRequest("Г-0050_№2_17.07.2026.json")
    val result = service.calculate(request)

    assertEquals(2, result.stageNumber)
    assertEquals("70-2026-000050", result.contractNumber)
    assertEquals(BigDecimal("92754966.11"), result.stageAmount)
    assertEquals(date("17.07.2026"), result.calculationDate)

    // 1. Неустойка по задержке отчётности
    // 1.1 Первая сдача
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.initialSubmissionDaysForCalculation)
    assertEquals(0, result.reportingDelayPenalty.initialSubmissionDaysForCalculation.size)

    // Доработка отчётов
    // 1.2 Грант
    assertEquals(listOf(date("23.06.2026")), result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly)
    assertEquals(1, result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.grantReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.grantReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.grantReport.daysForCalculationRevisionsOnly
    )
    assertEquals(1, result.reportingDelayPenalty.grantReport.daysForCalculationRevisionsOnly.size)

    // 1.3 Внебюджет
    assertEquals(
      dateRange("23.12.2025", "26.12.2025"),
      result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly
    )
    assertEquals(4, result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.extraBudgetReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.extraBudgetReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.extraBudgetReport.daysForCalculationRevisionsOnly
    )
    assertEquals(4, result.reportingDelayPenalty.extraBudgetReport.daysForCalculationRevisionsOnly.size)

    // 1.4 Технический отчёт
    assertEquals(
      dateRange("13.12.2025", "25.05.2026") + dateRange("02.06.2026", "16.06.2026"),
      result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly
    )
    assertEquals(179, result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.technicalReport.daysToExcludeRevisionsOnly)
    assertEquals(
      result.reportingDelayPenalty.technicalReport.overdueDaysRevisionsOnly,
      result.reportingDelayPenalty.technicalReport.daysForCalculationRevisionsOnly
    )
    assertEquals(179, result.reportingDelayPenalty.technicalReport.daysForCalculationRevisionsOnly.size)

    // 1.5 Итого
    assertEquals(
      dateRange("13.12.2025", "25.05.2026") + dateRange("02.06.2026", "16.06.2026") + listOf(date("23.06.2026")),
      result.reportingDelayPenalty.totalOverdueDays
    )
    assertEquals(180, result.reportingDelayPenalty.totalOverdueDays.size)
    assertEquals(emptyList<LocalDate>(), result.reportingDelayPenalty.totalDaysToExclude)
    assertEquals(
      result.reportingDelayPenalty.totalOverdueDays,
      result.reportingDelayPenalty.totalDaysForCalculation
    )
    assertEquals(180, result.reportingDelayPenalty.totalDaysForCalculation.size)
    assertEquals(BigDecimal("2764.25"), result.reportingDelayPenalty.keyRatePercentSum)
    assertEquals(BigDecimal("8546597.17"), result.reportingDelayPenalty.penalty)

    // 2. Неустойка по просрочке выполнения работ этапа
    assertEquals(
      dateRange("26.11.2025", "16.06.2026"),
      result.stageCompletionPenalty.overdueDays
    )
    assertEquals(BigDecimal("9683618.46"), result.stageCompletionPenalty.penalty)
    assertEquals(203, result.stageCompletionPenalty.overdueDays.size)

    // Итог
    assertEquals(383, result.totalDaysForCalculation.size)
    assertEquals(BigDecimal("18230215.63"), result.totalPenalty)
  }

  private fun readRequest(fileName: String): MerDecisionCalculatePenaltyRequestDto {
    val json = requireNotNull(javaClass.getResourceAsStream("/test_cases/$fileName")).use {
      mapper.readTree(it)
    } as ObjectNode
    val request = mapper.treeToValue(json, MerDecisionCalculatePenaltyRequestDto::class.java)
    val contractNumber = request.contractNumber.substringAfter('-').padStart(6, '0')
    return request.copy(contractNumber = "70-${request.calculationDate.year}-$contractNumber")
  }

  private fun dateRange(start: String, end: String): List<LocalDate> = date(start).datesUntil(date(end).plusDays(1)).toList()

  companion object {
    @JvmStatic
    fun fixedClock(): Clock = Clock.fixed(date("29.10.2026").atTime(9, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
  }
}
