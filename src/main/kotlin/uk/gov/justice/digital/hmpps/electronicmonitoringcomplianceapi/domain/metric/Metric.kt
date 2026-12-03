package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric

import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceEvent

interface Metric {
  val id: MetricId
  val name: String
  val unit: MetricUnit

  fun dataRequirements(): MetricDataRequirements

  fun calculate(
    events: List<DeviceEvent>,
  ): TimeSeries
}
