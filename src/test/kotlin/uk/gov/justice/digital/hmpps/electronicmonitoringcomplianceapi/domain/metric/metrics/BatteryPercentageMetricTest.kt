package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.metrics

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricDataRequirements
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricDatapoint
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.MetricUnit
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceEvent
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.EventId
import java.time.Instant

class BatteryPercentageMetricTest {

  private val metric = BatteryPercentageMetric()

  private val now =
    Instant.parse("2026-01-01T10:00:00Z")

  @Test
  fun `it should expose metric metadata`() {
    assertThat(metric.id)
      .isEqualTo(MetricId("battery-percentage"))

    assertThat(metric.name)
      .isEqualTo("Battery percentage")

    assertThat(metric.unit)
      .isEqualTo(MetricUnit.PERCENTAGE)
  }

  @Test
  fun `it should declare its data requirements`() {
    assertThat(metric.dataRequirements())
      .isEqualTo(
        MetricDataRequirements(
          eventTypeCodes = setOf(
            "EV_REPORT_TRACKER_BATTERY_PERCENTAGE",
          ),
          requiresPreviousEvent = false,
        ),
      )
  }

  @Test
  fun `it should calculate battery percentage datapoints`() {
    val events = listOf(
      createEvent(id = 1, statusFlags = 25),
      createEvent(
        id = 2,
        startDate = now.plusSeconds(60),
        statusFlags = 20,
      ),
    )

    val result = metric.calculate(events)

    assertThat(result.datapoints).containsExactly(
      MetricDatapoint(now, 25.0),
      MetricDatapoint(now.plusSeconds(60), 20.0),
    )
  }

  @Test
  fun `it should use the event start date`() {
    val event = createEvent(
      startDate = now,
      recordedDate = now.plusSeconds(120),
    )

    val result = metric.calculate(listOf(event))

    assertThat(result.datapoints).containsExactly(
      MetricDatapoint(now, 25.0),
    )
  }

  @Test
  fun `it should ignore unrelated events`() {
    val events = listOf(
      createEvent(id = 1, statusFlags = 25),
      createEvent(
        id = 2,
        typeCode = "UNRELATED_EVENT",
        statusFlags = 1,
      ),
    )

    val result = metric.calculate(events)

    assertThat(result.datapoints).containsExactly(
      MetricDatapoint(now, 25.0),
    )
  }

  @Test
  fun `it should ignore missing status flags`() {
    val result = metric.calculate(
      listOf(createEvent(statusFlags = null)),
    )

    assertThat(result.datapoints).isEmpty()

    assertThat(result.valueFor(now, now.plusSeconds(60)))
      .isNull()
  }

  @Test
  fun `it should preserve a battery percentage of zero`() {
    val result = metric.calculate(
      listOf(createEvent(statusFlags = 0)),
    )

    assertThat(result.datapoints).containsExactly(
      MetricDatapoint(now, 0.0),
    )
  }

  @Test
  fun `it should order observations chronologically`() {
    val events = listOf(
      createEvent(
        id = 2,
        startDate = now.plusSeconds(60),
        statusFlags = 20,
      ),
      createEvent(id = 1, statusFlags = 25),
    )

    val result = metric.calculate(events)

    assertThat(result.datapoints).containsExactly(
      MetricDatapoint(now, 25.0),
      MetricDatapoint(now.plusSeconds(60), 20.0),
    )
  }

  @Test
  fun `it should use recorded date to order identical start dates`() {
    val events = listOf(
      createEvent(
        id = 1,
        recordedDate = now.plusSeconds(10),
        statusFlags = 20,
      ),
      createEvent(
        id = 2,
        recordedDate = now,
        statusFlags = 25,
      ),
    )

    val result = metric.calculate(events)

    assertThat(result.datapoints).containsExactly(
      MetricDatapoint(now, 25.0),
      MetricDatapoint(now, 20.0),
    )

    assertThat(result.valueFor(now, now.plusSeconds(60)))
      .isEqualTo(20.0)
  }

  @Test
  fun `it should use event id to resolve identical timestamps`() {
    val events = listOf(
      createEvent(id = 3, statusFlags = 15),
      createEvent(id = 1, statusFlags = 25),
      createEvent(id = 2, statusFlags = 20),
    )

    val result = metric.calculate(events)

    assertThat(result.datapoints).containsExactly(
      MetricDatapoint(now, 25.0),
      MetricDatapoint(now, 20.0),
      MetricDatapoint(now, 15.0),
    )

    assertThat(result.valueFor(now, now.plusSeconds(60)))
      .isEqualTo(15.0)
  }

  @Test
  fun `it should not interpolate missing battery observations`() {
    val result = metric.calculate(
      listOf(createEvent(statusFlags = 25)),
    )

    assertThat(
      result.valueFor(
        now.plusSeconds(60),
        now.plusSeconds(120),
      ),
    ).isNull()
  }

  @Test
  fun `it should return an empty time series when no events exist`() {
    assertThat(metric.calculate(emptyList()).datapoints)
      .isEmpty()
  }

  private fun createEvent(
    id: Long = 1L,
    startDate: Instant = now,
    recordedDate: Instant = startDate,
    statusFlags: Long? = 25L,
    typeCode: String = BatteryPercentageMetric.EVENT_TYPE,
  ) = DeviceEvent(
    id = EventId(id),
    deviceId = DeviceId(1121L),
    recordedDate = recordedDate,
    startDate = startDate,
    statusFlags = statusFlags,
    typeCode = typeCode,
  )
}
