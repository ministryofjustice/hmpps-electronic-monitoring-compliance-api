package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant

class TimeSeriesSamplerTest {

  private val sampler = TimeSeriesSampler()

  private val now =
    Instant.parse("2026-12-03T10:00:00Z")

  @Test
  fun `it should sample a time series into periods`() {
    val series = ObservedTimeSeries(
      listOf(
        MetricDatapoint(now.plusSeconds(10), 25.0),
        MetricDatapoint(now.plusSeconds(70), 23.0),
      ),
    )

    val result = sampler.sample(
      series,
      now,
      now.plusSeconds(120),
      Duration.ofMinutes(1),
    )

    assertThat(result).containsExactly(
      MetricSample(now, now.plusSeconds(60), 25.0),
      MetricSample(
        now.plusSeconds(60),
        now.plusSeconds(120),
        23.0,
      ),
    )
  }

  @Test
  fun `it should preserve missing periods`() {
    val series = ObservedTimeSeries(
      listOf(
        MetricDatapoint(now, 25.0),
        MetricDatapoint(now.plusSeconds(120), 20.0),
      ),
    )

    val result = sampler.sample(
      series,
      now,
      now.plusSeconds(180),
      Duration.ofMinutes(1),
    )

    assertThat(result.map { it.value })
      .containsExactly(25.0, null, 20.0)
  }

  @Test
  fun `it should sample state time series`() {
    val series = StateTimeSeries(
      listOf(
        MetricDatapoint(now.minusSeconds(60), 0.0),
        MetricDatapoint(now.plusSeconds(60), 1.0),
      ),
    )

    val result = sampler.sample(
      series,
      now,
      now.plusSeconds(180),
      Duration.ofMinutes(1),
    )

    assertThat(result.map { it.value })
      .containsExactly(0.0, 1.0, 1.0)
  }

  @Test
  fun `it should include a partial final period`() {
    val result = sampler.sample(
      ObservedTimeSeries(emptyList()),
      now,
      now.plusSeconds(90),
      Duration.ofMinutes(1),
    )

    assertThat(result).containsExactly(
      MetricSample(now, now.plusSeconds(60), null),
      MetricSample(
        now.plusSeconds(60),
        now.plusSeconds(90),
        null,
      ),
    )
  }

  @Test
  fun `it should reject a zero period`() {
    assertThatThrownBy {
      sampler.sample(
        ObservedTimeSeries(emptyList()),
        now,
        now.plusSeconds(60),
        Duration.ZERO,
      )
    }.isInstanceOf(IllegalArgumentException::class.java)
  }

  @Test
  fun `it should reject a negative period`() {
    assertThatThrownBy {
      sampler.sample(
        ObservedTimeSeries(emptyList()),
        now,
        now.plusSeconds(60),
        Duration.ofSeconds(-1),
      )
    }.isInstanceOf(IllegalArgumentException::class.java)
  }

  @Test
  fun `it should reject a reversed time range`() {
    assertThatThrownBy {
      sampler.sample(
        ObservedTimeSeries(emptyList()),
        now,
        now.minusSeconds(60),
        Duration.ofMinutes(1),
      )
    }.isInstanceOf(IllegalArgumentException::class.java)
  }

  @Test
  fun `it should reject an empty time range`() {
    assertThatThrownBy {
      sampler.sample(
        ObservedTimeSeries(emptyList()),
        now,
        now,
        Duration.ofMinutes(1),
      )
    }.isInstanceOf(IllegalArgumentException::class.java)
  }

  @Test
  fun `it should return one sample when the period exceeds the time range`() {
    val series = ObservedTimeSeries(
      listOf(
        MetricDatapoint(now, 25.0),
        MetricDatapoint(now.plusSeconds(30), 20.0),
      ),
    )

    val result = sampler.sample(
      series,
      now,
      now.plusSeconds(60),
      Duration.ofHours(1),
    )

    assertThat(result).containsExactly(
      MetricSample(now, now.plusSeconds(60), 20.0),
    )
  }

  @Test
  fun `it should align periods to the requested start time`() {
    val from = now.plusSeconds(15)

    val result = sampler.sample(
      ObservedTimeSeries(emptyList()),
      from,
      from.plusSeconds(120),
      Duration.ofMinutes(1),
    )

    assertThat(result).containsExactly(
      MetricSample(
        from,
        from.plusSeconds(60),
        null,
      ),
      MetricSample(
        from.plusSeconds(60),
        from.plusSeconds(120),
        null,
      ),
    )
  }

  @Test
  fun `it should handle a period that would otherwise overflow`() {
    val result = sampler.sample(
      ObservedTimeSeries(emptyList()),
      now,
      now.plusSeconds(60),
      Duration.ofSeconds(Long.MAX_VALUE),
    )

    assertThat(result).containsExactly(
      MetricSample(now, now.plusSeconds(60), null),
    )
  }
}
