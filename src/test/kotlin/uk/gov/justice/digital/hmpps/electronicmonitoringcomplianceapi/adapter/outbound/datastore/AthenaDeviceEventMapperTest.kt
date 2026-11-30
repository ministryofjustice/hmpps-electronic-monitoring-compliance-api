package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.adapter.outbound.datastore

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.adapter.outbound.datastore.mapper.AthenaDeviceEventMapper
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.EventId
import java.time.Instant

class AthenaDeviceEventMapperTest {

  private val mapper = AthenaDeviceEventMapper()

  @Test
  fun `it should map a device event`() {
    val result = mapper.map(createRow())

    assertThat(result.id).isEqualTo(EventId(1L))
    assertThat(result.deviceId).isEqualTo(DeviceId(1121L))
    assertThat(result.recordedDate).isEqualTo(
      Instant.parse("2026-01-01T10:01:00Z"),
    )
    assertThat(result.startDate).isEqualTo(
      Instant.parse("2026-01-01T10:00:00Z"),
    )
    assertThat(result.statusFlags).isEqualTo(25L)
    assertThat(result.typeCode)
      .isEqualTo("EV_REPORT_TRACKER_BATTERY_PERCENTAGE")
  }

  @Test
  fun `it should map null status flags`() {
    val row = createRow() + ("event_status_flags" to null)

    val result = mapper.map(row)

    assertThat(result.statusFlags).isNull()
  }

  @Test
  fun `it should map missing status flags`() {
    val row = createRow().minus("event_status_flags")

    val result = mapper.map(row)

    assertThat(result.statusFlags).isNull()
  }

  @Test
  fun `it should map blank status flags`() {
    val row = createRow() + ("event_status_flags" to "")

    val result = mapper.map(row)

    assertThat(result.statusFlags).isNull()
  }

  @Test
  fun `it should preserve zero status flags`() {
    val row = createRow() + ("event_status_flags" to "0")

    val result = mapper.map(row)

    assertThat(result.statusFlags).isEqualTo(0L)
  }

  @Test
  fun `it should reject malformed status flags`() {
    val row = createRow() + ("event_status_flags" to "invalid")

    assertThatThrownBy {
      mapper.map(row)
    }.isInstanceOf(NumberFormatException::class.java)
  }

  @Test
  fun `it should reject a missing event id`() {
    val row = createRow().minus("event_id")

    assertThatThrownBy {
      mapper.map(row)
    }.isInstanceOf(IllegalArgumentException::class.java)
  }

  @Test
  fun `it should reject an invalid start date`() {
    val row = createRow() + (
      "event_start_date_utc" to "invalid"
      )

    assertThatThrownBy {
      mapper.map(row)
    }.isInstanceOf(RuntimeException::class.java)
  }

  private fun createRow(): Map<String, String?> = mapOf(
    "event_id" to "1",
    "device_id" to "1121",
    "event_recorded_date_utc" to "2026-01-01 10:01:00.000000",
    "event_start_date_utc" to "2026-01-01 10:00:00.000000",
    "event_status_flags" to "25",
    "event_type_code" to "EV_REPORT_TRACKER_BATTERY_PERCENTAGE",
  )
}
