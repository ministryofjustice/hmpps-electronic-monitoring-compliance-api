package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.Instant

class ObservedTimeSeriesTest {

  private val now =
    Instant.parse("2026-01-01T10:00:00Z")

  @Test
  fun `it should order datapoints chronologically`() {
    val first = MetricDatapoint(now, 25.0)
    val second = MetricDatapoint(now.plusSeconds(30), 20.0)

    val series = ObservedTimeSeries(
      listOf(second, first),
    )

    assertThat(series.datapoints)
      .containsExactly(first, second)
  }

  @Test
  fun `it should return the latest observation within a period`() {
    val series = ObservedTimeSeries(
      listOf(
        MetricDatapoint(now, 25.0),
        MetricDatapoint(now.plusSeconds(30), 20.0),
      ),
    )

    assertThat(series.valueFor(now, now.plusSeconds(60)))
      .isEqualTo(20.0)
  }

  @Test
  fun `it should include observations at the start of a period`() {
    val series = ObservedTimeSeries(
      listOf(MetricDatapoint(now, 25.0)),
    )

    assertThat(series.valueFor(now, now.plusSeconds(60)))
      .isEqualTo(25.0)
  }

  @Test
  fun `it should exclude observations at the end of a period`() {
    val series = ObservedTimeSeries(
      listOf(
        MetricDatapoint(now.plusSeconds(60), 25.0),
      ),
    )

    assertThat(series.valueFor(now, now.plusSeconds(60)))
      .isNull()
  }

  @Test
  fun `it should not carry forward previous observations`() {
    val series = ObservedTimeSeries(
      listOf(
        MetricDatapoint(now.minusSeconds(1), 25.0),
      ),
    )

    assertThat(series.valueFor(now, now.plusSeconds(60)))
      .isNull()
  }

  @Test
  fun `it should preserve zero values`() {
    val series = ObservedTimeSeries(
      listOf(MetricDatapoint(now, 0.0)),
    )

    assertThat(series.valueFor(now, now.plusSeconds(60)))
      .isEqualTo(0.0)
  }

  @Test
  fun `it should return null when there are no datapoints`() {
    val series = ObservedTimeSeries(emptyList())

    assertThat(series.valueFor(now, now.plusSeconds(60)))
      .isNull()
  }

  @Test
  fun `it should reject a reversed period`() {
    val series = ObservedTimeSeries(emptyList())

    assertThatThrownBy {
      series.valueFor(now, now.minusSeconds(60))
    }.isInstanceOf(IllegalArgumentException::class.java)
  }

  @Test
  fun `it should reject an empty period`() {
    val series = ObservedTimeSeries(emptyList())

    assertThatThrownBy {
      series.valueFor(now, now)
    }.isInstanceOf(IllegalArgumentException::class.java)
  }
}
