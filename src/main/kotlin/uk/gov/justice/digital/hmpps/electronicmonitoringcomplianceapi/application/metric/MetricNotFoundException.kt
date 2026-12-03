package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.metric

import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricId

class MetricNotFoundException(
  id: MetricId,
) : RuntimeException("Metric ${id.value} not found")
