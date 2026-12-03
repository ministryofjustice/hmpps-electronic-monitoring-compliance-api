package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric

import java.time.Duration
import java.time.Instant

class TimeSeriesSampler {

  fun sample(
    timeSeries: TimeSeries,
    from: Instant,
    to: Instant,
    period: Duration,
  ): List<MetricSample> {
    require(from.isBefore(to)) {
      "Start must precede end"
    }

    require(!period.isZero && !period.isNegative) {
      "Period must be positive"
    }

    return buildList {
      var periodStart = from

      while (periodStart.isBefore(to)) {
        val remaining = Duration.between(periodStart, to)
        val periodEnd = periodStart.plus(minOf(period, remaining))

        add(
          MetricSample(
            from = periodStart,
            to = periodEnd,
            value = timeSeries.valueFor(
              periodStart,
              periodEnd,
            ),
          ),
        )

        periodStart = periodEnd
      }
    }
  }
}
