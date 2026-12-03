package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric

import java.time.Instant

data class MetricDatapoint(
  val timestamp: Instant,
  val value: Double,
)
