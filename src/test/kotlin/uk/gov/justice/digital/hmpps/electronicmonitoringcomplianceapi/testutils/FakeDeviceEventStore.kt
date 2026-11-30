package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.testutils

import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceEvent
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceEventStore
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.EventId
import java.time.Instant
import kotlin.collections.forEach

class FakeDeviceEventStore(
  var failOnBatch: Int? = null,
) : DeviceEventStore {

  private val stored = linkedMapOf<EventId, DeviceEvent>()

  val batchSizes = mutableListOf<Int>()

  val events: List<DeviceEvent>
    get() = stored.values.toList()

  override fun saveAll(events: List<DeviceEvent>) {
    batchSizes.add(events.size)

    if (batchSizes.size == failOnBatch) {
      throw IllegalStateException(
        "Simulated persistence failure",
      )
    }

    events.forEach { event ->
      stored.putIfAbsent(event.id, event)
    }
  }

  override fun findByDeviceAndTimeRange(
    deviceId: DeviceId,
    from: Instant,
    to: Instant,
  ): List<DeviceEvent> = events.filter {
    it.deviceId == deviceId &&
      !it.startDate.isBefore(from) &&
      it.startDate.isBefore(to)
  }
}
