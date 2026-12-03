package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.adapter.inbound.web.metric

import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.metric.MetricResult
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.metric.MetricResultDatapoint
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricUnit
import java.time.Instant

data class MetricResponse(
  val metricId: String,
  val activationId: Long,
  val unit: MetricUnit,
  val from: Instant,
  val to: Instant,
  val period: String?,
  val datapoints: List<MetricResultDatapoint>,
) {
  companion object {
    fun from(result: MetricResult) = MetricResponse(
      metricId = result.metricId.value,
      activationId = result.activationId.value,
      unit = result.unit,
      from = result.from,
      to = result.to,
      period = result.period?.toString(),
      datapoints = result.datapoints,
    )
  }
}
