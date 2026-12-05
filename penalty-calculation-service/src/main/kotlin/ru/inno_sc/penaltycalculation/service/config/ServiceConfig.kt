package ru.inno_sc.penaltycalculation.service.config

import java.nio.file.Path
import java.nio.file.Paths
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import
import ru.inno_sc.penaltycalculation.service.config.CommonConfig.Companion.CATALOG_DIRECTORY
import ru.inno_sc.penaltycalculation.service.service.KeyRateService
import ru.inno_sc.penaltycalculation.service.service.MerDecisionPenaltyCalculationService
import ru.inno_sc.penaltycalculation.service.service.Pp392PenaltyCalculationService
import ru.inno_sc.penaltycalculation.service.service.ReportRevisionPlannedDateService
import ru.inno_sc.penaltycalculation.service.service.WorkdayService
import ru.inno_sc.penaltycalculation.service.service.catalog.CatalogService
import ru.inno_sc.penaltycalculation.service.service.catalog.loader.CatalogModelLoader
import ru.inno_sc.penaltycalculation.service.service.catalog.loader.KeyRateCatalogModelLoader
import ru.inno_sc.penaltycalculation.service.service.catalog.loader.WorkdayCalendarModelLoader
import ru.inno_sc.penaltycalculation.service.service.excel.MerDecisionExcelPenaltyCalculationService
import ru.inno_sc.penaltycalculation.service.service.excel.Pp392ExcelPenaltyCalculationService
import ru.inno_sc.penaltycalculation.service.validation.MerDecisionPenaltyCalculationValidator
import ru.inno_sc.penaltycalculation.service.validation.Pp392PenaltyCalculationValidator

@Configuration
@Import(
  KeyRateCatalogModelLoader::class,
  WorkdayCalendarModelLoader::class,
  KeyRateService::class,
  WorkdayService::class,
  ReportRevisionPlannedDateService::class,
  Pp392PenaltyCalculationValidator::class,
  Pp392PenaltyCalculationService::class,
  Pp392ExcelPenaltyCalculationService::class,
  MerDecisionPenaltyCalculationValidator::class,
  MerDecisionPenaltyCalculationService::class,
  MerDecisionExcelPenaltyCalculationService::class,
)
class ServiceConfig {
  @Bean
  fun catalogDirectory(): Path = Paths.get(CATALOG_DIRECTORY)

  @Bean
  fun catalogService(catalogDirectory: Path, loaders: List<CatalogModelLoader<*>>): CatalogService =
    CatalogService(catalogDirectory, loaders.associateBy { it.type })
}
