package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.metric

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricDimension
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricRegistry
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricUnit
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.metrics.BatteryPercentageMetric

class ListMetricsTest {

  @Test
  fun `it should return registered metric definitions`() {
    val registry = MetricRegistry(
      listOf(BatteryPercentageMetric()),
    )

    val result = ListMetrics(registry).execute()

    assertThat(result).containsExactly(
      MetricDefinition(
        id = MetricId("battery-percentage"),
        name = "Battery percentage",
        unit = MetricUnit.PERCENTAGE,
        dimensions = setOf(
          MetricDimension(
            name = "activationId",
            displayName = "Device activation ID",
          ),
        ),
      ),
    )
  }

  @Test
  fun `it should return no definitions when no metrics are registered`() {
    val registry = MetricRegistry(emptyList())

    assertThat(ListMetrics(registry).execute()).isEmpty()
  }
}
