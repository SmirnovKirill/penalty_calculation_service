package ru.inno_sc.penaltycalculation.service.service

import java.math.BigDecimal
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import ru.inno_sc.penaltycalculation.api.penalty.request.DayRangeDto
import ru.inno_sc.penaltycalculation.api.penalty.request.DaysToExcludeDto
import ru.inno_sc.penaltycalculation.api.penalty.request.MerDecisionCalculatePenaltyRequestDto
import ru.inno_sc.penaltycalculation.api.penalty.request.MerDecisionExtraBudgetReportDto
import ru.inno_sc.penaltycalculation.api.penalty.request.MerDecisionGrantReportDto
import ru.inno_sc.penaltycalculation.api.penalty.request.MerDecisionTechnicalReportDto
import ru.inno_sc.penaltycalculation.api.penalty.request.ReportCaseDto
import ru.inno_sc.penaltycalculation.service.AbstractTest
import ru.inno_sc.penaltycalculation.service.AbstractTest.Companion.date

class MerDecisionPenaltyCalculationServiceTest : AbstractTest() {
  @Autowired
  private lateinit var service: MerDecisionPenaltyCalculationService

  @Test
  fun `all penalty kinds exclude planned day and include actual day`() {
    val request = request()
    val result = service.calculate(
      request.copy(
        reportPlannedSubmissionDate = date("24.02.2026"),
        grantReport = MerDecisionGrantReportDto(
          cases = listOf(case("02.03.2026", "08.03.2026")),
          reportApprovalDate = date("17.03.2026"),
          daysToExclude = DaysToExcludeDto(),
        ),
        technicalReport = request.technicalReport.copy(
          plannedCompletionDate = date("05.03.2026"),
          actualCompletionDate = date("08.03.2026"),
        ),
      )
    )

    assertEquals(days("25.02.2026", "26.02.2026", "27.02.2026"), result.reportingDelayPenalty.initialSubmissionDaysForCalculation)
    assertEquals(days("06.03.2026", "07.03.2026", "08.03.2026"), result.reportingDelayPenalty.grantReport.daysForCalculationRevisionsOnly)
    assertEquals(
      days("25.02.2026", "26.02.2026", "27.02.2026", "06.03.2026", "07.03.2026", "08.03.2026"),
      result.reportingDelayPenalty.totalDaysForCalculation
    )
    assertEquals(days("06.03.2026", "07.03.2026", "08.03.2026"), result.stageCompletionPenalty.overdueDays)
    assertEquals(BigDecimal("310.00"), result.reportingDelayPenalty.penalty)
    assertEquals(BigDecimal("155.00"), result.stageCompletionPenalty.penalty)
    assertEquals(BigDecimal("465.00"), result.totalPenalty)
  }

  @Test
  fun `both penalties use the rate of each overdue day across a rate change`() {
    val request = request()
    val result = service.calculate(
      request.copy(
        reportPlannedSubmissionDate = date("14.02.2026"),
        reportActualSubmissionDate = date("16.02.2026"),
        technicalReport = request.technicalReport.copy(
          plannedCompletionDate = date("14.02.2026"),
          actualCompletionDate = date("16.02.2026"),
        ),
      )
    )

    val keyRatesByDay = mapOf(
      date("15.02.2026") to BigDecimal("16.00"),
      date("16.02.2026") to BigDecimal("15.50"),
    )
    assertEquals(keyRatesByDay, result.reportingDelayPenalty.keyRatesByDay)
    assertEquals(keyRatesByDay, result.stageCompletionPenalty.keyRatesByDay)
    assertEquals(BigDecimal("105.00"), result.reportingDelayPenalty.penalty)
    assertEquals(BigDecimal("105.00"), result.stageCompletionPenalty.penalty)
    assertEquals(BigDecimal("210.00"), result.totalPenalty)
  }

  @Test
  fun `completion counts holidays across the year boundary`() {
    val request = request()
    val result = service.calculateStageCompletionPenalty(
      request.copy(
        technicalReport = request.technicalReport.copy(
          plannedCompletionDate = date("31.12.2025"),
          actualCompletionDate = date("05.01.2026"),
        )
      )
    )

    assertEquals(days("01.01.2026", "02.01.2026", "03.01.2026", "04.01.2026", "05.01.2026"), result.overdueDays)
  }

  @Test
  fun `reporting combines initial delay with unique days of all reports including weekends`() {
    val request = request().copy(
      reportPlannedSubmissionDate = date("25.02.2026"),
      grantReport = MerDecisionGrantReportDto(
        cases = listOf(case("02.03.2026", "09.03.2026")),
        reportApprovalDate = date("10.03.2026"),
        daysToExclude = DaysToExcludeDto(),
      ),
      extraBudgetReport = MerDecisionExtraBudgetReportDto(
        cases = listOf(case("02.03.2026", "06.03.2026")),
        reportApprovalDate = date("10.03.2026"),
        daysToExclude = DaysToExcludeDto(),
      ),
    )

    val result = service.calculateReportingDelayPenalty(request)

    assertEquals(days("26.02.2026", "27.02.2026"), result.initialSubmissionDaysForCalculation)
    assertEquals(days("06.03.2026", "07.03.2026", "08.03.2026", "09.03.2026"), result.grantReport.daysForCalculationRevisionsOnly)
    assertEquals(days("06.03.2026"), result.extraBudgetReport.daysForCalculationRevisionsOnly)
    assertEquals(emptyList<LocalDate>(), result.technicalReport.daysForCalculationRevisionsOnly)
    assertEquals(
      days("26.02.2026", "27.02.2026", "06.03.2026", "07.03.2026", "08.03.2026", "09.03.2026"),
      result.totalOverdueDays
    )
    assertEquals(emptyList<LocalDate>(), result.totalDaysToExclude)
    assertEquals(
      days("26.02.2026", "27.02.2026", "06.03.2026", "07.03.2026", "08.03.2026", "09.03.2026"),
      result.totalDaysForCalculation
    )
    assertEquals(BigDecimal("310.00"), result.penalty)
  }

  @Test
  fun `disjoint report delays are combined in date order without filling the gaps`() {
    val request = request()
    val result = service.calculateReportingDelayPenalty(
      request.copy(
        grantReport = MerDecisionGrantReportDto(
          cases = listOf(case("04.03.2026", "11.03.2026")),
          reportApprovalDate = date("11.03.2026"),
          daysToExclude = DaysToExcludeDto(),
        ),
        extraBudgetReport = request.extraBudgetReport.copy(cases = listOf(case("02.03.2026", "06.03.2026"))),
        technicalReport = request.technicalReport.copy(cases = listOf(case("03.03.2026", "07.03.2026"))),
      )
    )

    assertEquals(days("11.03.2026"), result.grantReport.daysForCalculationRevisionsOnly)
    assertEquals(days("06.03.2026"), result.extraBudgetReport.daysForCalculationRevisionsOnly)
    assertEquals(days("07.03.2026"), result.technicalReport.daysForCalculationRevisionsOnly)
    assertEquals(days("06.03.2026", "07.03.2026", "11.03.2026"), result.totalDaysForCalculation)
  }

  @Test
  fun `uncorrected attempts keep the original deadline and do not duplicate overdue days`() {
    val request = request().copy(
      grantReport = MerDecisionGrantReportDto(
        cases = listOf(
          case("02.03.2026", "04.03.2026", remarksCorrected = false),
          case("05.03.2026", "06.03.2026", remarksCorrected = false),
          case("09.03.2026", "10.03.2026"),
        ),
        reportApprovalDate = date("10.03.2026"),
        daysToExclude = DaysToExcludeDto(),
      )
    )

    val result = service.calculateReportingDelayPenalty(request)
    val grant = result.grantReport

    assertEquals(listOf(1, 1, 1), grant.cases.map { it.caseNumber })
    assertEquals(days("05.03.2026", "05.03.2026", "05.03.2026"), grant.cases.map { it.plannedSubmissionDate })
    assertEquals(emptyList<LocalDate>(), grant.cases[0].daysForCalculation)
    assertEquals(days("06.03.2026"), grant.cases[1].daysForCalculation)
    assertEquals(
      days("06.03.2026", "07.03.2026", "08.03.2026", "09.03.2026", "10.03.2026"),
      grant.cases[2].daysForCalculation
    )
    assertEquals(days("06.03.2026", "07.03.2026", "08.03.2026", "09.03.2026", "10.03.2026"), result.totalDaysForCalculation)
  }

  @Test
  fun `only corrected attempts advance the case number and get a new deadline`() {
    val request = request().copy(
      grantReport = MerDecisionGrantReportDto(
        cases = listOf(
          case("02.03.2026", "04.03.2026", remarksCorrected = false),
          case("05.03.2026", "06.03.2026"),
          case("10.03.2026", "13.03.2026"),
          case("16.03.2026", "18.03.2026"),
        ),
        reportApprovalDate = date("18.03.2026"),
        daysToExclude = DaysToExcludeDto(),
      )
    )

    val result = service.calculateReportingDelayPenalty(request)

    assertEquals(listOf(1, 1, 2, 3), result.grantReport.cases.map { it.caseNumber })
    assertEquals(
      days("05.03.2026", "05.03.2026", "13.03.2026", "18.03.2026"),
      result.grantReport.cases.map { it.plannedSubmissionDate }
    )
    assertEquals(days("06.03.2026"), result.grantReport.daysForCalculationRevisionsOnly)
    assertEquals(1, result.extraBudgetReport.cases.single().caseNumber)
    assertEquals(1, result.technicalReport.cases.single().caseNumber)
  }

  @Test
  fun `later on-time submission and approval do not extend another reports delay`() {
    val request = request().copy(
      grantReport = MerDecisionGrantReportDto(
        cases = listOf(case("02.03.2026", "06.03.2026")),
        reportApprovalDate = date("20.03.2026"),
        daysToExclude = DaysToExcludeDto(),
      ),
      extraBudgetReport = MerDecisionExtraBudgetReportDto(
        cases = listOf(case("06.03.2026", "10.03.2026")),
        reportApprovalDate = date("20.03.2026"),
        daysToExclude = DaysToExcludeDto(),
      ),
    )

    val result = service.calculateReportingDelayPenalty(request)

    assertEquals(days("06.03.2026"), result.grantReport.daysForCalculationRevisionsOnly)
    assertEquals(emptyList<LocalDate>(), result.extraBudgetReport.daysForCalculationRevisionsOnly)
    assertEquals(days("06.03.2026"), result.totalDaysForCalculation)
  }

  @Test
  fun `dates and overlapping ranges exclude each day once only in their report`() {
    val request = request()
    val result = service.calculate(
      request.copy(
        grantReport = request.grantReport.copy(
          cases = listOf(case("02.03.2026", "10.03.2026")),
          daysToExclude = DaysToExcludeDto(
            days = days("06.03.2026", "08.03.2026", "08.03.2026", "01.03.2026"),
            dayRanges = listOf(
              DayRangeDto(startDate = date("07.03.2026"), endDate = date("08.03.2026")),
              DayRangeDto(startDate = date("08.03.2026"), endDate = date("09.03.2026")),
              DayRangeDto(startDate = date("09.03.2026"), endDate = date("09.03.2026")),
            ),
          ),
        ),
      )
    )

    val reporting = result.reportingDelayPenalty
    val grant = reporting.grantReport
    assertEquals(days("06.03.2026", "07.03.2026", "08.03.2026", "09.03.2026", "10.03.2026"), grant.overdueDaysRevisionsOnly)
    assertEquals(days("06.03.2026", "07.03.2026", "08.03.2026", "09.03.2026"), grant.daysToExcludeRevisionsOnly)
    assertEquals(days("10.03.2026"), grant.daysForCalculationRevisionsOnly)
    assertEquals(date("05.03.2026"), grant.cases.single().plannedSubmissionDate)
    assertEquals(days("06.03.2026", "07.03.2026", "08.03.2026", "09.03.2026"), grant.cases.single().daysToExclude)
    assertEquals(emptyList<LocalDate>(), reporting.extraBudgetReport.daysToExcludeRevisionsOnly)
    assertEquals(emptyList<LocalDate>(), reporting.technicalReport.daysToExcludeRevisionsOnly)
    assertEquals(days("06.03.2026", "07.03.2026", "08.03.2026", "09.03.2026"), reporting.totalDaysToExclude)
    assertEquals(days("10.03.2026"), reporting.totalDaysForCalculation)
    assertEquals(BigDecimal("51.67"), reporting.penalty)
    assertEquals(BigDecimal("51.67"), result.totalPenalty)
  }

  @Test
  fun `one report exclusion keeps a day in totals while another report counts it`() {
    val request = request()
    val result = service.calculate(
      request.copy(
        grantReport = request.grantReport.copy(
          cases = listOf(case("02.03.2026", "07.03.2026")),
          daysToExclude = DaysToExcludeDto(
            dayRanges = listOf(DayRangeDto(startDate = date("06.03.2026"), endDate = date("07.03.2026"))),
          ),
        ),
        extraBudgetReport = request.extraBudgetReport.copy(cases = listOf(case("02.03.2026", "07.03.2026"))),
      )
    )

    val reporting = result.reportingDelayPenalty
    assertEquals(days("06.03.2026", "07.03.2026"), reporting.grantReport.daysToExcludeRevisionsOnly)
    assertEquals(emptyList<LocalDate>(), reporting.grantReport.daysForCalculationRevisionsOnly)
    assertEquals(days("06.03.2026", "07.03.2026"), reporting.extraBudgetReport.daysForCalculationRevisionsOnly)
    assertEquals(emptyList<LocalDate>(), reporting.totalDaysToExclude)
    assertEquals(days("06.03.2026", "07.03.2026"), reporting.totalDaysForCalculation)
    assertEquals(BigDecimal("103.33"), reporting.penalty)
  }

  @Test
  fun `a day is excluded when every report with that overdue day excludes it`() {
    val request = request()
    val result = service.calculate(
      request.copy(
        grantReport = request.grantReport.copy(
          cases = listOf(case("02.03.2026", "07.03.2026")),
          daysToExclude = DaysToExcludeDto(days = days("07.03.2026")),
        ),
        extraBudgetReport = request.extraBudgetReport.copy(
          cases = listOf(case("02.03.2026", "07.03.2026")),
          daysToExclude = DaysToExcludeDto(
            dayRanges = listOf(DayRangeDto(startDate = date("07.03.2026"), endDate = date("07.03.2026"))),
          ),
        ),
      )
    )

    val reporting = result.reportingDelayPenalty
    assertEquals(days("07.03.2026"), reporting.grantReport.daysToExcludeRevisionsOnly)
    assertEquals(days("07.03.2026"), reporting.extraBudgetReport.daysToExcludeRevisionsOnly)
    assertEquals(emptyList<LocalDate>(), reporting.technicalReport.daysToExcludeRevisionsOnly)
    assertEquals(emptyList<LocalDate>(), reporting.technicalReport.overdueDaysRevisionsOnly)
    assertEquals(days("06.03.2026", "07.03.2026"), reporting.totalOverdueDays)
    assertEquals(days("07.03.2026"), reporting.totalDaysToExclude)
    assertEquals(days("06.03.2026"), reporting.totalDaysForCalculation)
    assertEquals(BigDecimal("51.67"), reporting.penalty)
  }

  @Test
  fun `three report intervals stay independent and totals retain any counted day`() {
    val request = request()
    val result = service.calculate(
      request.copy(
        grantReport = request.grantReport.copy(
          cases = listOf(case("02.03.2026", "10.03.2026")),
          daysToExclude = DaysToExcludeDto(
            dayRanges = listOf(DayRangeDto(startDate = date("06.03.2026"), endDate = date("07.03.2026"))),
          ),
        ),
        extraBudgetReport = request.extraBudgetReport.copy(
          cases = listOf(case("02.03.2026", "08.03.2026")),
          daysToExclude = DaysToExcludeDto(
            dayRanges = listOf(DayRangeDto(startDate = date("07.03.2026"), endDate = date("08.03.2026"))),
          ),
        ),
        technicalReport = request.technicalReport.copy(
          cases = listOf(case("02.03.2026", "09.03.2026")),
          daysToExclude = DaysToExcludeDto(
            dayRanges = listOf(DayRangeDto(startDate = date("08.03.2026"), endDate = date("09.03.2026"))),
          ),
        ),
      )
    )

    val reporting = result.reportingDelayPenalty
    assertEquals(days("06.03.2026", "07.03.2026"), reporting.grantReport.daysToExcludeRevisionsOnly)
    assertEquals(days("08.03.2026", "09.03.2026", "10.03.2026"), reporting.grantReport.daysForCalculationRevisionsOnly)
    assertEquals(days("07.03.2026", "08.03.2026"), reporting.extraBudgetReport.daysToExcludeRevisionsOnly)
    assertEquals(days("06.03.2026"), reporting.extraBudgetReport.daysForCalculationRevisionsOnly)
    assertEquals(days("08.03.2026", "09.03.2026"), reporting.technicalReport.daysToExcludeRevisionsOnly)
    assertEquals(days("06.03.2026", "07.03.2026"), reporting.technicalReport.daysForCalculationRevisionsOnly)
    assertEquals(days("06.03.2026", "07.03.2026", "08.03.2026", "09.03.2026", "10.03.2026"), reporting.totalOverdueDays)
    assertEquals(emptyList<LocalDate>(), reporting.totalDaysToExclude)
    assertEquals(days("06.03.2026", "07.03.2026", "08.03.2026", "09.03.2026", "10.03.2026"), reporting.totalDaysForCalculation)
    assertEquals(BigDecimal("258.33"), reporting.penalty)
  }

  @Test
  fun `excluding every revision day preserves original dates and produces zero reporting penalty`() {
    val request = request()
    val result = service.calculate(
      request.copy(
        grantReport = request.grantReport.copy(
          cases = listOf(case("02.03.2026", "06.03.2026")),
          daysToExclude = DaysToExcludeDto(days = days("06.03.2026")),
        ),
        extraBudgetReport = request.extraBudgetReport.copy(
          cases = listOf(case("02.03.2026", "07.03.2026")),
          daysToExclude = DaysToExcludeDto(
            dayRanges = listOf(DayRangeDto(startDate = date("06.03.2026"), endDate = date("07.03.2026"))),
          ),
        ),
        technicalReport = request.technicalReport.copy(
          cases = listOf(case("02.03.2026", "08.03.2026")),
          daysToExclude = DaysToExcludeDto(
            dayRanges = listOf(DayRangeDto(startDate = date("06.03.2026"), endDate = date("08.03.2026"))),
          ),
        ),
      )
    )

    val reporting = result.reportingDelayPenalty
    assertEquals(days("06.03.2026", "07.03.2026", "08.03.2026"), reporting.totalOverdueDays)
    assertEquals(days("06.03.2026", "07.03.2026", "08.03.2026"), reporting.totalDaysToExclude)
    assertEquals(emptyList<LocalDate>(), reporting.totalDaysForCalculation)
    assertEquals(BigDecimal("0.00"), reporting.penalty)
    assertEquals(emptyList<LocalDate>(), result.totalDaysForCalculation)
    assertEquals(BigDecimal("0.00"), result.totalPenalty)
  }

  @Test
  fun `report exclusions never remove initial submission or completion days`() {
    val request = request()
    val result = service.calculate(
      request.copy(
        reportPlannedSubmissionDate = date("26.02.2026"),
        grantReport = request.grantReport.copy(
          cases = listOf(case("02.03.2026", "06.03.2026")),
          daysToExclude = DaysToExcludeDto(
            dayRanges = listOf(DayRangeDto(startDate = date("27.02.2026"), endDate = date("06.03.2026"))),
          ),
        ),
        extraBudgetReport = request.extraBudgetReport.copy(daysToExclude = DaysToExcludeDto(days = days("27.02.2026"))),
        technicalReport = request.technicalReport.copy(
          plannedCompletionDate = date("26.02.2026"),
          actualCompletionDate = date("07.03.2026"),
          daysToExclude = DaysToExcludeDto(
            dayRanges = listOf(DayRangeDto(startDate = date("27.02.2026"), endDate = date("07.03.2026"))),
          ),
        ),
      )
    )

    val reporting = result.reportingDelayPenalty
    assertEquals(days("27.02.2026"), reporting.initialSubmissionDaysForCalculation)
    assertEquals(days("06.03.2026"), reporting.grantReport.daysToExcludeRevisionsOnly)
    assertEquals(emptyList<LocalDate>(), reporting.extraBudgetReport.daysToExcludeRevisionsOnly)
    assertEquals(emptyList<LocalDate>(), reporting.technicalReport.daysToExcludeRevisionsOnly)
    assertEquals(days("27.02.2026", "06.03.2026"), reporting.totalOverdueDays)
    assertEquals(days("06.03.2026"), reporting.totalDaysToExclude)
    assertEquals(days("27.02.2026"), reporting.totalDaysForCalculation)
    assertEquals(BigDecimal("51.67"), reporting.penalty)
    assertEquals(
      days("27.02.2026", "28.02.2026", "01.03.2026", "02.03.2026", "03.03.2026", "04.03.2026", "05.03.2026", "06.03.2026", "07.03.2026"),
      result.stageCompletionPenalty.overdueDays
    )
    assertEquals(
      days(
        "27.02.2026", "27.02.2026", "28.02.2026", "01.03.2026", "02.03.2026", "03.03.2026",
        "04.03.2026", "05.03.2026", "06.03.2026", "07.03.2026",
      ),
      result.totalDaysForCalculation
    )
    assertEquals(BigDecimal("465.00"), result.stageCompletionPenalty.penalty)
    assertEquals(BigDecimal("516.67"), result.totalPenalty)
  }

  @Test
  fun `the same dates in reporting and completion count in both sections`() {
    val request = request()
    val result = service.calculate(
      request.copy(
        reportPlannedSubmissionDate = date("26.02.2026"),
        grantReport = MerDecisionGrantReportDto(
          cases = listOf(case("02.03.2026", "06.03.2026")),
          reportApprovalDate = date("17.03.2026"),
          daysToExclude = DaysToExcludeDto(),
        ),
        technicalReport = request.technicalReport.copy(
          plannedCompletionDate = date("26.02.2026"),
          actualCompletionDate = date("07.03.2026"),
        ),
      )
    )

    assertEquals(days("27.02.2026"), result.reportingDelayPenalty.initialSubmissionDaysForCalculation)
    assertEquals(days("27.02.2026", "06.03.2026"), result.reportingDelayPenalty.totalDaysForCalculation)
    assertEquals(
      days(
        "27.02.2026", "06.03.2026",
        "27.02.2026", "28.02.2026", "01.03.2026", "02.03.2026", "03.03.2026", "04.03.2026", "05.03.2026", "06.03.2026", "07.03.2026",
      ),
      result.totalDaysForCalculation
    )
    assertEquals(BigDecimal("103.33"), result.reportingDelayPenalty.penalty)
    assertEquals(BigDecimal("465.00"), result.stageCompletionPenalty.penalty)
    assertEquals(BigDecimal("568.33"), result.totalPenalty)
  }

  @Test
  fun `reporting and completion are rounded up separately before summing`() {
    val case = case("04.03.2026", "04.03.2026")
    val request = MerDecisionCalculatePenaltyRequestDto(
      formatVersion = 1,
      stageNumber = 1,
      contractNumber = "70-2026-000001",
      stageAmount = BigDecimal("225"),
      calculationDate = date("28.10.2026"),
      reportPlannedSubmissionDate = date("02.03.2026"),
      reportActualSubmissionDate = date("03.03.2026"),
      grantReport = MerDecisionGrantReportDto(
        cases = listOf(case),
        reportApprovalDate = date("18.03.2026"),
        daysToExclude = DaysToExcludeDto(),
      ),
      extraBudgetReport = MerDecisionExtraBudgetReportDto(
        cases = listOf(case),
        reportApprovalDate = date("18.03.2026"),
        daysToExclude = DaysToExcludeDto(),
      ),
      technicalReport = MerDecisionTechnicalReportDto(
        cases = listOf(case),
        reportApprovalDate = date("18.03.2026"),
        plannedCompletionDate = date("02.03.2026"),
        actualCompletionDate = date("03.03.2026"),
        daysToExclude = DaysToExcludeDto(),
      ),
    )

    val result = service.calculate(request)

    assertEquals(1, result.reportingDelayPenalty.totalDaysForCalculation.size)
    assertEquals(1, result.stageCompletionPenalty.overdueDays.size)
    // Каждый раздел: 225 × 15.5 / 100 / 300 = 0.11625 → 0.12 рубля.
    assertEquals(BigDecimal("0.12"), result.reportingDelayPenalty.penalty)
    assertEquals(BigDecimal("0.12"), result.stageCompletionPenalty.penalty)
    // Складываем округлённые суммы: 0.12 + 0.12 = 0.24, а не 0.23.
    assertEquals(BigDecimal("0.24"), result.totalPenalty)
  }

  @Test
  fun `reporting and completion are rounded down separately before summing`() {
    val case = case("04.03.2026", "04.03.2026")
    val request = MerDecisionCalculatePenaltyRequestDto(
      formatVersion = 1,
      stageNumber = 1,
      contractNumber = "70-2026-000001",
      stageAmount = BigDecimal("200"),
      calculationDate = date("28.10.2026"),
      reportPlannedSubmissionDate = date("02.03.2026"),
      reportActualSubmissionDate = date("03.03.2026"),
      grantReport = MerDecisionGrantReportDto(
        cases = listOf(case),
        reportApprovalDate = date("18.03.2026"),
        daysToExclude = DaysToExcludeDto(),
      ),
      extraBudgetReport = MerDecisionExtraBudgetReportDto(
        cases = listOf(case),
        reportApprovalDate = date("18.03.2026"),
        daysToExclude = DaysToExcludeDto(),
      ),
      technicalReport = MerDecisionTechnicalReportDto(
        cases = listOf(case),
        reportApprovalDate = date("18.03.2026"),
        plannedCompletionDate = date("02.03.2026"),
        actualCompletionDate = date("03.03.2026"),
        daysToExclude = DaysToExcludeDto(),
      ),
    )

    val result = service.calculate(request)

    assertEquals(1, result.reportingDelayPenalty.totalDaysForCalculation.size)
    assertEquals(1, result.stageCompletionPenalty.overdueDays.size)
    // Каждый раздел: 200 × 15.5 / 100 / 300 = 0.103333… → 0.10 рубля.
    assertEquals(BigDecimal("0.10"), result.reportingDelayPenalty.penalty)
    assertEquals(BigDecimal("0.10"), result.stageCompletionPenalty.penalty)
    // Складываем округлённые суммы: 0.10 + 0.10 = 0.20, а не 0.21.
    assertEquals(BigDecimal("0.20"), result.totalPenalty)
  }

  private fun request(): MerDecisionCalculatePenaltyRequestDto {
    val case = case("02.03.2026", "05.03.2026")
    return MerDecisionCalculatePenaltyRequestDto(
      formatVersion = 1,
      stageNumber = 1,
      calculationDate = date("28.10.2026"),
      contractNumber = "70-2026-000001",
      stageAmount = BigDecimal("100000"),
      reportPlannedSubmissionDate = date("27.02.2026"),
      reportActualSubmissionDate = date("27.02.2026"),
      grantReport = MerDecisionGrantReportDto(
        cases = listOf(case),
        reportApprovalDate = date("17.03.2026"),
        daysToExclude = DaysToExcludeDto(),
      ),
      extraBudgetReport = MerDecisionExtraBudgetReportDto(
        cases = listOf(case),
        reportApprovalDate = date("17.03.2026"),
        daysToExclude = DaysToExcludeDto(),
      ),
      technicalReport = MerDecisionTechnicalReportDto(
        cases = listOf(case),
        reportApprovalDate = date("17.03.2026"),
        plannedCompletionDate = date("26.02.2026"),
        actualCompletionDate = date("26.02.2026"),
        daysToExclude = DaysToExcludeDto(),
      ),
    )
  }

  private fun case(returned: String, submitted: String, remarksCorrected: Boolean = true) = ReportCaseDto(
    returnedForRevisionDate = date(returned),
    actualSubmissionDate = date(submitted),
    remarksCorrected = remarksCorrected,
  )

  private fun days(vararg values: String): List<LocalDate> = values.map(::date)
}
