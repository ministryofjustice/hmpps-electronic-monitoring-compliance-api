package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.metrics.BatteryPercentageMetric

class MetricRegistryTest {

  private val batteryMetric = BatteryPercentageMetric()

  @Test
  fun `it should return registered metrics`() {
    val registry = MetricRegistry(listOf(batteryMetric))

    assertThat(registry.getAll())
      .containsExactly(batteryMetric)
  }

  @Test
  fun `it should find a metric by id`() {
    val registry = MetricRegistry(listOf(batteryMetric))

    assertThat(
      registry.findById(MetricId("battery-percentage")),
    ).isEqualTo(batteryMetric)
  }

  @Test
  fun `it should return null for an unknown metric`() {
    val registry = MetricRegistry(listOf(batteryMetric))

    assertThat(
      registry.findById(MetricId("unknown")),
    ).isNull()
  }

  @Test
  fun `it should reject duplicate metric ids`() {
    assertThatThrownBy {
      MetricRegistry(
        listOf(
          BatteryPercentageMetric(),
          BatteryPercentageMetric(),
        ),
      )
    }.isInstanceOf(IllegalArgumentException::class.java)
  }
}
