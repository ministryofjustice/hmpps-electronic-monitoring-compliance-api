package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric

import java.time.Instant

data class MetricSample(
  val from: Instant,
  val to: Instant,
  val value: Double?,
)
