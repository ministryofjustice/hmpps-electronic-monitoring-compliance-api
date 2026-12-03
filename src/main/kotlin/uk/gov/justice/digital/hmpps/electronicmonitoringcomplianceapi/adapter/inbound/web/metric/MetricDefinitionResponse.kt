package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.adapter.inbound.web.metric

import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.metric.MetricDefinition
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricDimension
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricUnit

data class MetricDefinitionResponse(
  val id: String,
  val name: String,
  val unit: MetricUnit,
  val dimensions: Set<MetricDimension>,
) {
  companion object {
    fun from(definition: MetricDefinition) = MetricDefinitionResponse(
      id = definition.id.value,
      name = definition.name,
      unit = definition.unit,
      dimensions = definition.dimensions,
    )
  }
}
