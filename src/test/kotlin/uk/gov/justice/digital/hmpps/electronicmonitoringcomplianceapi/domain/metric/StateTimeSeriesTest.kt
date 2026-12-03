package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.Instant

class StateTimeSeriesTest {

  private val now =
    Instant.parse("2026-01-01T10:00:00Z")

  @Test
  fun `it should order transitions chronologically`() {
    val first = MetricDatapoint(now, 0.0)
    val second = MetricDatapoint(now.plusSeconds(30), 1.0)

    val series = StateTimeSeries(
      listOf(second, first),
    )

    assertThat(series.datapoints)
      .containsExactly(first, second)
  }

  @Test
  fun `it should carry forward the last known state`() {
    val series = StateTimeSeries(
      listOf(
        MetricDatapoint(now.minusSeconds(600), 1.0),
      ),
    )

    assertThat(series.valueFor(now, now.plusSeconds(60)))
      .isEqualTo(1.0)
  }

  @Test
  fun `it should return the latest state within a period`() {
    val series = StateTimeSeries(
      listOf(
        MetricDatapoint(now.minusSeconds(60), 0.0),
        MetricDatapoint(now.plusSeconds(30), 1.0),
      ),
    )

    assertThat(series.valueFor(now, now.plusSeconds(60)))
      .isEqualTo(1.0)
  }

  @Test
  fun `it should include transitions at the start of a period`() {
    val series = StateTimeSeries(
      listOf(
        MetricDatapoint(now.minusSeconds(60), 0.0),
        MetricDatapoint(now, 1.0),
      ),
    )

    assertThat(series.valueFor(now, now.plusSeconds(60)))
      .isEqualTo(1.0)
  }

  @Test
  fun `it should exclude transitions at the end of a period`() {
    val series = StateTimeSeries(
      listOf(
        MetricDatapoint(now.minusSeconds(60), 0.0),
        MetricDatapoint(now.plusSeconds(60), 1.0),
      ),
    )

    assertThat(series.valueFor(now, now.plusSeconds(60)))
      .isEqualTo(0.0)
  }

  @Test
  fun `it should not use future transitions`() {
    val series = StateTimeSeries(
      listOf(
        MetricDatapoint(now.plusSeconds(120), 1.0),
      ),
    )

    assertThat(series.valueFor(now, now.plusSeconds(60)))
      .isNull()
  }

  @Test
  fun `it should preserve a known zero state`() {
    val series = StateTimeSeries(
      listOf(
        MetricDatapoint(now.minusSeconds(60), 0.0),
      ),
    )

    assertThat(series.valueFor(now, now.plusSeconds(60)))
      .isEqualTo(0.0)
  }

  @Test
  fun `it should return null when the initial state is unknown`() {
    val series = StateTimeSeries(emptyList())

    assertThat(series.valueFor(now, now.plusSeconds(60)))
      .isNull()
  }

  @Test
  fun `it should project state across multiple periods`() {
    val series = StateTimeSeries(
      listOf(
        MetricDatapoint(now, 0.0),
        MetricDatapoint(now.plusSeconds(60), 1.0),
        MetricDatapoint(now.plusSeconds(240), 0.0),
      ),
    )

    val values = (0L..4L).map { period ->
      series.valueFor(
        from = now.plusSeconds(period * 60),
        to = now.plusSeconds((period + 1) * 60),
      )
    }

    assertThat(values)
      .containsExactly(0.0, 1.0, 1.0, 1.0, 0.0)
  }

  @Test
  fun `it should reject a reversed period`() {
    val series = StateTimeSeries(emptyList())

    assertThatThrownBy {
      series.valueFor(now, now.minusSeconds(60))
    }.isInstanceOf(IllegalArgumentException::class.java)
  }

  @Test
  fun `it should reject an empty period`() {
    val series = StateTimeSeries(emptyList())

    assertThatThrownBy {
      series.valueFor(now, now)
    }.isInstanceOf(IllegalArgumentException::class.java)
  }
}
