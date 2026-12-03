package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.metric

import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricDimension
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricUnit

data class MetricDefinition(
  val id: MetricId,
  val name: String,
  val unit: MetricUnit,
  val dimensions: Set<MetricDimension>,
)
