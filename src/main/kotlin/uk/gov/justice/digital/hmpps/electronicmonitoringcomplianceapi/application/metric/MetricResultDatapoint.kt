package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.metric

import java.time.Instant

data class MetricResultDatapoint(
  val timestamp: Instant,
  val value: Double?,
)
