package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.metric

import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricRegistry

@Service
class ListMetrics(
  private val metricRegistry: MetricRegistry,
) {
  fun execute(): List<MetricDefinition> = metricRegistry.getAll().map { metric ->
    MetricDefinition(
      id = metric.id,
      name = metric.name,
      unit = metric.unit,
      dimensions = metric.dimensions,
    )
  }
}
