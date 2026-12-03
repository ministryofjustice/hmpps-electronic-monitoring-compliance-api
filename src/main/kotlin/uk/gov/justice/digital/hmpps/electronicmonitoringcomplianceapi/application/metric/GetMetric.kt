package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.metric

import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationStore
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricRegistry
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.TimeSeriesSampler
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceEventStore
import java.time.Duration
import java.time.Instant

@Service
class GetMetric(
  private val metricRegistry: MetricRegistry,
  private val activationStore: DeviceActivationStore,
  private val eventStore: DeviceEventStore,
) {
  private val sampler = TimeSeriesSampler()

  fun execute(
    metricId: MetricId,
    activationId: DeviceActivationId,
    from: Instant,
    to: Instant,
    period: Duration?,
  ): MetricResult {
    validateQuery(from, to, period)

    val metric = metricRegistry.findById(metricId)
      ?: throw MetricNotFoundException(metricId)

    val activation = activationStore.findById(activationId)
      ?: throw MetricActivationNotFoundException(activationId)

    val requirements = metric.dataRequirements()

    check(!requirements.requiresPreviousEvent) {
      "Previous-event retrieval is not yet supported"
    }

    val effectiveFrom = maxOf(
      from,
      activation.activationDate,
    )

    val effectiveTo = minOf(
      to,
      activation.deactivationDate ?: to,
    )

    val events = if (effectiveFrom.isBefore(effectiveTo)) {
      eventStore.findByDeviceAndTimeRange(
        deviceId = activation.deviceId,
        from = effectiveFrom,
        to = effectiveTo,
        eventTypeCodes = requirements.eventTypeCodes,
      )
    } else {
      emptyList()
    }

    val timeSeries = metric.calculate(events)

    val datapoints = if (period == null) {
      timeSeries.datapoints.map {
        MetricResultDatapoint(
          timestamp = it.timestamp,
          value = it.value,
        )
      }
    } else {
      sampler.sample(
        timeSeries = timeSeries,
        from = from,
        to = to,
        period = period,
      ).map {
        MetricResultDatapoint(
          timestamp = it.from,
          value = it.value,
        )
      }
    }

    return MetricResult(
      metricId = metricId,
      activationId = activationId,
      unit = metric.unit,
      from = from,
      to = to,
      period = period,
      datapoints = datapoints,
    )
  }

  private fun validateQuery(
    from: Instant,
    to: Instant,
    period: Duration?,
  ) {
    require(from.isBefore(to)) {
      "From must precede to"
    }

    val duration = Duration.between(from, to)

    require(duration <= Duration.ofDays(7)) {
      "Metric query cannot exceed 7 days"
    }

    if (period != null) {
      require(period >= Duration.ofMinutes(1)) {
        "Period must be at least one minute"
      }
    }
  }
}
