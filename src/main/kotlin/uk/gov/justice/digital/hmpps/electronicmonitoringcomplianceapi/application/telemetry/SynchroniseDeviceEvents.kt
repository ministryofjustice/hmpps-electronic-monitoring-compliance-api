package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.telemetry

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceEventStore
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.ElectronicMonitoringDataStore

@Service
class SynchroniseDeviceEvents(
  private val source: ElectronicMonitoringDataStore,
  private val store: DeviceEventStore,
) {
  fun execute() {
    var count = 0

    source.getDeviceEvents()
      .chunked(500)
      .forEach { batch ->
        store.saveAll(batch)
        count += batch.size
      }

    log.info("Processed {} device events from Athena", count)
  }

  private companion object {
    private val log =
      LoggerFactory.getLogger(SynchroniseDeviceEvents::class.java)
  }
}
