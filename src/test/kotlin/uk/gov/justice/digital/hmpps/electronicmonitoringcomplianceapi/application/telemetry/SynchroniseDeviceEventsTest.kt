
package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.telemetry

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceEvent
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.EventId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.testutils.FakeDeviceEventStore
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.testutils.FakeElectronicMonitoringDataStore
import java.time.Instant

class SynchroniseDeviceEventsTest {

  @Test
  fun `it should persist events in batches of 500`() {
    val events = (1L..1200L).map(::createEvent)
    val source = FakeElectronicMonitoringDataStore(deviceEvents = events)
    val store = FakeDeviceEventStore()

    val useCase = SynchroniseDeviceEvents(source, store)

    useCase.execute()

    assertThat(store.batchSizes).containsExactly(500, 500, 200)
    assertThat(store.events).containsExactlyElementsOf(events)
  }

  @Test
  fun `it should persist a batch smaller than 500`() {
    val events = (1L..100L).map(::createEvent)
    val store = FakeDeviceEventStore()

    SynchroniseDeviceEvents(
      FakeElectronicMonitoringDataStore(deviceEvents = events),
      store,
    ).execute()

    assertThat(store.batchSizes).containsExactly(100)
    assertThat(store.events).containsExactlyElementsOf(events)
  }

  @Test
  fun `it should not persist anything when the source is empty`() {
    val store = FakeDeviceEventStore()

    SynchroniseDeviceEvents(
      FakeElectronicMonitoringDataStore(deviceEvents = emptyList()),
      store,
    ).execute()

    assertThat(store.batchSizes).isEmpty()
    assertThat(store.events).isEmpty()
  }

  @Test
  fun `it should not duplicate events when synchronisation is repeated`() {
    val events = (1L..10L).map(::createEvent)
    val store = FakeDeviceEventStore()
    val useCase = SynchroniseDeviceEvents(
      FakeElectronicMonitoringDataStore(deviceEvents = events),
      store,
    )

    useCase.execute()
    useCase.execute()

    assertThat(store.events).containsExactlyElementsOf(events)
    assertThat(store.batchSizes).containsExactly(10, 10)
  }

  @Test
  fun `it should stop processing when a batch fails`() {
    val events = (1L..1200L).map(::createEvent)
    val store = FakeDeviceEventStore(failOnBatch = 2)

    val useCase = SynchroniseDeviceEvents(
      FakeElectronicMonitoringDataStore(deviceEvents = events),
      store,
    )

    assertThatThrownBy {
      useCase.execute()
    }
      .isInstanceOf(IllegalStateException::class.java)
      .hasMessage("Simulated persistence failure")

    assertThat(store.batchSizes).containsExactly(500, 500)
    assertThat(store.events).containsExactlyElementsOf(
      events.take(500),
    )
  }

  @Test
  fun `it should propagate failures while reading the source`() {
    val events = (1L..1200L).map(::createEvent)
    val store = FakeDeviceEventStore()

    val source = FakeElectronicMonitoringDataStore(
      deviceEvents = events,
      failAfter = 750,
    )

    val useCase = SynchroniseDeviceEvents(source, store)

    assertThatThrownBy {
      useCase.execute()
    }
      .isInstanceOf(IllegalStateException::class.java)
      .hasMessage("Simulated Athena failure")

    // The first batch was persisted before the source failed.
    assertThat(store.batchSizes).containsExactly(500)
    assertThat(store.events).containsExactlyElementsOf(
      events.take(500),
    )
  }

  @Test
  fun `it should recover when synchronisation is retried`() {
    val events = (1L..1200L).map(::createEvent)
    val store = FakeDeviceEventStore(failOnBatch = 2)

    val useCase = SynchroniseDeviceEvents(
      FakeElectronicMonitoringDataStore(deviceEvents = events),
      store,
    )

    assertThatThrownBy {
      useCase.execute()
    }.isInstanceOf(IllegalStateException::class.java)

    store.failOnBatch = null

    useCase.execute()

    assertThat(store.events)
      .containsExactlyElementsOf(events)
  }

  private fun createEvent(id: Long): DeviceEvent = DeviceEvent(
    id = EventId(id),
    deviceId = DeviceId(1121L),
    recordedDate = Instant.parse("2026-01-01T10:00:00Z"),
    startDate = Instant.parse("2026-01-01T10:00:00Z"),
    statusFlags = 25L,
    typeCode = "EV_REPORT_TRACKER_BATTERY_PERCENTAGE",
  )
}
