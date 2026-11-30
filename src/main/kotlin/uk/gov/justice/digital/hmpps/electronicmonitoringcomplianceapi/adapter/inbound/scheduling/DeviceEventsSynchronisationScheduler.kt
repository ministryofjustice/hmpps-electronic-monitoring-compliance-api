package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.adapter.inbound.scheduling

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.telemetry.SynchroniseDeviceEvents

@Component
class DeviceEventsSynchronisationScheduler(
  private val synchroniseDeviceEvents: SynchroniseDeviceEvents,
) {
  @Scheduled(
    fixedDelayString = "\${compliance.events.fixed-delay:PT5M}",
    initialDelayString = "\${compliance.events.initial-delay:PT30S}",
  )
  @SchedulerLock(
    name = "deviceEventsSynchronisation",
    lockAtMostFor = "PT30M",
  )
  fun synchronise() {
    synchroniseDeviceEvents.execute()
  }
}
