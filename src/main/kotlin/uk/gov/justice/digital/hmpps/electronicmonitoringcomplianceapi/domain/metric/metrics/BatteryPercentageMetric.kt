package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.metrics

import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.Metric
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricDataRequirements
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricDatapoint
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricDimension
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricUnit
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.ObservedTimeSeries
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.TimeSeries
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceEvent

class BatteryPercentageMetric : Metric {

  override val id = MetricId("battery-percentage")

  override val name = "Battery percentage"

  override val unit = MetricUnit.PERCENTAGE

  override val dimensions = setOf(
    MetricDimension(
      name = "activationId",
      displayName = "Device activation ID",
    ),
  )

  override fun dataRequirements() = MetricDataRequirements(
    eventTypeCodes = setOf(EVENT_TYPE),
  )

  override fun calculate(
    events: List<DeviceEvent>,
  ): TimeSeries = ObservedTimeSeries(
    events
      .filter { it.typeCode == EVENT_TYPE }
      .sortedWith(
        compareBy(
          DeviceEvent::startDate,
          DeviceEvent::recordedDate,
          { it.id.value },
        ),
      )
      .mapNotNull { event ->
        event.statusFlags
          ?.takeIf { it in 0L..100L }
          ?.let { percentage ->
            MetricDatapoint(
              timestamp = event.startDate,
              value = percentage.toDouble(),
            )
          }
      },
  )

  companion object {
    const val EVENT_TYPE =
      "EV_REPORT_TRACKER_BATTERY_PERCENTAGE"
  }
}
