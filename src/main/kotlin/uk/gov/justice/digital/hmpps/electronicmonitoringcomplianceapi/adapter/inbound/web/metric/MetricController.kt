package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.adapter.inbound.web.metric

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.metric.GetMetric
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.metric.ListMetrics
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricId
import java.time.Duration
import java.time.Instant

@RestController
@RequestMapping("/v1/metrics")
class MetricController(
  private val listMetrics: ListMetrics,
  private val getMetric: GetMetric,
) {
  @GetMapping
  fun list(): List<MetricDefinitionResponse> = listMetrics.execute()
    .map(MetricDefinitionResponse::from)

  @GetMapping("/{metricId}")
  fun get(
    @PathVariable metricId: String,
    @RequestParam activationId: Long,
    @RequestParam from: Instant,
    @RequestParam to: Instant,
    @RequestParam(required = false) period: String?,
  ): MetricResponse = MetricResponse.from(
    getMetric.execute(
      metricId = MetricId(metricId),
      activationId = DeviceActivationId(activationId),
      from = from,
      to = to,
      period = period?.let(Duration::parse),
    ),
  )
}
