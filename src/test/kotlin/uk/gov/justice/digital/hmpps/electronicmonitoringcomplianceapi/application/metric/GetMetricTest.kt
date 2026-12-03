package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.metric

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivation
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricRegistry
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricUnit
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.metrics.BatteryPercentageMetric
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceEvent
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.EventId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.testutils.FakeDeviceActivationStore
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.testutils.FakeDeviceEventStore
import java.time.Duration
import java.time.Instant

class GetMetricTest {

  private val now = Instant.parse("2026-12-03T10:00:00Z")

  private val metric = BatteryPercentageMetric()
  private val registry = MetricRegistry(listOf(metric))

  private val activationId = DeviceActivationId(1L)
  private val deviceId = DeviceId(1121L)

  private val activationStore = FakeDeviceActivationStore()
  private val eventStore = FakeDeviceEventStore()

  private val useCase = GetMetric(
    registry,
    activationStore,
    eventStore,
  )

  @Test
  fun `it should return raw metric datapoints`() {
    activationStore.upsert(createActivation())

    eventStore.saveAll(
      listOf(
        createEvent(id = 1L, statusFlags = 25L),
        createEvent(
          id = 2L,
          startDate = now.plusSeconds(70),
          statusFlags = 23L,
        ),
      ),
    )

    val result = getMetric()

    assertThat(result).isEqualTo(
      MetricResult(
        metricId = metric.id,
        activationId = activationId,
        unit = MetricUnit.PERCENTAGE,
        from = now,
        to = now.plusSeconds(300),
        period = null,
        datapoints = listOf(
          MetricResultDatapoint(now, 25.0),
          MetricResultDatapoint(now.plusSeconds(70), 23.0),
        ),
      ),
    )
  }

  @Test
  fun `it should return sampled metric datapoints`() {
    activationStore.upsert(createActivation())

    eventStore.saveAll(
      listOf(
        createEvent(
          id = 1L,
          startDate = now.plusSeconds(10),
          statusFlags = 25L,
        ),
        createEvent(
          id = 2L,
          startDate = now.plusSeconds(40),
          statusFlags = 23L,
        ),
        createEvent(
          id = 3L,
          startDate = now.plusSeconds(130),
          statusFlags = 20L,
        ),
      ),
    )

    val result = getMetric(
      to = now.plusSeconds(180),
      period = Duration.ofMinutes(1),
    )

    assertThat(result.period)
      .isEqualTo(Duration.ofMinutes(1))

    assertThat(result.datapoints).containsExactly(
      MetricResultDatapoint(now, 23.0),
      MetricResultDatapoint(now.plusSeconds(60), null),
      MetricResultDatapoint(now.plusSeconds(120), 20.0),
    )
  }

  @Test
  fun `it should exclude events belonging to other devices`() {
    activationStore.upsert(createActivation())

    eventStore.saveAll(
      listOf(
        createEvent(id = 1L, statusFlags = 25L),
        createEvent(
          id = 2L,
          deviceId = DeviceId(9999L),
          statusFlags = 10L,
        ),
      ),
    )

    assertThat(getMetric().datapoints).containsExactly(
      MetricResultDatapoint(now, 25.0),
    )
  }

  @Test
  fun `it should exclude unrelated event types`() {
    activationStore.upsert(createActivation())

    eventStore.saveAll(
      listOf(
        createEvent(id = 1L, statusFlags = 25L),
        createEvent(
          id = 2L,
          typeCode = "UNRELATED_EVENT",
          statusFlags = 1L,
        ),
      ),
    )

    assertThat(getMetric().datapoints).containsExactly(
      MetricResultDatapoint(now, 25.0),
    )
  }

  @Test
  fun `it should exclude events outside the requested time range`() {
    activationStore.upsert(
      createActivation(
        activationDate = now.minusSeconds(3600),
      ),
    )

    eventStore.saveAll(
      listOf(
        createEvent(
          id = 1L,
          startDate = now.minusSeconds(1),
        ),
        createEvent(
          id = 2L,
          startDate = now,
          statusFlags = 25L,
        ),
        createEvent(
          id = 3L,
          startDate = now.plusSeconds(300),
        ),
      ),
    )

    assertThat(getMetric().datapoints).containsExactly(
      MetricResultDatapoint(now, 25.0),
    )
  }

  @Test
  fun `it should exclude events before activation`() {
    activationStore.upsert(
      createActivation(
        activationDate = now.plusSeconds(60),
      ),
    )

    eventStore.saveAll(
      listOf(
        createEvent(
          id = 1L,
          startDate = now.plusSeconds(59),
          statusFlags = 30L,
        ),
        createEvent(
          id = 2L,
          startDate = now.plusSeconds(60),
          statusFlags = 25L,
        ),
      ),
    )

    assertThat(getMetric().datapoints).containsExactly(
      MetricResultDatapoint(now.plusSeconds(60), 25.0),
    )
  }

  @Test
  fun `it should exclude events at and after deactivation`() {
    activationStore.upsert(
      createActivation(
        deactivationDate = now.plusSeconds(120),
      ),
    )

    eventStore.saveAll(
      listOf(
        createEvent(
          id = 1L,
          startDate = now.plusSeconds(119),
          statusFlags = 25L,
        ),
        createEvent(
          id = 2L,
          startDate = now.plusSeconds(120),
          statusFlags = 20L,
        ),
        createEvent(
          id = 3L,
          startDate = now.plusSeconds(121),
          statusFlags = 15L,
        ),
      ),
    )

    assertThat(getMetric().datapoints).containsExactly(
      MetricResultDatapoint(now.plusSeconds(119), 25.0),
    )
  }

  @Test
  fun `it should preserve missing periods outside activation boundaries`() {
    activationStore.upsert(
      createActivation(
        activationDate = now.plusSeconds(60),
        deactivationDate = now.plusSeconds(180),
      ),
    )

    eventStore.saveAll(
      listOf(
        createEvent(
          id = 1L,
          startDate = now,
          statusFlags = 30L,
        ),
        createEvent(
          id = 2L,
          startDate = now.plusSeconds(60),
          statusFlags = 25L,
        ),
        createEvent(
          id = 3L,
          startDate = now.plusSeconds(120),
          statusFlags = 20L,
        ),
        createEvent(
          id = 4L,
          startDate = now.plusSeconds(180),
          statusFlags = 15L,
        ),
      ),
    )

    val result = getMetric(
      to = now.plusSeconds(240),
      period = Duration.ofMinutes(1),
    )

    assertThat(result.datapoints).containsExactly(
      MetricResultDatapoint(now, null),
      MetricResultDatapoint(now.plusSeconds(60), 25.0),
      MetricResultDatapoint(now.plusSeconds(120), 20.0),
      MetricResultDatapoint(now.plusSeconds(180), null),
    )
  }

  @Test
  fun `it should return no raw datapoints when the query precedes activation`() {
    activationStore.upsert(
      createActivation(
        activationDate = now.plusSeconds(600),
      ),
    )

    assertThat(getMetric().datapoints).isEmpty()
  }

  @Test
  fun `it should return no raw datapoints when the query follows deactivation`() {
    activationStore.upsert(
      createActivation(
        activationDate = now.minusSeconds(600),
        deactivationDate = now.minusSeconds(60),
      ),
    )

    assertThat(getMetric().datapoints).isEmpty()
  }

  @Test
  fun `it should return missing samples when the query is outside the activation`() {
    activationStore.upsert(
      createActivation(
        activationDate = now.plusSeconds(600),
      ),
    )

    val result = getMetric(
      to = now.plusSeconds(120),
      period = Duration.ofMinutes(1),
    )

    assertThat(result.datapoints).containsExactly(
      MetricResultDatapoint(now, null),
      MetricResultDatapoint(now.plusSeconds(60), null),
    )
  }

  @Test
  fun `it should return no raw datapoints when there are no events`() {
    activationStore.upsert(createActivation())

    assertThat(getMetric().datapoints).isEmpty()
  }

  @Test
  fun `it should return missing samples when there are no events`() {
    activationStore.upsert(createActivation())

    val result = getMetric(
      to = now.plusSeconds(120),
      period = Duration.ofMinutes(1),
    )

    assertThat(result.datapoints).containsExactly(
      MetricResultDatapoint(now, null),
      MetricResultDatapoint(now.plusSeconds(60), null),
    )
  }

  @Test
  fun `it should reject an unknown metric`() {
    activationStore.upsert(createActivation())

    assertThatThrownBy {
      getMetric(metricId = MetricId("unknown"))
    }.isInstanceOf(MetricNotFoundException::class.java)
  }

  @Test
  fun `it should reject an unknown activation`() {
    assertThatThrownBy {
      getMetric()
    }.isInstanceOf(
      MetricActivationNotFoundException::class.java,
    )
  }

  @Test
  fun `it should reject a reversed time range`() {
    assertThatThrownBy {
      getMetric(to = now.minusSeconds(60))
    }.isInstanceOf(IllegalArgumentException::class.java)
      .hasMessage("From must precede to")
  }

  @Test
  fun `it should reject an empty time range`() {
    assertThatThrownBy {
      getMetric(to = now)
    }.isInstanceOf(IllegalArgumentException::class.java)
      .hasMessage("From must precede to")
  }

  @Test
  fun `it should reject a query exceeding seven days`() {
    assertThatThrownBy {
      getMetric(
        to = now.plus(Duration.ofDays(7)).plusSeconds(1),
      )
    }.isInstanceOf(IllegalArgumentException::class.java)
      .hasMessage("Metric query cannot exceed 7 days")
  }

  @Test
  fun `it should accept a query of exactly seven days`() {
    activationStore.upsert(createActivation())

    val result = getMetric(
      to = now.plus(Duration.ofDays(7)),
    )

    assertThat(result.datapoints).isEmpty()
  }

  @Test
  fun `it should reject a period shorter than one minute`() {
    assertThatThrownBy {
      getMetric(period = Duration.ofSeconds(59))
    }.isInstanceOf(IllegalArgumentException::class.java)
      .hasMessage("Period must be at least one minute")
  }

  @Test
  fun `it should reject a zero period`() {
    assertThatThrownBy {
      getMetric(period = Duration.ZERO)
    }.isInstanceOf(IllegalArgumentException::class.java)
      .hasMessage("Period must be at least one minute")
  }

  @Test
  fun `it should reject a negative period`() {
    assertThatThrownBy {
      getMetric(period = Duration.ofMinutes(-1))
    }.isInstanceOf(IllegalArgumentException::class.java)
      .hasMessage("Period must be at least one minute")
  }

  private fun getMetric(
    metricId: MetricId = metric.id,
    from: Instant = now,
    to: Instant = now.plusSeconds(300),
    period: Duration? = null,
  ): MetricResult = useCase.execute(
    metricId = metricId,
    activationId = activationId,
    from = from,
    to = to,
    period = period,
  )

  private fun createActivation(
    activationDate: Instant = now,
    deactivationDate: Instant? = null,
  ) = DeviceActivation(
    id = activationId,
    deviceId = deviceId,
    activationDate = activationDate,
    deactivationDate = deactivationDate,
  )

  private fun createEvent(
    id: Long = 1L,
    deviceId: DeviceId = this.deviceId,
    startDate: Instant = now,
    statusFlags: Long? = 25L,
    typeCode: String = BatteryPercentageMetric.EVENT_TYPE,
  ) = DeviceEvent(
    id = EventId(id),
    deviceId = deviceId,
    recordedDate = startDate,
    startDate = startDate,
    statusFlags = statusFlags,
    typeCode = typeCode,
  )
}
