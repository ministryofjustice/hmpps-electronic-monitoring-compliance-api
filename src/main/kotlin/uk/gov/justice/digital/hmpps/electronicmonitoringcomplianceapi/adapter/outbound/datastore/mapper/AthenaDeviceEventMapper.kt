package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.adapter.outbound.datastore.mapper

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceEvent
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.EventId

@Component
class AthenaDeviceEventMapper : AthenaMapper() {
  fun map(row: Map<String, String?>): DeviceEvent = DeviceEvent(
    id = EventId(row.required("event_id").toLong()),
    deviceId = DeviceId(row.required("device_id").toLong()),
    recordedDate = parseAthenaTimestamp(row.required("event_recorded_date_utc")),
    startDate = parseAthenaTimestamp(row.required("event_start_date_utc")),
    statusFlags = row["event_status_flags"]
      ?.takeIf { it.isNotBlank() }
      ?.toLong(),
    typeCode = row.required("event_type_code"),
  )
}
