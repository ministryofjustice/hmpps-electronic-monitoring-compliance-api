package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.adapter.outbound.persistence.evaluation

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.evaluation.ClaimedDeviceActivationEvaluation
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.evaluation.DeviceActivationEvaluationSchedule
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID

@Component
class DeviceActivationEvaluationAdapter(
  private val jdbcTemplate: JdbcTemplate,
) : DeviceActivationEvaluationSchedule {

  override fun register(
    activationId: DeviceActivationId,
    firstEvaluationAt: Instant,
  ) {
    jdbcTemplate.update(
      """
        INSERT INTO device_activation_evaluation_schedule (
          device_activation_id,
          next_evaluation_at
        )
        VALUES (?, ?)
        ON CONFLICT (device_activation_id) DO NOTHING
      """.trimIndent(),
      activationId.value,
      Timestamp.from(firstEvaluationAt),
    )
  }

  @Transactional
  override fun cancel(activationId: DeviceActivationId) {
    jdbcTemplate.update(
      """
      DELETE FROM device_activation_evaluation_schedule
      WHERE device_activation_id = ?
      """.trimIndent(),
      activationId.value,
    )
  }

  @Transactional
  override fun claimDue(
    limit: Int,
    leaseUntil: Instant,
  ): List<ClaimedDeviceActivationEvaluation> {
    require(limit > 0)

    val token = UUID.randomUUID()

    return jdbcTemplate.query(
      """
        WITH due AS (
          SELECT device_activation_id
          FROM device_activation_evaluation_schedule
          WHERE next_evaluation_at <= now()
            AND (
              claimed_until IS NULL
              OR claimed_until < now()
            )
          ORDER BY next_evaluation_at, device_activation_id
          FOR UPDATE SKIP LOCKED
          LIMIT ?
        )
        UPDATE device_activation_evaluation_schedule
        SET
          claimed_until = ?,
          claim_token = ?
        FROM due
        WHERE device_activation_evaluation_schedule.device_activation_id = due.device_activation_id
        RETURNING
          device_activation_evaluation_schedule.device_activation_id,
          device_activation_evaluation_schedule.next_evaluation_at
      """.trimIndent(),
      { rs, _ ->
        ClaimedDeviceActivationEvaluation(
          activationId = DeviceActivationId(
            rs.getLong("device_activation_id"),
          ),
          evaluatedAt = rs.getTimestamp("next_evaluation_at")
            .toInstant(),
          claimToken = token,
        )
      },
      limit,
      Timestamp.from(leaseUntil),
      token,
    )
  }

  @Transactional
  override fun complete(
    claim: ClaimedDeviceActivationEvaluation,
    nextEvaluationAt: Instant,
  ): Boolean = jdbcTemplate.update(
    """
        UPDATE device_activation_evaluation_schedule
        SET
          next_evaluation_at = ?,
          claimed_until = NULL,
          claim_token = NULL
        WHERE device_activation_id = ?
          AND claim_token = ?
          AND claimed_until > now()
    """.trimIndent(),
    Timestamp.from(nextEvaluationAt),
    claim.activationId.value,
    claim.claimToken,
  ) == 1

  @Transactional
  override fun release(
    claim: ClaimedDeviceActivationEvaluation,
  ): Boolean = jdbcTemplate.update(
    """
    UPDATE device_activation_evaluation_schedule
    SET
      claimed_until = NULL,
      claim_token = NULL
    WHERE device_activation_id = ?
      AND claim_token = ?
      AND claimed_until > now()
    """.trimIndent(),
    claim.activationId.value,
    claim.claimToken,
  ) == 1
}
