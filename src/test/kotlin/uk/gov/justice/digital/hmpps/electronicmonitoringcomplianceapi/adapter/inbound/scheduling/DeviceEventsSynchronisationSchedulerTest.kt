package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.adapter.inbound.scheduling

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.telemetry.SynchroniseDeviceEvents
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceEvent
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.EventId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.testutils.FakeDeviceEventStore
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.testutils.FakeElectronicMonitoringDataStore
import java.time.Instant

class DeviceEventsSynchronisationSchedulerTest {

  @Test
  fun `it should synchronise device events`() {
    val event = DeviceEvent(
      id = EventId(1L),
      deviceId = DeviceId(1121L),
      recordedDate = Instant.parse("2026-01-01T10:00:00Z"),
      startDate = Instant.parse("2026-01-01T10:00:00Z"),
      statusFlags = null,
      typeCode = "EV_REPORT_TRACKER_BATTERY_PERCENTAGE",
    )

    val source = FakeElectronicMonitoringDataStore(deviceEvents = listOf(event))
    val store = FakeDeviceEventStore()

    val scheduler = DeviceEventsSynchronisationScheduler(
      SynchroniseDeviceEvents(source, store),
    )

    scheduler.synchronise()

    assertThat(store.events).containsExactly(event)
  }
}
