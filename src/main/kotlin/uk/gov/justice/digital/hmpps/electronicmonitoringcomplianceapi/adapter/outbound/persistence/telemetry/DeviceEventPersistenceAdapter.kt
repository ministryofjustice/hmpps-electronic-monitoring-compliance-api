package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.adapter.outbound.persistence.telemetry

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceEvent
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceEventStore
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.EventId
import java.sql.Timestamp
import java.sql.Types
import java.time.Instant

@Component
class DeviceEventPersistenceAdapter(
  private val jdbcTemplate: JdbcTemplate,
  private val namedParameterJdbcTemplate: NamedParameterJdbcTemplate,
) : DeviceEventStore {

  @Transactional
  override fun saveAll(events: List<DeviceEvent>) {
    if (events.isEmpty()) return

    jdbcTemplate.batchUpdate(
      INSERT_SQL,
      events,
      BATCH_SIZE,
    ) { statement, event ->
      statement.setLong(1, event.id.value)
      statement.setLong(2, event.deviceId.value)
      statement.setTimestamp(3, Timestamp.from(event.recordedDate))
      statement.setTimestamp(4, Timestamp.from(event.startDate))
      statement.setObject(
        5,
        event.statusFlags,
        Types.BIGINT,
      )
      statement.setString(6, event.typeCode)
    }
  }

  override fun findByDeviceAndTimeRange(
    deviceId: DeviceId,
    from: Instant,
    to: Instant,
    eventTypeCodes: Set<String>,
  ): List<DeviceEvent> {
    require(!to.isBefore(from)) {
      "End of time range must not precede start"
    }

    if (eventTypeCodes.isEmpty() || from == to) {
      return emptyList()
    }

    return namedParameterJdbcTemplate.query(
      """
      SELECT
        id,
        device_id,
        recorded_date,
        start_date,
        status_flags,
        type_code
      FROM device_event
      WHERE device_id = :deviceId
        AND start_date >= :from
        AND start_date < :to
        AND type_code IN (:eventTypeCodes)
      ORDER BY start_date, recorded_date, id
      """.trimIndent(),
      mapOf(
        "deviceId" to deviceId.value,
        "from" to Timestamp.from(from),
        "to" to Timestamp.from(to),
        "eventTypeCodes" to eventTypeCodes,
      ),
    ) { rs, _ ->
      DeviceEvent(
        id = EventId(rs.getLong("id")),
        deviceId = DeviceId(rs.getLong("device_id")),
        recordedDate = rs.getTimestamp("recorded_date").toInstant(),
        startDate = rs.getTimestamp("start_date").toInstant(),
        statusFlags = rs.getObject(
          "status_flags",
          java.lang.Long::class.java,
        )?.toLong(),
        typeCode = rs.getString("type_code"),
      )
    }
  }

  companion object {
    private const val BATCH_SIZE = 500

    private val INSERT_SQL = """
      INSERT INTO device_event (
        id,
        device_id,
        recorded_date,
        start_date,
        status_flags,
        type_code
      )
      VALUES (?, ?, ?, ?, ?, ?)
      ON CONFLICT (id) DO NOTHING
    """.trimIndent()

    private val FIND_BY_DEVICE_AND_TIME_RANGE_SQL = """
      SELECT
        id,
        device_id,
        recorded_date,
        start_date,
        status_flags,
        type_code
      FROM device_event
      WHERE device_id = ?
        AND start_date >= ?
        AND start_date < ?
      ORDER BY start_date ASC, id ASC
    """.trimIndent()
  }
}
