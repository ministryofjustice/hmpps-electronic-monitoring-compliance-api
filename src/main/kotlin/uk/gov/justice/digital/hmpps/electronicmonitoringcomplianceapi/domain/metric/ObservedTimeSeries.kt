package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric

import java.time.Instant

class ObservedTimeSeries(
  datapoints: List<MetricDatapoint>,
) : TimeSeries {

  override val datapoints =
    datapoints.sortedBy { it.timestamp }

  override fun valueFor(
    from: Instant,
    to: Instant,
  ): Double? {
    require(from.isBefore(to)) {
      "Period start must precede period end"
    }

    return datapoints
      .lastOrNull {
        !it.timestamp.isBefore(from) &&
          it.timestamp.isBefore(to)
      }
      ?.value
  }
}
