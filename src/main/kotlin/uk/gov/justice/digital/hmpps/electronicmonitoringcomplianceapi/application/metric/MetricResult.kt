package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.metric

import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricUnit
import java.time.Duration
import java.time.Instant

data class MetricResult(
  val metricId: MetricId,
  val activationId: DeviceActivationId,
  val unit: MetricUnit,
  val from: Instant,
  val to: Instant,
  val period: Duration?,
  val datapoints: List<MetricResultDatapoint>,
)
