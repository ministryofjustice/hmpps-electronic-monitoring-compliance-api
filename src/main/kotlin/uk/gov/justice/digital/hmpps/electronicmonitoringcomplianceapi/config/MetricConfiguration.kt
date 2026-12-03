package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricRegistry
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.metrics.BatteryPercentageMetric

@Configuration
class MetricConfiguration {

  @Bean
  fun metricRegistry(): MetricRegistry = MetricRegistry(
    listOf(
      BatteryPercentageMetric(),
    ),
  )
}
