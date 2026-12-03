package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric

import java.time.Instant

interface TimeSeries {
  val datapoints: List<MetricDatapoint>

  /**
   * Returns the metric value for the half-open period [from, to).
   *
   * The sampling strategy is determined by the time-series
   * implementation.
   *
   * Returns null when the value cannot be determined.
   */
  fun valueFor(
    from: Instant,
    to: Instant,
  ): Double?
}
