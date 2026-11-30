package ru.inno_sc.penaltycalculation.service.util

import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import ru.inno_sc.penaltycalculation.service.AbstractTest.Companion.date
import ru.inno_sc.penaltycalculation.service.util.DateUtils.getConsecutivePeriods

class DateUtilsTest {
  @Test
  fun `should return empty list for empty input`() {
    assertEquals(
      emptyList<Pair<LocalDate, LocalDate>>(),
      getConsecutivePeriods(emptyList())
    )
  }

  @Test
  fun `should return single day period for single date`() {
    assertEquals(
      listOf(date("01.12.2026") to date("01.12.2026")),
      getConsecutivePeriods(
        listOf(date("01.12.2026"))
      )
    )
  }

  @Test
  fun `should return single period for consecutive dates`() {
    assertEquals(
      listOf(date("01.12.2026") to date("04.12.2026")),
      getConsecutivePeriods(
        listOf(
          date("01.12.2026"),
          date("02.12.2026"),
          date("03.12.2026"),
          date("04.12.2026")
        )
      )
    )
  }

  @Test
  fun `should split dates into multiple consecutive periods`() {
    assertEquals(
      listOf(
        date("01.12.2026") to date("03.12.2026"),
        date("05.12.2026") to date("06.12.2026"),
        date("09.12.2026") to date("09.12.2026")
      ),
      getConsecutivePeriods(
        listOf(
          date("01.12.2026"),
          date("02.12.2026"),
          date("03.12.2026"),
          date("05.12.2026"),
          date("06.12.2026"),
          date("09.12.2026")
        )
      )
    )
  }

  @Test
  fun `should return separate periods for non consecutive dates`() {
    assertEquals(
      listOf(
        date("01.12.2026") to date("01.12.2026"),
        date("03.12.2026") to date("03.12.2026"),
        date("05.12.2026") to date("05.12.2026")
      ),
      getConsecutivePeriods(
        listOf(
          date("01.12.2026"),
          date("03.12.2026"),
          date("05.12.2026")
        )
      )
    )
  }

  @Test
  fun `should handle consecutive dates across month boundary`() {
    assertEquals(
      listOf(date("30.11.2026") to date("02.12.2026")),
      getConsecutivePeriods(
        listOf(
          date("30.11.2026"),
          date("01.12.2026"),
          date("02.12.2026")
        )
      )
    )
  }

  @Test
  fun `should handle consecutive dates across year boundary`() {
    assertEquals(
      listOf(date("31.12.2025") to date("02.01.2026")),
      getConsecutivePeriods(
        listOf(
          date("31.12.2025"),
          date("01.01.2026"),
          date("02.01.2026")
        )
      )
    )
  }

  @Test
  fun `should handle leap year`() {
    assertEquals(
      listOf(date("28.02.2024") to date("01.03.2024")),
      getConsecutivePeriods(
        listOf(
          date("28.02.2024"),
          date("29.02.2024"),
          date("01.03.2024")
        )
      )
    )
  }

  @Test
  fun `should handle non leap year`() {
    assertEquals(
      listOf(date("28.02.2025") to date("01.03.2025")),
      getConsecutivePeriods(
        listOf(
          date("28.02.2025"),
          date("01.03.2025")
        )
      )
    )
  }

  @Test
  fun `should handle maximum supported date`() {
    assertEquals(
      listOf(LocalDate.MAX.minusDays(1) to LocalDate.MAX),
      getConsecutivePeriods(
        listOf(
          LocalDate.MAX.minusDays(1),
          LocalDate.MAX
        )
      )
    )
  }

  @Test
  fun `should reject duplicate dates`() {
    assertThrows(IllegalArgumentException::class.java) {
      getConsecutivePeriods(
        listOf(
          date("01.12.2026"),
          date("02.12.2026"),
          date("02.12.2026")
        )
      )
    }
  }

  @Test
  fun `should reject unsorted dates`() {
    assertThrows(IllegalArgumentException::class.java) {
      getConsecutivePeriods(
        listOf(
          date("01.12.2026"),
          date("05.12.2026"),
          date("03.12.2026")
        )
      )
    }
  }
}
